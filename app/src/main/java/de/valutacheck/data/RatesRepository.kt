package de.valutacheck.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.ensureActive
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Date
import java.util.Locale

/**
 * v2.62: Verlauf eines Tages mit Uhrzeit je Punkt: [minutes] = Minuten seit 0 Uhr (Ortszeit, 0..1440),
 * gleich lang wie [points]. Verhält sich sonst wie die normale Punkteliste.
 */
class DayCurve(
    val points: List<Pair<LocalDate, Double>>,
    val minutes: List<Int>,
) : List<Pair<LocalDate, Double>> by points

/**
 * Kurse immer als "Einheiten der Währung pro 1 EUR".
 */
data class RateSnapshot(
    val rates: Map<String, Double>,
    val fetchedAt: Long,
    val dataDate: String,
    val sourceLabel: String,
    /** v2.42: Währungen mit ungeprüftem Kurs (Code -> Stand des behaltenen Kurses, z. B. „2026-12-10“) */
    val unchecked: Map<String, String> = emptyMap(),
)

/**
 * [fast] = kurze Zeitlimits (für Widgets, die im Hintergrund nur begrenzt Zeit haben).
 */
class RatesRepository(context: Context, private val fast: Boolean = false) {

    private val appContext = context.applicationContext
    private val prefs = context.getSharedPreferences("rates_cache", Context.MODE_PRIVATE)
    /** Erst bei Bedarf laden: das Widget braucht nur den kleinen Kurs-Cache, nicht den ganzen Verlauf */
    private val store by lazy { HistoryStore.get(appContext) }

    // ---------- Cache ----------

    fun loadCached(): RateSnapshot? {
        val json = prefs.getString("snapshot", null) ?: return null
        return try {
            val o = JSONObject(json)
            val r = o.getJSONObject("rates")
            val map = HashMap<String, Double>()
            val keys = r.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = r.getDouble(k)
            }
            val u = o.optJSONObject("unchecked")
            val unchecked = HashMap<String, String>()
            if (u != null) { val uk = u.keys(); while (uk.hasNext()) { val k = uk.next(); unchecked[k] = u.optString(k) } }
            RateSnapshot(map, o.getLong("fetchedAt"), o.optString("dataDate"), o.optString("sourceLabel"), unchecked)
        } catch (e: Exception) {
            null
        }
    }

    private fun save(s: RateSnapshot) {
        val r = JSONObject()
        for ((k, v) in s.rates) r.put(k, v)
        val o = JSONObject()
            .put("rates", r)
            .put("fetchedAt", s.fetchedAt)
            .put("dataDate", s.dataDate)
            .put("sourceLabel", s.sourceLabel)
            .put("unchecked", JSONObject().apply { for ((k, v) in s.unchecked) put(k, v) })
        prefs.edit().putString("snapshot", o.toString()).apply()
    }

    // ---------- Aktuelle Kurse ----------

    /**
     * Kurse holen. [sourceId] = "market" oder ID einer Notenbank (siehe [RateSources]).
     * Fallback-Kette: Notenbank live -> Notenbank-Cache -> Marktkurs -> Fehler (alter Stand bleibt).
     */
    suspend fun fetch(sourceId: String): RateSnapshot = withContext(Dispatchers.IO) {
        val market = runCatching { fetchMarket() }.getOrNull()
        val bank = RateSources.bank(sourceId)
        // v2.42: Welche Kurse kamen von der Notenbank (zweite Meinung dafür = Marktkurs)
        var officialCodes: Set<String> = emptySet()
        val snap = if (bank == null) {
            market ?: throw IOException("Kursserver nicht erreichbar")
        } else {
            val live = runCatching { BankFetcher(::httpGet, ::httpRequest).fetch(bank.id) }.getOrNull()
            if (live != null) saveBank(bank.id, live)
            val br = live ?: loadBank(bank.id)
            val label = bank.short + " (" + bank.url.removePrefix("https://").removePrefix("www.") + ")" +
                (if (live == null && br != null) " (Cache)" else "")
            val official = br?.let { toPerEur(it, market) }
            officialCodes = official?.keys ?: emptySet()
            when {
                official != null && market != null -> RateSnapshot(
                    market.rates + official, System.currentTimeMillis(), br?.date ?: "",
                    label + " + " + market.sourceLabel
                )
                official != null -> RateSnapshot(official, System.currentTimeMillis(), br?.date ?: "", label)
                market != null -> market.copy(sourceLabel = market.sourceLabel + " (" + bank.short + " offline)")
                else -> throw IOException("Kursserver nicht erreichbar")
            }
        }
        // Kryptokurse live (überschreibt die Tageswerte der Marktquelle)
        val crypto = liveCrypto(snap.rates["USD"])
        val result = if (crypto != null) {
            snap.copy(rates = snap.rates + crypto.first, sourceLabel = snap.sourceLabel + " · " + crypto.second)
        } else snap
        // v2.42: auffällige Kurse mit einer zweiten Quelle prüfen, sonst alten Kurs behalten
        val checked = runCatching { plausible(result, market, officialCodes, crypto?.second) }.getOrDefault(result)
        save(checked)
        // v2.38: Kursalarme mit den neuen Kursen prüfen (App, Widget und Hintergrund-Prüfung);
        // v2.42: ungeprüfte Kurse lösen keinen Alarm aus
        runCatching { RateAlerts.check(appContext, checked.rates, checked.unchecked.keys) }
        checked
    }

    /** v2.42: Plausibilitätsprüfung, siehe [RateCheck] */
    private fun plausible(
        result: RateSnapshot,
        market: RateSnapshot?,
        officialCodes: Set<String>,
        cryptoLabel: String?,
    ): RateSnapshot {
        val old = loadCached()
        val suspicious = RateCheck.suspicious(result.rates, old?.rates) { Currencies.isCrypto(it) }
        val pending = loadPending()
        if (suspicious.isEmpty()) {
            if (pending.isNotEmpty()) savePending(emptyMap())
            return result.copy(unchecked = emptyMap())
        }
        val second = HashMap<String, Double>()
        val fiat = suspicious.filter { !Currencies.isCrypto(it) }
        val crypto = suspicious.filter { Currencies.isCrypto(it) }
        if (fiat.isNotEmpty()) {
            // Notenbank-Kurse -> Marktkurs als zweite Quelle; Marktkurse -> EZB (Frankfurter)
            if (market != null) for (c in fiat) if (c in officialCodes) market.rates[c]?.let { second[c] = it }
            if (fiat.any { it !in second }) {
                runCatching { frankfurterAll(LocalDate.now()) }.getOrNull()?.let { ecb ->
                    for (c in fiat) if (c !in second) ecb[c]?.let { second[c] = it }
                }
            }
        }
        if (crypto.isNotEmpty()) {
            val other = if (cryptoLabel == "Binance") runCatching { fetchCrypto() }.getOrNull()
            else result.rates["USD"]?.let { usd -> runCatching { fetchCryptoBinance(usd) }.getOrNull() }
            if (other != null) for (c in crypto) other[c]?.let { second[c] = it }
        }
        val r = RateCheck.resolve(
            result.rates, old?.rates, old?.dataDate ?: "", suspicious, second, pending, System.currentTimeMillis()
        )
        savePending(r.pending)
        return result.copy(rates = r.rates, unchecked = r.pending.mapValues { it.value.date })
    }

    private fun loadPending(): Map<String, RateCheck.Pending> = try {
        val o = JSONObject(prefs.getString("unchecked", null) ?: "{}")
        val m = HashMap<String, RateCheck.Pending>()
        val keys = o.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val e = o.getJSONObject(k)
            m[k] = RateCheck.Pending(e.getLong("since"), e.optString("date"))
        }
        m
    } catch (e: Exception) { emptyMap() }

    private fun savePending(p: Map<String, RateCheck.Pending>) {
        val o = JSONObject()
        for ((k, v) in p) o.put(k, JSONObject().put("since", v.since).put("date", v.date))
        prefs.edit().putString("unchecked", o.toString()).apply()
    }

    /**
     * Live-Kryptokurse (Einheiten je 1 EUR) mit Quellenname.
     * CoinGecko höchstens alle [CRYPTO_MIN_INTERVAL] ms abfragen (die freie API ist nicht für häufiges Abfragen gedacht),
     * dazwischen die zuletzt geladenen Werte verwenden. Fällt CoinGecko aus: Binance-Tickerpreise.
     */
    private fun liveCrypto(usdPerEur: Double?): Pair<Map<String, Double>, String>? {
        val now = System.currentTimeMillis()
        val lastAt = prefs.getLong("crypto_at", 0L)
        if (now - lastAt in 0 until CRYPTO_MIN_INTERVAL) {
            loadCrypto()?.let { return it }
        }
        val fresh = runCatching { fetchCrypto() to COINGECKO_LABEL }.getOrNull()?.takeIf { it.first.isNotEmpty() }
            ?: usdPerEur?.let { usd -> runCatching { fetchCryptoBinance(usd) to "Binance" }.getOrNull() }
                ?.takeIf { it.first.isNotEmpty() }
        if (fresh != null) {
            saveCrypto(fresh, now)
            return fresh
        }
        // Beide Quellen nicht erreichbar: zuletzt geladene Werte nur, wenn sie höchstens 6 Stunden alt sind,
        // sonst gelten die Tageswerte der Marktquelle
        return if (now - lastAt in 0 until 6 * 60 * 60 * 1000L) loadCrypto() else null
    }

    private fun saveCrypto(c: Pair<Map<String, Double>, String>, at: Long) {
        val r = JSONObject(); for ((k, v) in c.first) r.put(k, v)
        prefs.edit()
            .putLong("crypto_at", at)
            .putString("crypto", JSONObject().put("label", c.second).put("rates", r).toString())
            .apply()
    }

    private fun loadCrypto(): Pair<Map<String, Double>, String>? = try {
        val o = JSONObject(prefs.getString("crypto", null) ?: "")
        val r = o.getJSONObject("rates"); val m = HashMap<String, Double>()
        val keys = r.keys(); while (keys.hasNext()) { val k = keys.next(); m[k] = r.getDouble(k) }
        if (m.isEmpty()) null else m to o.optString("label", COINGECKO_LABEL)
    } catch (e: Exception) { null }

    /** Ersatz für CoinGecko: Binance-Preise in USDT (≈ USD) -> Einheiten je 1 EUR */
    private fun fetchCryptoBinance(usdPerEur: Double): Map<String, Double> {
        val arr = JSONArray(httpGet("https://data-api.binance.vision/api/v3/ticker/price"))
        val prices = HashMap<String, Double>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val sym = o.optString("symbol")
            if (sym.endsWith("USDT")) o.optString("price").toDoubleOrNull()?.let { prices[sym.removeSuffix("USDT")] = it }
        }
        val map = HashMap<String, Double>()
        for (code in Currencies.crypto.keys) {
            val usd = when (code) {
                in USD_STABLE -> 1.0
                else -> prices[code] ?: BINANCE_ALIAS[code]?.let { prices[it] }
            } ?: continue
            if (usd.isFinite() && usd > 0) map[code] = usdPerEur / usd
        }
        return map
    }

    /** Notenbankkurse (Heimatwährung je Fremdwährung) in "Einheiten je 1 EUR" umrechnen */
    private fun toPerEur(b: BankRates, market: RateSnapshot?): Map<String, Double>? {
        val eurHome = when {
            b.home == "EUR" -> 1.0
            b.homePer["EUR"] != null -> b.homePer["EUR"]!!
            else -> market?.rates?.get(b.home)
        } ?: return null
        val out = HashMap<String, Double>()
        for ((c, v) in b.homePer) if (c in Currencies.codes && v > 0) out[c] = eurHome / v
        out[b.home] = eurHome
        out["EUR"] = 1.0
        return out
    }

    private fun saveBank(id: String, b: BankRates) {
        val r = JSONObject(); for ((k, v) in b.homePer) r.put(k, v)
        prefs.edit().putString("src_$id", JSONObject().put("home", b.home).put("date", b.date).put("rates", r).toString()).apply()
    }

    private fun loadBank(id: String): BankRates? = try {
        val o = JSONObject(prefs.getString("src_$id", null) ?: "")
        val r = o.getJSONObject("rates"); val m = HashMap<String, Double>()
        val keys = r.keys(); while (keys.hasNext()) { val k = keys.next(); m[k] = r.getDouble(k) }
        BankRates(o.getString("home"), m, o.optString("date"))
    } catch (e: Exception) { null }

    /** Einheiten je 1 EUR für alle Kryptowährungen der Liste */
    private fun fetchCrypto(): Map<String, Double> {
        val ids = Currencies.crypto.values.joinToString(",") { it.second }
        val o = JSONObject(httpGet("https://api.coingecko.com/api/v3/simple/price?ids=$ids&vs_currencies=eur"))
        val map = HashMap<String, Double>()
        for ((code, info) in Currencies.crypto) {
            val price = o.optJSONObject(info.second)?.optDouble("eur", Double.NaN) ?: Double.NaN
            if (price.isFinite() && price > 0) map[code] = 1.0 / price
        }
        return map
    }

    private fun fetchMarket(): RateSnapshot {
        val urls = listOf(
            "https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/eur.json",
            "https://latest.currency-api.pages.dev/v1/currencies/eur.json",
        )
        for (u in urls) {
            try {
                val o = JSONObject(httpGet(u))
                val inner = o.getJSONObject("eur")
                val map = HashMap<String, Double>()
                val keys = inner.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val code = k.uppercase(Locale.ROOT)
                    val v = inner.optDouble(k, Double.NaN)
                    if (code in Currencies.codes && v.isFinite() && v > 0) map[code] = v
                }
                map["EUR"] = 1.0
                if (map.size > 20) {
                    return RateSnapshot(
                        map, System.currentTimeMillis(), o.optString("date"),
                        "fawazahmed0 currency-api"
                    )
                }
            } catch (_: Exception) {
            }
        }
        // Fallback
        val o = JSONObject(httpGet("https://open.er-api.com/v6/latest/EUR"))
        if (o.optString("result") != "success") throw IOException("open.er-api Fehler")
        val r = o.getJSONObject("rates")
        val map = HashMap<String, Double>()
        val keys = r.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = r.optDouble(k, Double.NaN)
            if (k in Currencies.codes && v.isFinite() && v > 0) map[k] = v
        }
        map["EUR"] = 1.0
        val unix = o.optLong("time_last_update_unix", 0L)
        val date = if (unix > 0) SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date(unix * 1000)) else ""
        return RateSnapshot(map, System.currentTimeMillis(), date, "open.er-api.com")
    }

    // ---------- Verlauf ----------

    /** v2.62: wann ein Tagesverlauf geladen wurde („heute“ wird danach neu geladen) */
    private val dayLoadedAt = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val historyCache: MutableMap<String, List<Pair<LocalDate, Double>>> =
        java.util.Collections.synchronizedMap(HashMap())

    /** Tageskurse dieser Sitzung (auch für heute, der nicht dauerhaft gespeichert wird) */
    private val dayCache = java.util.concurrent.ConcurrentHashMap<String, Map<String, Double>>()

    /**
     * Stichtage eines Zeitraums. Feste Raster (Vielfache von [step] ab 1970), damit an jedem Tag
     * dieselben Daten abgefragt werden und der dauerhafte Speicher greift.
     */
    private fun sampleDates(days: Int, base: String, target: String): List<LocalDate> {
        val today = LocalDate.now()
        val wanted = if (days <= 0) MAX_START else today.minusDays(days.toLong())
        return sampleBetween(wanted, today, base, target)
    }

    /**
     * Stichtage zwischen [from] und [to] (beide enthalten, [to] höchstens heute).
     * Gleiches Raster wie bei den festen Zeiträumen, damit der Speicher greift.
     */
    private fun sampleBetween(from: LocalDate, to: LocalDate, base: String, target: String): List<LocalDate> {
        val today = LocalDate.now()
        val end = if (to.isAfter(today)) today else to
        val wanted = from
        var earliest = MAX_START
        for (c in listOf(base, target)) {
            if (Currencies.isCrypto(c) && c !in USD_STABLE) {
                val first = cryptoFirst(c)
                if (first != null && first.isAfter(earliest)) earliest = first
            }
        }
        val start = if (wanted.isBefore(earliest)) earliest else wanted
        if (!start.isBefore(end)) return emptyList()
        val span = ChronoUnit.DAYS.between(start, end).coerceAtLeast(1)
        val step = when {
            span <= 8 -> 1L
            span <= 31 -> 2L
            span <= 92 -> 5L
            span <= 366 -> 15L
            span <= 1100 -> 30L
            span <= 1830 -> 45L
            else -> ((span / 48) / 30 + 1) * 30
        }
        val out = ArrayList<LocalDate>()
        out.add(start)
        var e = Math.floorDiv(start.toEpochDay() + step, step) * step
        while (e < end.toEpochDay()) {
            out.add(LocalDate.ofEpochDay(e))
            e += step
        }
        if (out.last() != end) out.add(end)
        return out.distinct()
    }

    /** Erstes Datum mit Kursdaten einer Kryptowährung (einmal ermittelt, dann gespeichert) */
    private fun cryptoFirst(code: String): LocalDate? {
        store.firstDate(code)?.let { return it }
        val first = runCatching { cryptoSeries(code).firstKey() }.getOrNull() ?: return null
        store.setFirstDate(code, first)
        return first
    }

    /**
     * Kursverlauf 1 [base] in [target].
     * [days] = Zeitraum in Tagen, 0 = maximal verfügbar (ab 2000).
     * Bereits gespeicherte Tage kommen aus dem Speicher, nur fehlende werden geladen.
     */
    suspend fun history(base: String, target: String, days: Int): List<Pair<LocalDate, Double>> =
        withContext(Dispatchers.IO) {
            val key = "$base-$target-$days-${LocalDate.now()}"
            historyCache[key]?.let { return@withContext it }
            val dates = sampleDates(days, base, target)
            val limit = Semaphore(6)
            val result = coroutineScope {
                dates.map { d ->
                    async { limit.withPermit { runCatching { d to historyPoint(d, base, target) }.getOrNull() } }
                }.awaitAll().filterNotNull().sortedBy { it.first }
            }
            store.save()
            if (result.size >= 2) historyCache[key] = result
            result
        }

    /**
     * Kursverlauf 1 [base] in [target] in einem eigenen Zeitraum [from]..[to],
     * der auch ganz in der Vergangenheit liegen darf (z. B. 01.02.2021 bis 04.02.2025).
     */
    suspend fun historyRange(base: String, target: String, from: LocalDate, to: LocalDate): List<Pair<LocalDate, Double>> =
        withContext(Dispatchers.IO) {
            val key = "$base-$target-$from-$to-${LocalDate.now()}"
            historyCache[key]?.let { return@withContext it }
            val dates = sampleBetween(from, to, base, target)
            val limit = Semaphore(6)
            val result = coroutineScope {
                dates.map { d ->
                    async { limit.withPermit { runCatching { d to historyPoint(d, base, target) }.getOrNull() } }
                }.awaitAll().filterNotNull().sortedBy { it.first }
            }
            store.save()
            if (result.size >= 2) historyCache[key] = result
            result
        }

    /** Eigener Zeitraum nur aus dem Speicher, ohne Netzwerk */
    suspend fun historyRangeCached(base: String, target: String, from: LocalDate, to: LocalDate): List<Pair<LocalDate, Double>> =
        withContext(Dispatchers.IO) {
            historyCache["$base-$target-$from-$to-${LocalDate.now()}"]?.let { return@withContext it }
            if ((Currencies.isCrypto(base) && base !in USD_STABLE && store.firstDate(base) == null) ||
                (Currencies.isCrypto(target) && target !in USD_STABLE && store.firstDate(target) == null)
            ) return@withContext emptyList()
            val dates = sampleBetween(from, to, base, target)
            val pts = dates.mapNotNull { d ->
                val b = cachedPerEur(d, base) ?: return@mapNotNull null
                val t = cachedPerEur(d, target) ?: return@mapNotNull null
                d to t / b
            }
            if (pts.size >= 2 && pts.size >= dates.size * 0.6) pts else emptyList()
        }

    /**
     * v2.58: Verlauf eines einzelnen Tages. Mit Krypto: Stundenkurse (Binance, Ortszeit 0–24 Uhr),
     * umgerechnet über den Tageskurs der Währung. Sonst (oder wenn keine Stundenkurse da sind):
     * der eine Tageskurs zweimal, damit Chart sowie Hoch/Tief/Schnitt funktionieren.
     * v2.62: Stundenkurse als [DayCurve] mit Uhrzeit je Punkt; „heute“ wird nach [DAY_REFRESH_MS] neu geladen.
     */
    suspend fun dayCurve(base: String, target: String, date: LocalDate): List<Pair<LocalDate, Double>> =
        withContext(Dispatchers.IO) {
            val key = "day-$base-$target-$date-${LocalDate.now()}"
            val isToday = date == LocalDate.now()
            historyCache[key]?.let { cached ->
                val age = System.currentTimeMillis() - (dayLoadedAt[key] ?: 0L)
                if (!isToday || age in 0 until DAY_REFRESH_MS) return@withContext cached
            }
            val cb = Currencies.isCrypto(base) && base !in USD_STABLE
            val ct = Currencies.isCrypto(target) && target !in USD_STABLE
            var result: List<Pair<LocalDate, Double>> = emptyList()
            if (cb || ct) {
                runCatching {
                    // Gemeinsamer Zeitpunkt „jetzt“, damit die Zeitpunkte beider Kryptos zusammenpassen
                    val now = System.currentTimeMillis()
                    val zone = java.time.ZoneId.systemDefault()
                    val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
                    // USD-Wert von 1 Einheit; Fiat über den Tageskurs (USD je EUR / Code je EUR)
                    val hb = if (cb) hourlyUsd(base, date, now) else null
                    val ht = if (ct) hourlyUsd(target, date, now) else null
                    val usdB = if (cb) 0.0 else perEur(date, "USD") / perEur(date, base)
                    val usdT = if (ct) 0.0 else perEur(date, "USD") / perEur(date, target)
                    val times = when {
                        hb != null && ht != null -> hb.keys.filter { it in ht }
                        hb != null -> hb.keys.toList()
                        else -> ht!!.keys.toList()
                    }.sorted()
                    val pts = ArrayList<Pair<LocalDate, Double>>()
                    val mins = ArrayList<Int>()
                    for (ts in times) {
                        val vb = hb?.get(ts) ?: usdB
                        val vt = ht?.get(ts) ?: usdT
                        if (vb > 0 && vt > 0) {
                            pts += date to vb / vt
                            mins += ((ts - start) / 60_000L).toInt().coerceIn(0, 1440)
                        }
                    }
                    if (pts.size >= 2) result = DayCurve(pts, mins)
                }
            }
            if (result.size < 2) {
                val v = runCatching { historyPoint(date, base, target) }.getOrNull()?.takeIf { it.isFinite() && it > 0 }
                result = if (v != null) listOf(date to v, date to v) else emptyList()
            }
            store.save()
            if (result.size >= 2) {
                historyCache[key] = result
                dayLoadedAt[key] = System.currentTimeMillis()
            }
            result
        }

    /**
     * Stundenkurse in USD für den Kalendertag [date] (Ortszeit). Schlüssel = Zeitpunkt des Kurses:
     * Tagesbeginn mit dem Eröffnungskurs, danach je Stunde der Schlusskurs am Ende der Stunde
     * (laufende Stunde: [now] mit dem aktuellen Kurs).
     */
    private fun hourlyUsd(code: String, date: LocalDate, now: Long): Map<Long, Double> {
        val start = date.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        val end = date.plusDays(1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli() - 1
        val hosts = listOf("https://data-api.binance.vision", "https://api.binance.com")
        val symbols = listOf(code) + (BINANCE_ALIAS[code]?.let { listOf(it) } ?: emptyList())
        for (sym in symbols) for (h in hosts) {
            try {
                val arr = JSONArray(httpGet("$h/api/v3/klines?symbol=${sym}USDT&interval=1h&startTime=$start&endTime=$end&limit=30"))
                val m = java.util.TreeMap<Long, Double>()
                for (i in 0 until arr.length()) {
                    val k = arr.getJSONArray(i)
                    val openAt = k.getLong(0)
                    if (m.isEmpty()) k.getString(1).toDoubleOrNull()?.takeIf { it > 0 }?.let { m[openAt] = it }
                    val close = k.getString(4).toDoubleOrNull() ?: continue
                    if (close > 0) m[minOf(openAt + 60 * 60 * 1000L, now)] = close
                }
                if (m.size >= 2) return m
            } catch (e: Exception) {
                // nächster Host / nächstes Kürzel
            }
        }
        throw IOException("Keine Stundenkurse für $code")
    }

    /** Kurs 1 [base] in [target] an einem beliebigen Datum (aus dem Speicher oder geladen) */
    suspend fun rateOn(base: String, target: String, date: LocalDate): Double? = withContext(Dispatchers.IO) {
        val r = runCatching { historyPoint(date, base, target) }.getOrNull()
        store.save()
        r?.takeIf { it.isFinite() && it > 0 }
    }

    /** Nur aus dem Speicher, ohne Netzwerk – für die sofortige Anzeige. Leer, wenn zu wenig gespeichert ist. */
    suspend fun historyCached(base: String, target: String, days: Int): List<Pair<LocalDate, Double>> =
        withContext(Dispatchers.IO) {
            historyCache["$base-$target-$days-${LocalDate.now()}"]?.let { return@withContext it }
            if ((Currencies.isCrypto(base) && base !in USD_STABLE && store.firstDate(base) == null) ||
                (Currencies.isCrypto(target) && target !in USD_STABLE && store.firstDate(target) == null)
            ) return@withContext emptyList()
            val dates = sampleDates(days, base, target)
            val pts = dates.mapNotNull { d ->
                val b = cachedPerEur(d, base) ?: return@mapNotNull null
                val t = cachedPerEur(d, target) ?: return@mapNotNull null
                d to t / b
            }
            if (pts.size >= 2 && pts.size >= dates.size * 0.6) pts else emptyList()
        }

    /**
     * Kursverläufe im Hintergrund vorladen, damit Charts sofort erscheinen.
     * Kurze Zeiträume immer, lange (3/5/10 Jahre, Max) nur wenn [long].
     */
    suspend fun prefetch(
        codes: List<String>,
        long: Boolean,
        onProgress: (Float) -> Unit = {},
    ) = withContext(Dispatchers.IO) {
        // gleiche Zeiträume wie im Chart: 1T, 1W, 1M, 1J (+ 5J, Max)
        val ranges = listOf(1, 7, 30, 365) + if (long) listOf(1825, 0) else emptyList()
        val list = codes.distinct().filter { it != "EUR" }
        val steps = (ranges.size * list.size).coerceAtLeast(1)
        var step = 0
        onProgress(0f)
        try {
            for (r in ranges) {
                for (c in list) {
                    ensureActive()   // Abbrechen möglich (runCatching unten würde das sonst verschlucken)
                    val dates = runCatching { sampleDates(r, c, "EUR") }.getOrNull()
                    if (dates != null && dates.isNotEmpty()) {
                        val done = java.util.concurrent.atomic.AtomicInteger(0)
                        val limit = Semaphore(4)
                        coroutineScope {
                            dates.map { d ->
                                async {
                                    limit.withPermit {
                                        ensureActive()
                                        runCatching { perEur(d, c) }
                                        val n = done.incrementAndGet()
                                        onProgress((step + n.toFloat() / dates.size) / steps)
                                    }
                                }
                            }.awaitAll()
                        }
                    }
                    step++
                    onProgress(step.toFloat() / steps)
                }
                store.save()
            }
        } finally {
            runCatching { store.save() }
        }
    }

    private fun historyPoint(date: LocalDate, base: String, target: String): Double {
        if (base == target) return 1.0
        return perEur(date, target) / perEur(date, base)
    }

    private fun cachedPerEur(date: LocalDate, code: String): Double? = when {
        code == "EUR" -> 1.0
        else -> store.get(date, code) ?: dayCache[date.toString()]?.get(code)
    }

    /** Einheiten von [code] je 1 EUR am [date] – aus dem Speicher oder geladen */
    private fun perEur(date: LocalDate, code: String): Double {
        cachedPerEur(date, code)?.let { return it }
        val v = fetchPerEur(date, code)
        store.put(date, mapOf(code to v))
        dayCache.merge(date.toString(), mapOf(code to v)) { a, b -> a + b }
        return v
    }

    private fun fetchPerEur(date: LocalDate, code: String): Double {
        if (code in USD_STABLE) return perEur(date, "USD")
        if (Currencies.isCrypto(code)) {
            // Langer Kryptoverlauf über USD-Preise (Binance/Kraken), sonst fawazahmed0
            runCatching { return perEur(date, "USD") / usdPrice(code, date) }
            return fawazAll(date)[code] ?: throw IOException("Kein Wert")
        }
        if (!date.isBefore(FAWAZ_START)) {
            runCatching { fawazAll(date)[code]?.let { return it } }
        }
        if (code in ECB_CODES) {
            runCatching { frankfurterAll(date)[code]?.let { return it } }
        }
        // Nationalbank Belarus: Kurse gegen BYN, daraus Kurs je EUR
        return nbrbBynPer("EUR", date) / nbrbBynPer(code, date)
    }

    /** Alle Kurse eines Tages je 1 EUR von fawazahmed0 (eine Anfrage für alle Währungen) */
    private fun fawazAll(date: LocalDate): Map<String, Double> {
        dayCache["fawaz-$date"]?.let { return it }
        val urls = listOf(
            "https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@$date/v1/currencies/eur.json",
            "https://$date.currency-api.pages.dev/v1/currencies/eur.json",
        )
        var last: Exception? = null
        for (u in urls) {
            try {
                val o = JSONObject(httpGet(u)).getJSONObject("eur")
                val m = HashMap<String, Double>()
                val it = o.keys()
                while (it.hasNext()) {
                    val k = it.next()
                    val v = o.optDouble(k)
                    val c = k.uppercase(Locale.ROOT)
                    if (v > 0 && v.isFinite() && c in Currencies.codes) m[c] = v
                }
                if (m.isEmpty()) throw IOException("Leer")
                store.put(date, m)
                dayCache["fawaz-$date"] = m
                dayCache.merge(date.toString(), m) { a, b -> a + b }
                return m
            } catch (e: Exception) {
                last = e
            }
        }
        throw last ?: IOException("Kein Wert")
    }

    /** Alle EZB-Kurse eines Tages je 1 EUR (Frankfurter) */
    private fun frankfurterAll(date: LocalDate): Map<String, Double> {
        dayCache["ecb-$date"]?.let { return it }
        val urls = listOf(
            "https://api.frankfurter.dev/v1/$date?base=EUR",
            "https://api.frankfurter.app/$date?from=EUR",
        )
        var last: Exception? = null
        for (u in urls) {
            try {
                val o = JSONObject(httpGet(u)).getJSONObject("rates")
                val m = HashMap<String, Double>()
                val it = o.keys()
                while (it.hasNext()) {
                    val k = it.next()
                    val v = o.optDouble(k)
                    if (v > 0 && v.isFinite()) m[k] = v
                }
                if (m.isEmpty()) throw IOException("Leer")
                store.put(date, m)
                dayCache["ecb-$date"] = m
                dayCache.merge(date.toString(), m) { a, b -> a + b }
                return m
            } catch (e: Exception) {
                last = e
            }
        }
        throw last ?: IOException("Kein Wert")
    }

    // ---------- Kryptoverlauf ----------

    private val cryptoCache: MutableMap<String, java.util.TreeMap<LocalDate, Double>> =
        java.util.Collections.synchronizedMap(HashMap())

    /** Preis von 1 Einheit Krypto [code] in USD am [date] */
    private fun usdPrice(code: String, date: LocalDate): Double {
        val e = cryptoSeries(code).floorEntry(date) ?: throw IOException("Keine Daten")
        if (ChronoUnit.DAYS.between(e.key, date) > 20) throw IOException("Lücke")
        return e.value
    }

    /**
     * USD-Preise einer Kryptowährung (Schlusskurse), einmal je Tag geladen:
     * Kraken 15-Tage-Kerzen (bis ~2013 zurück), Binance Wochenkerzen (~19 Jahre), Binance Tageskerzen (~1000 Tage).
     */
    private fun cryptoSeries(code: String): java.util.TreeMap<LocalDate, Double> {
        val key = code + "-" + LocalDate.now()
        cryptoCache[key]?.let { return it }
        synchronized(cryptoCache) {
            cryptoCache[key]?.let { return it }
            val map = java.util.TreeMap<LocalDate, Double>()
            runCatching { krakenSeries(code, map) }
            val symbols = listOf(code) + (BINANCE_ALIAS[code]?.let { listOf(it) } ?: emptyList())
            for (sym in symbols.reversed()) {           // Alias (z. B. MATIC) zuerst, aktueller Code überschreibt
                runCatching { binanceSeries(sym, "1w", map) }
                runCatching { binanceSeries(sym, "1d", map) }
            }
            if (map.size < 2) throw IOException("Kein Kryptoverlauf für $code")
            cryptoCache[key] = map
            return map
        }
    }

    private fun binanceSeries(symbol: String, interval: String, into: MutableMap<LocalDate, Double>) {
        val hosts = listOf("https://data-api.binance.vision", "https://api.binance.com")
        var last: Exception? = null
        for (h in hosts) {
            try {
                val arr = JSONArray(httpGet("$h/api/v3/klines?symbol=${symbol}USDT&interval=$interval&limit=1000"))
                for (i in 0 until arr.length()) {
                    val k = arr.getJSONArray(i)
                    val close = k.getString(4).toDoubleOrNull() ?: continue
                    if (close > 0) into[epochDay(k.getLong(0))] = close
                }
                return
            } catch (e: Exception) {
                last = e
            }
        }
        throw last ?: IOException("Binance")
    }

    private fun krakenSeries(code: String, into: MutableMap<LocalDate, Double>) {
        val pair = (KRAKEN_ALIAS[code] ?: code) + "USD"
        val o = JSONObject(httpGet("https://api.kraken.com/0/public/OHLC?pair=$pair&interval=21600"))
        val res = o.getJSONObject("result")
        var k: String? = null
        val it = res.keys()
        while (it.hasNext()) {
            val n = it.next()
            if (n != "last") { k = n; break }
        }
        if (k == null) return
        val arr = res.getJSONArray(k)
        for (i in 0 until arr.length()) {
            val c = arr.getJSONArray(i)
            val close = c.getString(4).toDoubleOrNull() ?: continue
            if (close > 0) into[epochDay(c.getLong(0) * 1000)] = close
        }
    }

    private fun epochDay(ms: Long): LocalDate = LocalDate.ofEpochDay(Math.floorDiv(ms, 86_400_000L))

    /** BYN pro 1 Einheit [code] am [date]; Werte vor der Denominierung 07/2016 auf neue BYN umgerechnet. */
    private fun nbrbBynPer(code: String, date: LocalDate): Double {
        if (code == "BYN") return 1.0
        val o = JSONObject(httpGet("https://api.nbrb.by/exrates/rates/$code?parammode=2&ondate=$date"))
        val scale = o.getInt("Cur_Scale")
        val rate = o.getDouble("Cur_OfficialRate")
        if (scale <= 0 || rate <= 0) throw IOException("NBRB: ungültig")
        val v = rate / scale
        return if (date.isBefore(BYN_REDENOMINATION)) v / 10000.0 else v
    }

    companion object {
        private val MAX_START: LocalDate = LocalDate.of(2000, 1, 3)
        /** CoinGecko höchstens alle 10 Minuten abfragen */
        private const val CRYPTO_MIN_INTERVAL = 10 * 60 * 1000L
        /** v2.62: Tagesverlauf von heute höchstens so lange aus dem Speicher */
        private const val DAY_REFRESH_MS = 10 * 60 * 1000L
        /** Pflicht-Namensnennung laut CoinGecko-Nutzungsbedingungen */
        const val COINGECKO_LABEL = "Powered by CoinGecko"
        private val FAWAZ_START: LocalDate = LocalDate.of(2024, 3, 3)
        private val BYN_REDENOMINATION: LocalDate = LocalDate.of(2016, 7, 1)

        /** An den US-Dollar gekoppelte Stablecoins */
        private val USD_STABLE = setOf("USDT", "USDC", "DAI")
        /** Frühere Binance-Kürzel (für ältere Kurse) */
        private val BINANCE_ALIAS = mapOf("POL" to "MATIC")
        /** Abweichende Kraken-Kürzel */
        private val KRAKEN_ALIAS = mapOf("BTC" to "XBT", "DOGE" to "XDG")

        /** Von der EZB (Frankfurter) geführte Währungen */
        private val ECB_CODES = setOf(
            "EUR", "USD", "JPY", "BGN", "CZK", "DKK", "GBP", "HUF", "PLN", "RON", "SEK", "CHF",
            "ISK", "NOK", "TRY", "AUD", "BRL", "CAD", "CNY", "HKD", "IDR", "ILS", "INR", "KRW",
            "MXN", "MYR", "NZD", "PHP", "SGD", "THB", "ZAR"
        )
    }

    // ---------- HTTP ----------

    private fun httpGet(url: String): String = httpRequest(url, emptyMap(), null)

    /** HTTP-Abruf mit eigenen Headern; mit [body] als POST (z. B. SOAP für Bank Indonesia) */
    private fun httpRequest(url: String, headers: Map<String, String>, body: String?): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = if (fast) 4000 else 8000
        c.readTimeout = if (fast) 5000 else 10000
        c.setRequestProperty("Accept", "application/json")
        c.setRequestProperty("User-Agent", "ValutaCheck-Android")
        headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
        if (body != null) {
            c.requestMethod = "POST"
            c.doOutput = true
            c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        }
        try {
            val code = c.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            // v2.32: höchstens 5 MB je Abruf (angekündigte Größe vorab prüfen, dann beim Lesen zählen)
            if (c.contentLengthLong > Net.MAX_TEXT_BYTES) throw IOException("Antwort zu groß")
            return Net.readText(c.inputStream)
        } finally {
            c.disconnect()
        }
    }
}
