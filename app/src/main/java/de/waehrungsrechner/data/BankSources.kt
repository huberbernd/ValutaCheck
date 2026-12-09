package de.waehrungsrechner.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Kurse einer Notenbank: [homePer] = Einheiten der Heimatwährung je 1 Einheit der Fremdwährung.
 */
data class BankRates(val home: String, val homePer: Map<String, Double>, val date: String)

data class RateSourceInfo(
    val id: String,
    val short: String,
    val name: String,
    val home: String,          // Heimatwährung (für die Flagge)
    val url: String,           // Webseite (Datenquellen-Hinweis)
)

/** Alle wählbaren Kursquellen. "market" = Marktkurs (Standard). */
object RateSources {
    const val MARKET = "market"

    val banks: List<RateSourceInfo> = listOf(
        RateSourceInfo("ecb", "ECB", "European Central Bank", "EUR", "https://www.ecb.europa.eu"),
        RateSourceInfo("nbrb", "NBRB", "National Bank of Belarus", "BYN", "https://www.nbrb.by"),
        RateSourceInfo("cbr", "CBR", "Bank of Russia", "RUB", "https://www.cbr.ru"),
        RateSourceInfo("nbp", "NBP", "National Bank of Poland", "PLN", "https://nbp.pl"),
        RateSourceInfo("nbu", "NBU", "National Bank of Ukraine", "UAH", "https://bank.gov.ua"),
        RateSourceInfo("cnb", "CNB", "Czech National Bank", "CZK", "https://www.cnb.cz"),
        RateSourceInfo("bnr", "BNR", "National Bank of Romania", "RON", "https://www.bnr.ro"),
        RateSourceInfo("tcmb", "TCMB", "Central Bank of Türkiye", "TRY", "https://www.tcmb.gov.tr"),
        RateSourceInfo("nbk", "NBK", "National Bank of Kazakhstan", "KZT", "https://nationalbank.kz"),
        RateSourceInfo("nbg", "NBG", "National Bank of Georgia", "GEL", "https://nbg.gov.ge"),
        RateSourceInfo("cbu", "CBU", "Central Bank of Uzbekistan", "UZS", "https://cbu.uz"),
        RateSourceInfo("cbar", "CBAR", "Central Bank of Azerbaijan", "AZN", "https://www.cbar.az"),
        RateSourceInfo("bnm", "BNM", "National Bank of Moldova", "MDL", "https://www.bnm.md"),
        RateSourceInfo("nbkr", "NBKR", "National Bank of Kyrgyzstan", "KGS", "https://www.nbkr.kg"),
        RateSourceInfo("boc", "BoC", "Bank of Canada", "CAD", "https://www.bankofcanada.ca"),
        RateSourceInfo("boi", "BoI", "Bank of Israel", "ILS", "https://www.boi.org.il"),
        RateSourceInfo("bnmy", "BNM MY", "Bank Negara Malaysia", "MYR", "https://www.bnm.gov.my"),
        RateSourceInfo("rba", "RBA", "Reserve Bank of Australia", "AUD", "https://www.rba.gov.au"),
        RateSourceInfo("bi", "BI", "Bank Indonesia", "IDR", "https://www.bi.go.id"),
        RateSourceInfo("cfets", "CFETS", "China Foreign Exchange Trade System (PBoC)", "CNY", "https://www.chinamoney.com.cn"),
        RateSourceInfo("fbil", "FBIL", "Financial Benchmarks India", "INR", "https://www.fbil.org.in"),
        RateSourceInfo("bot", "BOT", "Bank of Thailand", "THB", "https://www.bot.or.th"),
    )

    fun bank(id: String) = banks.firstOrNull { it.id == id }

    /** Alte Einstellungswerte ("MARKET", "NBRB") auf neue IDs abbilden */
    fun normalize(id: String?): String = when {
        id == null -> MARKET
        id.equals("MARKET", true) -> MARKET
        bank(id.lowercase(Locale.ROOT)) != null -> id.lowercase(Locale.ROOT)
        else -> MARKET
    }
}

/**
 * Datumsangaben der Notenbanken vereinheitlichen (yyyy-MM-dd).
 * Erkennt u. a. „2026-12-08“, „08.12.2026“, „12/08/2026“ (TCMB), „08 Dec 2026“ (ČNB) und RSS-Datum.
 * Unbekannte Formate bleiben unverändert.
 */
fun normalizeDate(raw: String): String {
    val s = raw.trim()
    if (s.isEmpty()) return s
    Regex("^(\\d{4})-(\\d{2})-(\\d{2})").find(s)?.let { return it.value }
    Regex("^(\\d{1,2})\\.(\\d{1,2})\\.(\\d{2,4})").find(s)?.let { m ->
        val (d, mo, y) = m.destructured
        return runCatching { iso(y.toInt().let { if (it < 100) it + 2000 else it }, mo.toInt(), d.toInt()) }.getOrDefault(s)
    }
    Regex("^(\\d{1,2})/(\\d{1,2})/(\\d{4})").find(s)?.let { m ->
        val (a, b, y) = m.destructured
        // US-Format (Monat zuerst), außer der erste Teil kann kein Monat sein
        val (mo, d) = if (a.toInt() > 12) b to a else a to b
        return runCatching { iso(y.toInt(), mo.toInt(), d.toInt()) }.getOrDefault(s)
    }
    runCatching {
        return java.time.ZonedDateTime.parse(s, java.time.format.DateTimeFormatter.RFC_1123_DATE_TIME).toLocalDate().toString()
    }
    runCatching {
        val f = java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
        return java.time.LocalDate.parse(s.substringBefore("#").trim(), f).toString()
    }
    return s
}

private fun iso(y: Int, m: Int, d: Int): String = java.time.LocalDate.of(y, m, d).toString()

/** Abruf und Auswertung der einzelnen Notenbank-Formate. */
class BankFetcher(
    private val get: (String) -> String,
    /** Abruf mit eigenen Headern; mit Body als POST */
    private val request: (String, Map<String, String>, String?) -> String = { u, _, _ -> get(u) },
) {

    fun fetch(id: String): BankRates = when (id) {
        "ecb" -> ecb()
        "nbrb" -> nbrb()
        "cbr" -> cbr()
        "nbp" -> nbp()
        "nbu" -> nbu()
        "cnb" -> cnb()
        "bnr" -> bnr()
        "tcmb" -> tcmb()
        "nbk" -> nbk()
        "nbg" -> nbg()
        "cbu" -> cbu()
        "cbar" -> withRecentDates { cbar(it) }
        "bnm" -> withRecentDates { bnm(it) }
        "nbkr" -> nbkr()
        "boc" -> boc()
        "boi" -> boi()
        // direkt bei der Notenbank, bei Ausfall über Frankfurter (gleiche Notenbank-Daten)
        "bnmy" -> runCatching { bnmy() }.getOrElse { frankfurter("bnm", "MYR") }
        "rba" -> runCatching { rba() }.getOrElse { frankfurter("rba", "AUD") }
        "bi" -> runCatching { withRecentIsoDates { bi(it) } }.getOrElse { frankfurter("bi", "IDR") }
        // nur über Frankfurter (keine offene Schnittstelle der Notenbank)
        "cfets" -> frankfurter("cfets", "CNY")
        "fbil" -> frankfurter("fbil", "INR")
        "bot" -> frankfurter("bot", "THB")
        else -> throw IOException("Unbekannte Quelle $id")
    }.also { if (it.homePer.size < 3) throw IOException("Zu wenige Kurse von $id") }
        .let { it.copy(date = normalizeDate(it.date)) }

    // ---------- Hilfen ----------

    private fun num(s: String?): Double? =
        s?.trim()?.replace("\u00A0", "")?.replace(" ", "")?.replace(',', '.')?.toDoubleOrNull()
            ?.takeIf { it.isFinite() && it > 0 }

    private fun blocks(xml: String, tag: String): List<String> =
        Regex("<$tag\\b[\\s\\S]*?</$tag>").findAll(xml).map { it.value }.toList()

    private fun tag(block: String, tag: String): String? =
        Regex("<$tag\\b[^>]*>([\\s\\S]*?)</$tag>").find(block)?.groupValues?.get(1)?.trim()

    private fun attr(block: String, name: String): String? =
        Regex("\\b$name\\s*=\\s*[\"']([^\"']*)[\"']").find(block)?.groupValues?.get(1)

    private fun put(map: MutableMap<String, Double>, code: String?, value: Double?, units: Double? = 1.0) {
        val c = code?.trim()?.uppercase(Locale.ROOT) ?: return
        val v = value ?: return
        val u = units ?: 1.0
        if (c.length == 3 && u > 0) map[c] = v / u
    }

    private fun dmy(daysBack: Int): String {
        val cal = Calendar.getInstance(); cal.add(Calendar.DAY_OF_YEAR, -daysBack)
        return SimpleDateFormat("dd.MM.yyyy", Locale.ROOT).format(cal.time)
    }

    /** Für Quellen mit Datum in der URL: heute, sonst die letzten Tage versuchen */
    private fun withRecentDates(block: (String) -> BankRates): BankRates {
        var last: Exception? = null
        for (d in 0..4) {
            try {
                return block(dmy(d))
            } catch (e: Exception) {
                last = e
            }
        }
        throw last ?: IOException("Keine Daten")
    }

    private fun iso(daysBack: Int): String {
        val cal = Calendar.getInstance(); cal.add(Calendar.DAY_OF_YEAR, -daysBack)
        return SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(cal.time)
    }

    /** Wie [withRecentDates], aber Datum als yyyy-MM-dd (Wochenende/Feiertage überspringen) */
    private fun withRecentIsoDates(block: (String) -> BankRates): BankRates {
        var last: Exception? = null
        for (d in 0..6) {
            try {
                return block(iso(d))
            } catch (e: Exception) {
                last = e
            }
        }
        throw last ?: IOException("Keine Daten")
    }

    // ---------- Quellen ----------

    /** EZB: Kurse je 1 EUR */
    private fun ecb(): BankRates {
        val xml = get("https://www.ecb.europa.eu/stats/eurofxref/eurofxref-daily.xml")
        val m = HashMap<String, Double>()
        Regex("<Cube\\s+currency=['\"](\\w{3})['\"]\\s+rate=['\"]([\\d.]+)['\"]").findAll(xml).forEach {
            val r = num(it.groupValues[2]) ?: return@forEach
            m[it.groupValues[1]] = 1.0 / r          // EUR je 1 Fremdwährung
        }
        val date = Regex("time=['\"]([\\d-]+)['\"]").find(xml)?.groupValues?.get(1) ?: ""
        return BankRates("EUR", m, date)
    }

    private fun nbrb(): BankRates {
        val arr = JSONArray(get("https://api.nbrb.by/exrates/rates?periodicity=0"))
        val m = HashMap<String, Double>(); var date = ""
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            put(m, o.optString("Cur_Abbreviation"), o.optDouble("Cur_OfficialRate").takeIf { it > 0 }, o.optDouble("Cur_Scale", 1.0))
            if (date.isEmpty()) date = o.optString("Date").take(10)
        }
        return BankRates("BYN", m, date)
    }

    private fun cbr(): BankRates {
        val xml = get("https://www.cbr.ru/scripts/XML_daily.asp")
        val m = HashMap<String, Double>()
        blocks(xml, "Valute").forEach { b -> put(m, tag(b, "CharCode"), num(tag(b, "Value")), num(tag(b, "Nominal"))) }
        return BankRates("RUB", m, attr(xml, "Date") ?: "")
    }

    private fun nbp(): BankRates {
        val m = HashMap<String, Double>(); var date = ""
        for (table in listOf("B", "A")) {   // A zuletzt: Tabelle A hat Vorrang
            runCatching {
                val t = JSONArray(get("https://api.nbp.pl/api/exchangerates/tables/$table/?format=json")).getJSONObject(0)
                if (table == "A" || date.isEmpty()) date = t.optString("effectiveDate")
                val rates = t.getJSONArray("rates")
                for (i in 0 until rates.length()) {
                    val r = rates.getJSONObject(i)
                    put(m, r.optString("code"), r.optDouble("mid").takeIf { it > 0 })
                }
            }
        }
        return BankRates("PLN", m, date)
    }

    private fun nbu(): BankRates {
        val arr = JSONArray(get("https://bank.gov.ua/NBUStatService/v1/statdirectory/exchange?json"))
        val m = HashMap<String, Double>(); var date = ""
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            put(m, o.optString("cc"), o.optDouble("rate").takeIf { it > 0 })
            if (date.isEmpty()) date = o.optString("exchangedate")
        }
        return BankRates("UAH", m, date)
    }

    /** Text: "Country|Currency|Amount|Code|Rate" */
    private fun cnb(): BankRates {
        val txt = get("https://www.cnb.cz/en/financial-markets/foreign-exchange-market/central-bank-exchange-rate-fixing/central-bank-exchange-rate-fixing/daily.txt")
        val lines = txt.lines()
        val m = HashMap<String, Double>()
        lines.drop(2).forEach { l ->
            val p = l.split("|")
            if (p.size >= 5) put(m, p[3], num(p[4]), num(p[2]))
        }
        return BankRates("CZK", m, lines.firstOrNull()?.substringBefore("#")?.trim() ?: "")
    }

    private fun bnr(): BankRates {
        val xml = get("https://www.bnr.ro/nbrfxrates.xml")
        val m = HashMap<String, Double>()
        Regex("<Rate\\b([^>]*)>([^<]+)</Rate>").findAll(xml).forEach {
            val a = it.groupValues[1]
            put(m, attr(a, "currency"), num(it.groupValues[2]), num(attr(a, "multiplier")) ?: 1.0)
        }
        return BankRates("RON", m, Regex("<Cube\\s+date=\"([\\d-]+)\"").find(xml)?.groupValues?.get(1) ?: "")
    }

    /** Mittelwert aus Devisen-Ankauf und -Verkauf */
    private fun tcmb(): BankRates {
        val xml = get("https://www.tcmb.gov.tr/kurlar/today.xml")
        val m = HashMap<String, Double>()
        blocks(xml, "Currency").forEach { b ->
            val buy = num(tag(b, "ForexBuying")); val sell = num(tag(b, "ForexSelling"))
            val v = when {
                buy != null && sell != null -> (buy + sell) / 2
                else -> buy ?: sell
            }
            put(m, attr(b, "CurrencyCode") ?: attr(b, "Kod"), v, num(tag(b, "Unit")))
        }
        return BankRates("TRY", m, attr(xml, "Date") ?: "")
    }

    private fun nbk(): BankRates {
        val xml = get("https://nationalbank.kz/rss/rates_all.xml")
        val m = HashMap<String, Double>(); var date = ""
        blocks(xml, "item").forEach { b ->
            put(m, tag(b, "title"), num(tag(b, "description")), num(tag(b, "quant")))
            if (date.isEmpty()) date = tag(b, "pubDate") ?: ""
        }
        return BankRates("KZT", m, date)
    }

    private fun nbg(): BankRates {
        val arr = JSONArray(get("https://nbg.gov.ge/gw/api/ct/monetarypolicy/currencies/en/json"))
        val first = arr.getJSONObject(0)
        val cur = first.getJSONArray("currencies")
        val m = HashMap<String, Double>()
        for (i in 0 until cur.length()) {
            val o = cur.getJSONObject(i)
            put(m, o.optString("code"), o.optDouble("rate").takeIf { it > 0 }, o.optDouble("quantity", 1.0))
        }
        return BankRates("GEL", m, first.optString("date").take(10))
    }

    private fun cbu(): BankRates {
        val arr = JSONArray(get("https://cbu.uz/en/arkhiv-kursov-valyut/json/"))
        val m = HashMap<String, Double>(); var date = ""
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            put(m, o.optString("Ccy"), num(o.optString("Rate")), num(o.optString("Nominal")))
            if (date.isEmpty()) date = o.optString("Date")
        }
        return BankRates("UZS", m, date)
    }

    private fun cbar(date: String): BankRates {
        val xml = get("https://www.cbar.az/currencies/$date.xml")
        val m = HashMap<String, Double>()
        blocks(xml, "Valute").forEach { b -> put(m, attr(b, "Code"), num(tag(b, "Value")), num(tag(b, "Nominal"))) }
        if (m.isEmpty()) throw IOException("CBAR leer")
        return BankRates("AZN", m, date)
    }

    private fun bnm(date: String): BankRates {
        val xml = get("https://www.bnm.md/en/official_exchange_rates?get_xml=1&date=$date")
        val m = HashMap<String, Double>()
        blocks(xml, "Valute").forEach { b -> put(m, tag(b, "CharCode"), num(tag(b, "Value")), num(tag(b, "Nominal"))) }
        if (m.isEmpty()) throw IOException("BNM leer")
        return BankRates("MDL", m, date)
    }

    private fun nbkr(): BankRates {
        val xml = get("https://www.nbkr.kg/XML/daily.xml")
        val m = HashMap<String, Double>()
        blocks(xml, "Currency").forEach { b -> put(m, attr(b, "ISOCode"), num(tag(b, "Value")), num(tag(b, "Nominal"))) }
        return BankRates("KGS", m, attr(xml, "Date") ?: "")
    }

    /** Bank of Canada Valet: Reihen "FXUSDCAD" usw. = CAD je 1 Fremdwährung */
    private fun boc(): BankRates {
        val o = JSONObject(get("https://www.bankofcanada.ca/valet/observations/group/FX_RATES_DAILY/json?recent=1"))
        val obs = o.getJSONArray("observations")
        val last = obs.getJSONObject(obs.length() - 1)
        val m = HashMap<String, Double>()
        val keys = last.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            if (k.startsWith("FX") && k.endsWith("CAD") && k.length == 8) {
                put(m, k.substring(2, 5), num(last.optJSONObject(k)?.optString("v")))
            }
        }
        return BankRates("CAD", m, last.optString("d"))
    }

    private fun boi(): BankRates {
        val o = JSONObject(get("https://boi.org.il/PublicApi/GetExchangeRates"))
        val arr = o.getJSONArray("exchangeRates")
        val m = HashMap<String, Double>(); var date = ""
        for (i in 0 until arr.length()) {
            val r = arr.getJSONObject(i)
            put(m, r.optString("key"), r.optDouble("currentExchangeRate").takeIf { it > 0 }, r.optDouble("unit", 1.0))
            if (date.isEmpty()) date = r.optString("lastUpdate").take(10)
        }
        return BankRates("ILS", m, date)
    }

    /**
     * Bank Negara Malaysia (Open API, ohne Schlüssel): MYR je [unit] Fremdwährung.
     * Mittelkurs 12:00 Uhr; falls nicht vorhanden Mittel aus Ankauf/Verkauf.
     */
    private fun bnmy(): BankRates {
        val accept = mapOf("Accept" to "application/vnd.BNM.API.v1+json")
        val o = runCatching {
            JSONObject(request("https://api.bnm.gov.my/public/exchange-rate?session=1200&quote=rm", accept, null))
        }.getOrElse {
            JSONObject(request("https://api.bnm.gov.my/public/exchange-rate", accept, null))
        }
        val arr = o.getJSONArray("data")
        val m = HashMap<String, Double>(); var date = ""
        for (i in 0 until arr.length()) {
            val x = arr.getJSONObject(i)
            val rate = x.optJSONObject("rate") ?: continue
            val mid = num(rate.optString("middle_rate").takeIf { it != "null" })
            val buy = num(rate.optString("buying_rate").takeIf { it != "null" })
            val sell = num(rate.optString("selling_rate").takeIf { it != "null" })
            val v = mid ?: if (buy != null && sell != null) (buy + sell) / 2 else buy ?: sell
            put(m, x.optString("currency_code"), v, x.optDouble("unit", 1.0))
            if (date.isEmpty()) date = rate.optString("date")
        }
        return BankRates("MYR", m, date)
    }

    /**
     * Reserve Bank of Australia (RSS im „cb“-Format): Wert = Fremdwährung je 1 AUD
     * -> umrechnen in AUD je 1 Fremdwährung.
     */
    private fun rba(): BankRates {
        val xml = get("https://www.rba.gov.au/rss/rss-cb-exchange-rates.xml")
        val m = HashMap<String, Double>(); var date = ""
        blocks(xml, "item").forEach { b ->
            val target = tag(b, "cb:targetCurrency") ?: return@forEach
            if (target.equals("TWI", true)) return@forEach      // Handelsgewichteter Index, keine Währung
            val base = tag(b, "cb:baseCurrency")
            if (base != null && !base.equals("AUD", true)) return@forEach
            val v = num(tag(b, "cb:value")) ?: return@forEach
            put(m, target, 1.0 / v)
            if (date.isEmpty()) date = (tag(b, "cb:period") ?: tag(b, "dc:date") ?: "").take(10)
        }
        return BankRates("AUD", m, date)
    }

    /**
     * Bank Indonesia, „Kurs Transaksi BI“: Mittel aus Ankauf/Verkauf, IDR je Nennwert.
     * Erst HTTP GET, bei Ablehnung SOAP 1.1. Feldnamen werden tolerant gesucht.
     */
    private fun bi(date: String): BankRates {
        val xml = runCatching {
            get("https://www.bi.go.id/biwebservice/wskursbi.asmx/getSubKursLokal2?tgl=$date")
        }.getOrElse {
            val env = "<?xml version=\"1.0\" encoding=\"utf-8\"?>" +
                "<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\">" +
                "<soap:Body><getSubKursLokal2 xmlns=\"http://tempuri.org/\"><tgl>$date</tgl></getSubKursLokal2></soap:Body>" +
                "</soap:Envelope>"
            request(
                "https://www.bi.go.id/biwebservice/wskursbi.asmx",
                mapOf("Content-Type" to "text/xml; charset=utf-8", "SOAPAction" to "\"http://tempuri.org/getSubKursLokal2\"", "Accept" to "text/xml"),
                env
            )
        }
        fun field(block: String, part: String): String? =
            Regex("<(\\w*$part\\w*)\\b[^>]*>([^<]*)</\\1>", RegexOption.IGNORE_CASE).find(block)?.groupValues?.get(2)?.trim()
        val m = HashMap<String, Double>()
        blocks(xml, "Table").forEach { b ->
            val code = field(b, "mts") ?: return@forEach
            val buy = num(field(b, "beli")); val sell = num(field(b, "jual"))
            val v = if (buy != null && sell != null) (buy + sell) / 2 else buy ?: sell
            put(m, code, v, num(field(b, "nil")) ?: 1.0)
        }
        if (m.isEmpty()) throw IOException("BI leer")
        return BankRates("IDR", m, date)
    }

    /**
     * Notenbank-Kurse über Frankfurter (frankfurter.dev, frei, ohne Schlüssel).
     * /v2/providers/{p}/rates?base={home}: Zeilen {date, base, quote, rate} = quote je 1 home
     * -> umrechnen in home je 1 quote.
     */
    private fun frankfurter(provider: String, home: String): BankRates {
        val arr = JSONArray(get("https://api.frankfurter.dev/v2/providers/$provider/rates?base=" + home.lowercase(Locale.ROOT)))
        val m = HashMap<String, Double>(); var date = ""
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (!o.optString("base").equals(home, true)) continue
            val v = o.optDouble("rate").takeIf { it.isFinite() && it > 0 } ?: continue
            put(m, o.optString("quote"), 1.0 / v)
            val d = o.optString("date")
            if (d > date) date = d
        }
        if (m.isEmpty()) throw IOException("Frankfurter $provider leer")
        return BankRates(home, m, date)
    }
}
