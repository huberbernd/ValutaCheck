package de.valutacheck.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.valutacheck.data.Expr
import de.valutacheck.data.Fmt
import de.valutacheck.data.RateSnapshot
import de.valutacheck.data.RateSources
import de.valutacheck.data.RatesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

data class UiState(
    val selected: List<String>,
    val activeIndex: Int,
    val input: String,
    val snapshot: RateSnapshot?,
    val loading: Boolean = false,
    val keypadVisible: Boolean = true,
    val calcMode: Boolean = false,
    val decimals: Int = 4,
    /** Ganze Zahlen in der Eingabezeile ohne Komma/blasse Nachkommastellen */
    val wholeNoComma: Boolean = true,
    val source: String = RateSources.MARKET,
    val autoRefresh: Boolean = true,
    val prefetchWifi: Boolean = true,
    /** Manuelles Vorladen aller Kursverläufe: null = läuft nicht, sonst Fortschritt 0..1 */
    val prefetchProgress: Float? = null,
    /** Manuelles Vorladen ist vollständig durchgelaufen (Hinweis „fertig“) */
    val prefetchDone: Boolean = false,
    /** Zeitpunkt (ms) des letzten vollständigen manuellen Vorladens, 0 = noch nie */
    val prefetchAllAt: Long = 0L,
    val accent: Int = DEFAULT_ACCENT,
    val bgStyle: Int = DEFAULT_BG,
    val header: String = DEFAULT_HEADER,
    val headerVersion: Long = 0L,
    val quickValues: List<String> = DEFAULT_QUICK,
    val headerAlpha: Float = DEFAULT_HEADER_ALPHA,
    val quickAlpha: Float = DEFAULT_QUICK_ALPHA,
    val language: String = "system",
    /** Bank-/Wechselgebühr in % (0 = aus), wird nur von umgerechneten Beträgen abgezogen */
    val feePercent: Float = DEFAULT_FEE,
    /** Gebühr an/aus (Taste im Tastenfeld); der Prozentwert bleibt beim Ausschalten gespeichert */
    val feeOn: Boolean = false,
    /** Zuletzt entfernte Währung (Code, Position) für „Rückgängig“; null = nichts zum Zurückholen */
    val lastRemoved: Pair<String, Int>? = null,
    /** Schriftgröße der Währungszeilen (1.0 = Standard) */
    val textScale: Float = DEFAULT_TEXT_SCALE,
    val hexAccent: String = "",
    val hexBg: String = "",
    val hexRow: String = "",
    val hexKey: String = "",
    val hexText: String = "",
    /** Eigene Hintergrundfarbe der Einstellungsseite */
    val hexSettingsBg: String = "",
    /** Eigene Kartenfarbe der Einstellungsseite */
    val hexCard: String = DEFAULT_CARD_HEX,
    /** v2.77: Schalter „Eigene Farben (Hex)“ */
    val hexOn: Boolean = false,
    val message: S? = null,
) {
    /** v2.43: Liste darf leer sein -> "" */
    val activeCode: String get() = selected.getOrNull(activeIndex) ?: ""

    val amount: Double get() = Expr.evaluate(input) ?: 0.0

    fun valueFor(index: Int): Double? {
        val rates = snapshot?.rates ?: return null
        val from = rates[activeCode] ?: return null
        val to = rates[selected.getOrNull(index) ?: return null] ?: return null
        return amount / from * to
    }

    /** Wirksame Gebühr in % (0, wenn ausgeschaltet) */
    val effectiveFee: Float get() = if (feeOn) feePercent else 0f

    /**
     * Angezeigter (großer) Betrag einer Zeile = echter Kurs, ohne Gebühr. Wird beim Antippen
     * einer Zeile übernommen -> die Gebühr wird nicht mehr bei jedem Zeilenwechsel erneut abgezogen.
     */
    fun displayValueFor(index: Int): Double? = valueFor(index)

    /** Betrag nach Bank-/Wechselgebühr (kleine zweite Zeile); null für die aktive Zeile oder ohne Gebühr */
    fun afterFeeFor(index: Int): Double? {
        if (index == activeIndex || effectiveFee <= 0f) return null
        return valueFor(index)?.let { it * (1.0 - effectiveFee / 100.0) }
    }

    /** Kurs: 1 [base] = x [target] */
    fun rate(base: String, target: String): Double? {
        val rates = snapshot?.rates ?: return null
        val b = rates[base] ?: return null
        val t = rates[target] ?: return null
        return t / b
    }
}

val DEFAULT_QUICK = listOf("100", "50", "25", "1")

/** Währungen bei Neuinstallation, genau in dieser Reihenfolge */
/** v2.33: Startliste bei Neuinstallation passend zur Region des Handys (BTC oben, Landeswährung aktiv) */
val DEFAULT_SELECTED: List<String> get() = de.valutacheck.data.StartCurrencies.forDevice()

class ConverterViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = RatesRepository(app)
    private val prefs = app.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** Zuletzt gespeicherte Werte – es werden nur geänderte Einstellungen geschrieben (vor init deklariert) */
    private var persisted: Map<String, Any> = emptyMap()

    private val _state = MutableStateFlow(loadState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        persisted = prefValues(_state.value)
        val s = _state.value
        if (s.autoRefresh || s.snapshot == null) refresh(silent = true)
        // Kursverläufe der ausgewählten Währungen im Hintergrund vorladen
        viewModelScope.launch {
            kotlinx.coroutines.delay(4000)
            val st = _state.value
            runCatching { repo.prefetch(st.selected, long = st.prefetchWifi && onUnmetered()) }
        }
        // Update-Hinweis (nur GitHub-Version, höchstens einmal am Tag)
        if (de.valutacheck.BuildConfig.UPDATE_REPO.isNotEmpty()) viewModelScope.launch {
            kotlinx.coroutines.delay(6000)
            runCatching {
                de.valutacheck.data.UpdateCheck.check(
                    getApplication(), de.valutacheck.BuildConfig.UPDATE_REPO,
                    de.valutacheck.BuildConfig.VERSION_NAME
                )
            }
        }
    }

    /** Update-Karte angetippt, ohne dass ein Update bekannt ist: sofort bei GitHub nachsehen */
    fun checkUpdateNow() {
        if (de.valutacheck.BuildConfig.UPDATE_REPO.isEmpty()) return
        viewModelScope.launch {
            runCatching {
                de.valutacheck.data.UpdateCheck.check(
                    getApplication(), de.valutacheck.BuildConfig.UPDATE_REPO,
                    de.valutacheck.BuildConfig.VERSION_NAME, force = true
                )
            }
        }
    }

    /** WLAN bzw. Verbindung ohne Datenvolumen-Begrenzung */
    private var prefetchJob: kotlinx.coroutines.Job? = null

    /** WLAN / unbegrenzte Verbindung? (für den Hinweis vor dem manuellen Vorladen) */
    fun isUnmetered(): Boolean = onUnmetered()

    /** Alle Zeiträume (7 T bis Max) der ausgewählten Währungen laden – unabhängig von WLAN/mobilen Daten */
    fun prefetchAllNow() {
        if (prefetchJob?.isActive == true) return
        set { it.copy(prefetchProgress = 0f, prefetchDone = false) }
        prefetchJob = viewModelScope.launch {
            var last = -1
            val ok = runCatching {
                repo.prefetch(_state.value.selected, long = true) { p ->
                    val pct = (p * 100).toInt()
                    if (pct != last) {   // nur bei geänderter Prozentzahl neu zeichnen
                        last = pct
                        _state.update { it.copy(prefetchProgress = p.coerceIn(0f, 1f)) }
                    }
                }
            }.isSuccess
            if (ok) {
                val now = System.currentTimeMillis()
                prefs.edit().putLong("prefetchAllAt", now).apply()
                _state.update { it.copy(prefetchProgress = null, prefetchDone = true, prefetchAllAt = now) }
            } else {
                _state.update { it.copy(prefetchProgress = null, prefetchDone = false) }
            }
        }
    }

    fun cancelPrefetch() {
        prefetchJob?.cancel()
        prefetchJob = null
        _state.update { it.copy(prefetchProgress = null, prefetchDone = false) }
    }

    private fun onUnmetered(): Boolean = try {
        val cm = getApplication<Application>().getSystemService(android.net.ConnectivityManager::class.java)
        val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
        caps != null && caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    } catch (_: Exception) {
        false
    }

    private fun loadState(): UiState {
        // v2.43: gespeicherte leere Liste ("") bleibt leer; nur ohne Eintrag gelten die Startwährungen
        val sel = (prefs.getString("selected", null) ?: DEFAULT_SELECTED.joinToString(","))
            .split(",").filter { it.length in 2..5 }.distinct()
        // Standard: Euro (2. Zeile) ist aktiv
        val active = prefs.getInt("active", 1).coerceIn(0, maxOf(sel.lastIndex, 0))
        val input = prefs.getString("input", null)?.takeIf { Expr.evaluate(it) != null } ?: "100"
        return UiState(
            selected = sel,
            activeIndex = active,
            input = input,
            snapshot = repo.loadCached(),
            decimals = prefs.getInt("decimals", 4),
            wholeNoComma = prefs.getBoolean("wholeNoComma", true),
            source = RateSources.normalize(prefs.getString("source", RateSources.MARKET)),
            autoRefresh = prefs.getBoolean("autoRefresh", true),
            prefetchWifi = prefs.getBoolean("prefetchWifi", true),
            prefetchAllAt = prefs.getLong("prefetchAllAt", 0L),
            accent = prefs.getInt("accent", DEFAULT_ACCENT),
            bgStyle = prefs.getInt("bgStyle", DEFAULT_BG),
            header = prefs.getString("header", DEFAULT_HEADER) ?: DEFAULT_HEADER,
            headerVersion = prefs.getLong("headerVersion", 0L),
            quickValues = prefs.getString("quick", null)
                ?.split(";")
                ?.let { l -> List(4) { i -> l.getOrElse(i) { "" } } }
                ?: DEFAULT_QUICK,
            headerAlpha = prefs.getFloat("headerAlpha", DEFAULT_HEADER_ALPHA).coerceIn(0f, 1f),
            quickAlpha = prefs.getFloat("quickAlpha", DEFAULT_QUICK_ALPHA).coerceIn(0f, 1f),
            language = prefs.getString("language", "system") ?: "system",
            feePercent = prefs.getFloat("feePercent", DEFAULT_FEE).coerceIn(0f, 10f),
            feeOn = feeOnFromPrefs(prefs),
            textScale = prefs.getFloat("textScale", DEFAULT_TEXT_SCALE).coerceIn(0.7f, 1.15f),
            hexAccent = prefs.getString("hexAccent", "") ?: "",
            hexBg = prefs.getString("hexBg", "") ?: "",
            hexRow = prefs.getString("hexRow", "") ?: "",
            hexKey = prefs.getString("hexKey", "") ?: "",
            hexText = prefs.getString("hexText", "") ?: "",
            hexSettingsBg = prefs.getString("hexSettingsBg", "") ?: "",
            hexCard = prefs.getString("hexCard", "")?.ifEmpty { null } ?: DEFAULT_CARD_HEX,
            hexOn = HexSwitch.isOn(prefs),
        )
    }

    private fun prefValues(s: UiState): Map<String, Any> = mapOf(
        "selected" to s.selected.joinToString(","),
        "active" to s.activeIndex,
        "input" to s.input,
        "decimals" to s.decimals,
        "wholeNoComma" to s.wholeNoComma,
        "source" to s.source,
        "autoRefresh" to s.autoRefresh,
        "prefetchWifi" to s.prefetchWifi,
        "accent" to s.accent,
        "bgStyle" to s.bgStyle,
        "header" to s.header,
        "headerVersion" to s.headerVersion,
        "quick" to s.quickValues.joinToString(";"),
        "headerAlpha" to s.headerAlpha,
        "quickAlpha" to s.quickAlpha,
        "language" to s.language,
        "feePercent" to s.feePercent,
        "feeOn" to s.feeOn,
        "textScale" to s.textScale,
        "hexAccent" to s.hexAccent,
        "hexBg" to s.hexBg,
        "hexRow" to s.hexRow,
        "hexKey" to s.hexKey,
        "hexText" to s.hexText,
        "hexSettingsBg" to s.hexSettingsBg,
        "hexCard" to s.hexCard,
        HexSwitch.KEY to s.hexOn,
    )

    private fun persist() {
        val values = prefValues(_state.value)
        val changed = values.filter { (k, v) -> persisted[k] != v }
        if (changed.isEmpty()) return
        val e = prefs.edit()
        for ((k, v) in changed) {
            when (v) {
                is String -> e.putString(k, v)
                is Int -> e.putInt(k, v)
                is Long -> e.putLong(k, v)
                is Float -> e.putFloat(k, v)
                is Boolean -> e.putBoolean(k, v)
            }
        }
        e.apply()
        persisted = values
        updateWidgets()
    }

    private var widgetJob: kotlinx.coroutines.Job? = null

    /** Startbildschirm-Widgets nachziehen (gebündelt, nicht bei jedem Tastendruck) */
    private fun updateWidgets() {
        widgetJob?.cancel()
        widgetJob = viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            kotlinx.coroutines.delay(600)
            de.valutacheck.widget.Widgets.render(getApplication())
        }
    }

    private fun set(transform: (UiState) -> UiState) {
        _state.update(transform)
        persist()
    }

    // ---------- Kurse ----------

    fun refresh(silent: Boolean = false) {
        if (_state.value.loading) return
        _state.update { it.copy(loading = true) }
        viewModelScope.launch {
            try {
                val snap = repo.fetch(_state.value.source)
                _state.update {
                    it.copy(snapshot = snap, loading = false, message = if (silent) null else S.MSG_UPDATED)
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        loading = false,
                        message = if (it.snapshot != null) S.MSG_OFFLINE_CACHED
                        else S.MSG_OFFLINE_NONE
                    )
                }
            }
        }
    }

    suspend fun history(base: String, target: String, days: Int): List<Pair<LocalDate, Double>> =
        repo.history(base, target, days)

    suspend fun historyRange(base: String, target: String, from: LocalDate, to: LocalDate): List<Pair<LocalDate, Double>> =
        repo.historyRange(base, target, from, to)

    suspend fun historyRangeCached(base: String, target: String, from: LocalDate, to: LocalDate): List<Pair<LocalDate, Double>> =
        repo.historyRangeCached(base, target, from, to)

    suspend fun rateOn(base: String, target: String, date: LocalDate): Double? =
        repo.rateOn(base, target, date)

    suspend fun dayCurve(base: String, target: String, date: LocalDate): List<Pair<LocalDate, Double>> =
        repo.dayCurve(base, target, date)

    suspend fun historyCached(base: String, target: String, days: Int): List<Pair<LocalDate, Double>> =
        repo.historyCached(base, target, days)

    fun clearMessage() = _state.update { it.copy(message = null) }

    // ---------- Tastatur ----------

    private fun currentNumber(input: String): String {
        val idx = input.indexOfLast { Expr.isOp(it) }
        return if (idx >= 0) input.substring(idx + 1) else input
    }

    fun digit(d: Char) = set { s ->
        if (s.input.length >= 30) return@set s
        val num = currentNumber(s.input)
        val newInput = when {
            num == "0" -> s.input.dropLast(1) + d
            num == "-0" -> s.input.dropLast(1) + d
            else -> s.input + d
        }
        s.copy(input = newInput)
    }

    fun dot() = set { s ->
        val num = currentNumber(s.input)
        when {
            num.contains('.') -> s
            num.isEmpty() || num == "-" -> s.copy(input = s.input + "0.")
            else -> s.copy(input = s.input + ".")
        }
    }

    fun operator(op: Char) = set { s ->
        val last = s.input.lastOrNull() ?: return@set s
        when {
            Expr.isOp(last) -> s.copy(input = s.input.dropLast(1) + op)
            last == '.' -> s.copy(input = s.input + "0" + op)
            else -> s.copy(input = s.input + op)
        }
    }

    fun backspace() = set { s ->
        val n = s.input.dropLast(1)
        s.copy(input = if (n.isEmpty() || n == "-") "0" else n)
    }

    fun clear() = set { it.copy(input = "0") }

    fun equalsKey() = set { s ->
        val v = Expr.evaluate(s.input)
        s.copy(input = if (v != null) Fmt.plain(v, 8) else s.input, calcMode = false)
    }

    fun toggleCalc() {
        if (_state.value.calcMode) equalsKey()
        else set { it.copy(calcMode = true, keypadVisible = true) }
    }

    fun hideKeypad() = set { s ->
        val v = Expr.evaluate(s.input)
        s.copy(
            keypadVisible = false,
            calcMode = false,
            input = if (v != null && Expr.hasOps(s.input)) Fmt.plain(v, 8) else s.input
        )
    }

    // ---------- Zeilen ----------

    fun selectRow(i: Int) = set { s ->
        if (i !in s.selected.indices) return@set s
        if (i == s.activeIndex) return@set s.copy(keypadVisible = true)
        // angezeigten Betrag übernehmen (inkl. Gebühr), damit die Zahl beim Antippen nicht springt
        val v = s.displayValueFor(i)
        s.copy(
            activeIndex = i,
            input = if (v != null) Fmt.plain(v, s.decimals) else "0",
            keypadVisible = true,
            calcMode = false,
        )
    }

    fun addCurrency(code: String) = set { s ->
        if (code in s.selected) s
        else if (s.selected.isEmpty()) s.copy(selected = listOf(code), activeIndex = 0, keypadVisible = true)
        else s.copy(selected = s.selected + code)
    }

    /**
     * Mehrfachauswahl übernehmen: [codes] ist die neue Auswahl (bisherige in alter Reihenfolge,
     * neue in der Reihenfolge des Antippens angehängt). Bleibt die aktive Währung, ändert sich nichts
     * an Betrag/Zeile; fällt sie weg, wird wie beim Entfernen die erste verbliebene aktiv.
     */
    fun setSelection(codes: List<String>) = set { s ->
        val list = codes.distinct()
        // v2.42: eine Währung genügt (Papierkorb auch bei 2), leer geht nicht
        if (list.isEmpty()) return@set s
        if (list == s.selected) return@set s
        val activeNow = list.indexOf(s.activeCode)
        if (activeNow >= 0) return@set s.copy(selected = list, activeIndex = activeNow, lastRemoved = null)
        val keepOld = s.selected.indexOfFirst { it in list }
        if (keepOld < 0) return@set s.copy(
            selected = list, activeIndex = 0, lastRemoved = null,
            keypadVisible = s.keypadVisible || s.selected.isEmpty(),
        )
        val v = s.displayValueFor(keepOld)
        s.copy(
            selected = list,
            activeIndex = list.indexOf(s.selected[keepOld]),
            input = if (v != null) Fmt.plain(v, s.decimals) else "0",
            lastRemoved = null,
        )
    }

    fun replaceCurrency(index: Int, code: String) = set { s ->
        val list = s.selected.toMutableList()
        val existing = list.indexOf(code)
        if (existing == index) return@set s
        if (existing >= 0) {
            list[existing] = list[index]
        }
        list[index] = code
        s.copy(selected = list)
    }

    /** [undo] = false: ohne Rückgängig-Leiste (v2.37, Entfernen über den Papierkorb) */
    fun removeCurrency(index: Int, undo: Boolean = true) = set { s ->
        // v2.42: bis auf eine Währung entfernen (vorher mindestens 2)
        // v2.43: auch die letzte Währung darf weg (leere Liste)
        if (index !in s.selected.indices) return@set s
        if (s.selected.size == 1) {
            return@set s.copy(selected = emptyList(), activeIndex = 0, keypadVisible = false, calcMode = false,
                lastRemoved = if (undo) s.selected[0] to 0 else null)
        }
        var input = s.input
        var active = s.activeIndex
        if (index == active) {
            val newActive = if (index == 0) 1 else 0
            val v = s.displayValueFor(newActive)
            input = if (v != null) Fmt.plain(v, s.decimals) else "0"
            active = newActive
        }
        val removed = s.selected[index]
        val list = s.selected.toMutableList().also { it.removeAt(index) }
        if (active > index) active -= 1
        s.copy(
            selected = list, activeIndex = active.coerceIn(0, maxOf(list.lastIndex, 0)), input = input,
            lastRemoved = if (undo) removed to index else null,
        )
    }

    /** „Rückgängig“: zuletzt entfernte Währung an ihre alte Stelle zurück */
    fun undoRemove() = set { s ->
        val (code, index) = s.lastRemoved ?: return@set s
        if (code in s.selected) return@set s.copy(lastRemoved = null)
        val at = index.coerceIn(0, s.selected.size)
        val list = s.selected.toMutableList().also { it.add(at, code) }
        val active = if (s.activeIndex >= at) s.activeIndex + 1 else s.activeIndex
        s.copy(selected = list, activeIndex = active, lastRemoved = null)
    }

    /** Rückgängig-Leiste abgelaufen */
    fun clearUndo() = _state.update { it.copy(lastRemoved = null) }

    /** Sortieren durch Ziehen: Währung von [from] nach [to] verschieben, aktive Zeile wandert mit */
    fun moveTo(from: Int, to: Int) = set { s ->
        if (from !in s.selected.indices || to !in s.selected.indices || from == to) return@set s
        val list = s.selected.toMutableList()
        val code = list.removeAt(from)
        list.add(to, code)
        s.copy(selected = list, activeIndex = list.indexOf(s.activeCode).coerceAtLeast(0))
    }

    fun move(index: Int, delta: Int) = set { s ->
        val j = index + delta
        if (j !in s.selected.indices) return@set s
        val list = s.selected.toMutableList()
        val tmp = list[index]; list[index] = list[j]; list[j] = tmp
        val active = when (s.activeIndex) {
            index -> j
            j -> index
            else -> s.activeIndex
        }
        s.copy(selected = list, activeIndex = active)
    }

    // ---------- Schnellwahl ----------

    /** Wert eines Schnellwahl-Buttons in die aktive Zeile übernehmen. */
    fun applyQuick(i: Int) = set { s ->
        val v = s.quickValues.getOrElse(i) { "" }
        if (v.isBlank()) return@set s
        val last = s.input.lastOrNull()
        if (s.calcMode && last != null && Expr.isOp(last)) {
            s.copy(input = s.input + v)          // im Rechnermodus nach Operator anhängen
        } else {
            s.copy(input = v)
        }
    }

    fun setQuick(i: Int, raw: String) = set { s ->
        val cleaned = raw.trim().replace(',', '.').replace(" ", "")
        val value = cleaned.toDoubleOrNull()
        val stored = if (value == null || value < 0 || !value.isFinite()) "" else Fmt.plain(value, 6)
        s.copy(quickValues = s.quickValues.toMutableList().also { it[i] = stored })
    }

    // ---------- Aussehen ----------

    /** Vorausgewählte Akzentfarbe – hebt eine eigene Hex-Akzentfarbe auf */
    fun setAccent(i: Int) {
        AppColors.accentIndex = i
        // v2.77: bei ausgeschaltetem Hex-Schalter bleibt die gespeicherte Hex-Akzentfarbe erhalten
        set { if (it.hexOn) it.copy(accent = i, hexAccent = "") else it.copy(accent = i) }
        applyHex()
    }

    /** Vorausgewählter Hintergrund – hebt eigene Hex-Farben für Hintergrund, Zeilen und Tastenfeld auf */
    fun setBgStyle(i: Int) {
        AppColors.bgIndex = i
        set { it.copy(bgStyle = i, hexBg = "", hexRow = "", hexKey = "") }
        applyHex()
    }

    fun setHeader(h: String) = set { it.copy(header = h) }

    /** v2.32: Vorlage anwenden (Farben + Kopfbild); eigene Akzent-/Textfarbe wird aufgehoben */
    fun applyTemplate(t: ThemeTemplate) {
        AppColors.accentIndex = t.accent
        AppColors.bgIndex = t.bg
        set {
            it.copy(
                accent = t.accent, bgStyle = t.bg, header = t.header,
                // v2.77: bei ausgeschaltetem Hex-Schalter bleiben eigene Akzent-/Textfarbe gespeichert
                hexAccent = if (it.hexOn) "" else it.hexAccent, hexText = if (it.hexOn) "" else it.hexText,
                hexBg = t.hexBg, hexRow = t.hexRow, hexKey = t.hexKey,
            )
        }
        applyHex()
    }

    enum class HexTarget { ACCENT, BG, ROW, KEY, TEXT, SETTINGS_BG, CARD }

    /** Eigene Hex-Farbe setzen (leer = Standard). Ungültige Eingaben bleiben stehen, wirken aber nicht. */
    fun setHex(target: HexTarget, raw: String) {
        val v = raw.uppercase().filter { it == '#' || it in '0'..'9' || it in 'A'..'F' }.take(9)
        set {
            when (target) {
                HexTarget.ACCENT -> it.copy(hexAccent = v)
                HexTarget.BG -> it.copy(hexBg = v)
                HexTarget.ROW -> it.copy(hexRow = v)
                HexTarget.KEY -> it.copy(hexKey = v)
                HexTarget.TEXT -> it.copy(hexText = v)
                HexTarget.SETTINGS_BG -> it.copy(hexSettingsBg = v)
                HexTarget.CARD -> it.copy(hexCard = v)
            }
        }
        applyHex()
    }

    /** Themefarben auf die Voreinstellung zurücksetzen: Akzent, Hintergrund und alle eigenen Hex-Farben */
    fun resetHex() {
        AppColors.accentIndex = DEFAULT_ACCENT
        AppColors.bgIndex = DEFAULT_BG
        set {
            it.copy(
                accent = DEFAULT_ACCENT, bgStyle = DEFAULT_BG,
                hexAccent = "", hexBg = "", hexRow = "", hexKey = "", hexText = "", hexSettingsBg = "", hexCard = DEFAULT_CARD_HEX,
                hexOn = false,
            )
        }
        applyHex()
    }

    /**
     * Layout auf Ursprung: Farben, Hintergrundbild und beide Deckkraft-Einstellungen.
     * Währungen, Beträge, Schnellwahl-Werte, Sprache und Kursquelle bleiben unverändert.
     */
    fun setFee(p: Float) = set { it.copy(feePercent = (Math.round(p * 10f) / 10f).coerceIn(0f, 10f), feeOn = true) }

    /** %-Taste: Gebühr an/aus, der Prozentwert bleibt erhalten */
    fun toggleFee() = set { it.copy(feeOn = !it.feeOn) }
    fun setFeeOn(on: Boolean) = set { it.copy(feeOn = on) }
    fun setTextScale(f: Float) = set { it.copy(textScale = (Math.round(f * 20f) / 20f).coerceIn(0.7f, 1.15f)) }

    /** App-Shortcut: [code] als aktive Zeile (wird bei Bedarf ergänzt), [other] in die Liste aufnehmen */
    fun shortcut(code: String, other: String?) = set { s ->
        var list = s.selected
        if (code !in list) list = list + code
        if (other != null && other !in list) list = list + other
        val idx = list.indexOf(code)
        if (idx == s.activeIndex && list == s.selected) return@set s.copy(keypadVisible = true)
        val v = s.copy(selected = list).displayValueFor(idx)
        s.copy(
            selected = list, activeIndex = idx,
            input = if (v != null) Fmt.plain(v, s.decimals) else s.input,
            keypadVisible = true, calcMode = false,
        )
    }

    fun resetLayout() {
        resetHex()
        // v2.55: auch die Widget-Farben und Icons zurücksetzen
        de.valutacheck.widget.Widgets.resetPrefs(prefs)
        AppColors.widgetResetVersion++
        updateWidgets()
        set { it.copy(header = DEFAULT_HEADER, headerAlpha = DEFAULT_HEADER_ALPHA, quickAlpha = DEFAULT_QUICK_ALPHA, textScale = DEFAULT_TEXT_SCALE) }
    }

    private fun applyHex() {
        val s = _state.value
        HexSwitch.apply(s.hexOn, s.hexAccent, s.hexBg, s.hexRow, s.hexKey, s.hexText, s.hexSettingsBg, s.hexCard)
    }

    /** v2.77: Schalter „Eigene Farben (Hex)“ – Werte bleiben beim Ausschalten gespeichert */
    fun setHexOn(on: Boolean) {
        set { it.copy(hexOn = on) }
        applyHex()
    }

    fun setHeaderAlpha(a: Float) = set { it.copy(headerAlpha = a.coerceIn(0f, 1f)) }
    fun setQuickAlpha(a: Float) = set { it.copy(quickAlpha = a.coerceIn(0f, 1f)) }

    fun setLanguage(code: String) {
        I18n.lang = code
        set { it.copy(language = code) }
        de.valutacheck.data.RateAlerts.refreshChannelName(getApplication())
    }

    /** Foto aus der Galerie verkleinert in den App-Speicher kopieren. */
    fun setHeaderPhoto(uri: Uri) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val resolver = app.contentResolver
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                    var sample = 1
                    while (bounds.outWidth / (sample * 2) >= 1400) sample *= 2
                    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                    val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                        ?: return@runCatching false
                    // Ausrichtung aus den EXIF-Daten übernehmen (Hochkant-Fotos sonst quer)
                    val bmp = rotateByExif(decoded, resolver.openInputStream(uri)?.use {
                        runCatching { android.media.ExifInterface(it).getAttributeInt(
                            android.media.ExifInterface.TAG_ORIENTATION, android.media.ExifInterface.ORIENTATION_NORMAL
                        ) }.getOrNull()
                    } ?: android.media.ExifInterface.ORIENTATION_NORMAL)
                    File(app.filesDir, HeaderPresets.PHOTO_FILE).outputStream().use {
                        bmp.compress(Bitmap.CompressFormat.JPEG, 90, it)
                    }
                    true
                }.getOrDefault(false)
            }
            if (ok) {
                set { it.copy(header = HeaderPresets.PHOTO, headerVersion = System.currentTimeMillis()) }
            } else {
                _state.update { it.copy(message = S.MSG_IMAGE_FAIL) }
            }
        }
    }

    private fun rotateByExif(bmp: Bitmap, orientation: Int): Bitmap {
        val m = android.graphics.Matrix()
        when (orientation) {
            android.media.ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
            android.media.ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
            android.media.ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(270f)
            android.media.ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.postScale(-1f, 1f)
            android.media.ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.postScale(1f, -1f)
            android.media.ExifInterface.ORIENTATION_TRANSPOSE -> { m.postRotate(90f); m.postScale(-1f, 1f) }
            android.media.ExifInterface.ORIENTATION_TRANSVERSE -> { m.postRotate(270f); m.postScale(-1f, 1f) }
            else -> return bmp
        }
        return Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
    }

    // ---------- Einstellungen ----------

    fun setDecimals(d: Int) = set { it.copy(decimals = d) }
    fun setWholeNoComma(b: Boolean) = set { it.copy(wholeNoComma = b) }

    fun setAutoRefresh(b: Boolean) = set { it.copy(autoRefresh = b) }
    fun setPrefetchWifi(b: Boolean) = set { it.copy(prefetchWifi = b) }

    fun setSource(src: String) {
        if (src == _state.value.source) return
        set { it.copy(source = src) }
        refresh()
    }
}
