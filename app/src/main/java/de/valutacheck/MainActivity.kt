package de.valutacheck

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.valutacheck.ui.AppColors
import de.valutacheck.ui.AppTheme
import de.valutacheck.ui.I18n
import de.valutacheck.ui.S
import de.valutacheck.ui.tr
import de.valutacheck.ui.ChartScreen
import de.valutacheck.ui.ConverterViewModel
import de.valutacheck.ui.MainScreen
import de.valutacheck.ui.PickerScreen
import de.valutacheck.ui.SettingsScreen
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        // Farben vor dem ersten Zeichnen setzen (kein Aufflackern)
        val prefs = getSharedPreferences("settings", MODE_PRIVATE)
        de.valutacheck.ui.ChartPeriodStore.init(this)
        AppColors.accentIndex = prefs.getInt("accent", de.valutacheck.ui.DEFAULT_ACCENT)
        AppColors.bgIndex = prefs.getInt("bgStyle", de.valutacheck.ui.DEFAULT_BG)
        I18n.lang = prefs.getString("language", "system") ?: "system"
        // v2.75: Kanalname „Kursalarme“ an die aktuelle Sprache anpassen (auch nach Wechsel der Systemsprache)
        de.valutacheck.data.RateAlerts.refreshChannelName(this)
        AppColors.applyCustom(
            prefs.getString("hexAccent", "") ?: "",
            prefs.getString("hexBg", "") ?: "",
            prefs.getString("hexRow", "") ?: "",
            prefs.getString("hexKey", "") ?: "",
            prefs.getString("hexText", "") ?: "",
            prefs.getString("hexSettingsBg", "") ?: "",
            prefs.getString("hexCard", "")?.ifEmpty { null } ?: de.valutacheck.ui.DEFAULT_CARD_HEX,
        )
        publishShortcuts()
        // v2.38: Hintergrund-Prüfung der Kursalarme sicherstellen (nur wenn ein Alarm aktiv ist)
        runCatching { de.valutacheck.data.RateAlerts.schedule(this) }
        pendingShortcut.value = intent?.getStringExtra(EXTRA_SHORTCUT)
        setContent { AppTheme { App(shortcut = pendingShortcut) } }
    }

    override fun onResume() {
        super.onResume()
        // v2.21: nach „Unbekannte Apps installieren“ zurück in der App -> Update-Installation fortsetzen
        if (de.valutacheck.BuildConfig.UPDATE_REPO.isNotEmpty()) de.valutacheck.data.UpdateInstaller.onResume(this)
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(EXTRA_SHORTCUT)?.let { pendingShortcut.value = it }
    }

    private val pendingShortcut = androidx.compose.runtime.mutableStateOf<String?>(null)

    /** App-Shortcuts (langes Drücken auf das App-Symbol), Beschriftung in der App-Sprache */
    private fun publishShortcuts() {
        try {
            val sm = getSystemService(android.content.pm.ShortcutManager::class.java) ?: return
            fun sc(id: String, label: String, icon: Int) =
                android.content.pm.ShortcutInfo.Builder(this, id)
                    .setShortLabel(label)
                    .setLongLabel(label)
                    .setIcon(android.graphics.drawable.Icon.createWithResource(this, icon))
                    .setIntent(
                        android.content.Intent(this, MainActivity::class.java)
                            .setAction(android.content.Intent.ACTION_VIEW)
                            .putExtra(EXTRA_SHORTCUT, id)
                    )
                    .build()
            sm.dynamicShortcuts = listOf(
                sc(SC_EUR_USD, "EUR → USD", R.drawable.ic_sc_swap),
                sc(SC_BTC, "BTC → EUR", R.drawable.ic_sc_btc),
                sc(SC_BTC_CHART, tr(S.HISTORY) + " BTC", R.drawable.ic_sc_chart),
            )
        } catch (_: Exception) {
        }
    }

    companion object {
        const val EXTRA_SHORTCUT = "shortcut"
        const val SC_EUR_USD = "eur_usd"
        const val SC_BTC = "btc"
        const val SC_BTC_CHART = "btc_chart"
    }
}

sealed interface Screen {
    data object Main : Screen
    data object Settings : Screen
    data class Picker(val replaceIndex: Int?) : Screen
    data class Chart(val base: String, val target: String, val compare: Boolean = false) : Screen
}

/** Speichert den aktuellen Bildschirm als kurzen Text (für rememberSaveable) */
private val ScreenSaver = androidx.compose.runtime.saveable.Saver<Screen, String>(
    save = {
        when (it) {
            Screen.Main -> "M"
            Screen.Settings -> "S"
            is Screen.Picker -> "P:" + (it.replaceIndex?.toString() ?: "")
            is Screen.Chart -> "C:" + it.base + ":" + it.target + ":" + (if (it.compare) "1" else "0")
        }
    },
    restore = { s ->
        val p = s.split(":")
        when (p[0]) {
            "S" -> Screen.Settings
            "P" -> Screen.Picker(p.getOrNull(1)?.toIntOrNull())
            "C" -> if (p.size >= 3) Screen.Chart(p[1], p[2], p.getOrNull(3) == "1") else Screen.Main
            else -> Screen.Main
        }
    }
)

@Composable
fun App(
    shortcut: androidx.compose.runtime.MutableState<String?> = remember { mutableStateOf(null) },
    vm: ConverterViewModel = viewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    // rememberSaveable: der geöffnete Bildschirm bleibt beim Drehen bzw. Neuerstellen der Activity erhalten
    var screen by androidx.compose.runtime.saveable.rememberSaveable(stateSaver = ScreenSaver) {
        mutableStateOf<Screen>(Screen.Main)
    }
    val context = LocalContext.current

    // App-Shortcut ausführen
    LaunchedEffect(shortcut.value) {
        when (shortcut.value) {
            MainActivity.SC_EUR_USD -> { vm.shortcut("EUR", "USD"); screen = Screen.Main }
            MainActivity.SC_BTC -> { vm.shortcut("BTC", "EUR"); screen = Screen.Main }
            MainActivity.SC_BTC_CHART -> screen = Screen.Chart("BTC", "EUR")
            else -> {
                // v2.38: Tippen auf eine Kursalarm-Benachrichtigung öffnet den Chart des Paares
                val p = shortcut.value?.split(":")
                if (p != null && p.size == 3 && p[0] == "chart") screen = Screen.Chart(p[1], p[2])
            }
        }
        shortcut.value = null
    }

    LaunchedEffect(state.message) {
        state.message?.let {
            Toast.makeText(context, tr(it), Toast.LENGTH_SHORT).show()
            vm.clearMessage()
        }
    }

    BackHandler(enabled = screen != Screen.Main) { screen = Screen.Main }

    // Wischen wie auf dem Homescreen: Beide Bildschirme liegen flach nebeneinander und folgen
    // gemeinsam dem Finger. Ab der Hälfte (oder schnellem Wischen) rastet der neue Bildschirm ein.
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var drag by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    var widthPx by remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
    var settleJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    fun peerFor(sc: Screen, dir: Float): Screen? = when (sc) {
        // v2.37: rechts wischen öffnet wieder die Einstellungen (Zeilen löschen nicht mehr per Wischen)
        Screen.Main -> if (dir > 0f) Screen.Settings
            // v2.46: links wischen öffnet immer den Standard-Chart BTC → USD (Kais Wunsch)
            else Screen.Chart("BTC", "USD")
        Screen.Settings -> if (dir < 0f) Screen.Main else null
        // Chart: links wischen -> Vergleich, rechts -> Hauptseite
        // Vergleich: rechts -> Chart, v2.72: links -> Hauptseite (Kreis)
        is Screen.Chart -> when {
            sc.compare -> if (dir > 0f) sc.copy(compare = false) else Screen.Main
            dir > 0f -> Screen.Main
            else -> sc.copy(compare = true)
        }
        is Screen.Picker -> null
    }
    val peerForState = androidx.compose.runtime.rememberUpdatedState(::peerFor)
    val screenState = androidx.compose.runtime.rememberUpdatedState(screen)
    fun settle(velocity: Float) {
        val d = drag
        if (d == 0f) return
        val w = widthPx
        val target = peerForState.value(screenState.value, d)
        val commit = target != null && (kotlin.math.abs(d) > w * 0.5f ||
            (kotlin.math.abs(velocity) > 1200f && kotlin.math.sign(velocity) == kotlin.math.sign(d) && kotlin.math.abs(d) > w * 0.08f))
        val end = if (commit) kotlin.math.sign(d) * w else 0f
        settleJob = scope.launch {
            androidx.compose.animation.core.animate(
                initialValue = d, targetValue = end, initialVelocity = velocity,
                animationSpec = androidx.compose.animation.core.spring(
                    dampingRatio = 1f, stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
                )
            ) { value, _ -> drag = value }
            if (commit && target != null) screen = target
            drag = 0f
        }
    }
    val swipeModifier = androidx.compose.ui.Modifier.pointerInput(Unit) {
        val tracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
        detectHorizontalDragGestures(
            onDragStart = {
                tracker.resetTracking()
                settleJob?.cancel()
            },
            onDragEnd = { settle(tracker.calculateVelocity().x) },
            onDragCancel = { settle(0f) },
            onHorizontalDrag = { change, amount ->
                // Gesten, die ein Element schon nutzt (Chart-Tooltip, Chips, Scrollen), zählen nicht
                if (!change.isConsumed) {
                    tracker.addPosition(change.uptimeMillis, change.position)
                    val next = (drag + amount).coerceIn(-widthPx, widthPx)
                    drag = if (next == 0f || peerForState.value(screenState.value, next) != null) next else 0f
                    change.consume()
                }
            }
        )
    }

    val d = drag
    val peer = if (d != 0f) peerFor(screen, d) else null
    androidx.compose.foundation.layout.Box(
        androidx.compose.ui.Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Black)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .then(if (screen is Screen.Picker) androidx.compose.ui.Modifier else swipeModifier)
    ) {
        // Nachbar zuerst, aktueller Bildschirm zuletzt (setzt fixedBg für spätere Teil-Neuzeichnungen)
        val layers = buildList {
            if (peer != null) add(peer to (if (d > 0f) d - widthPx else d + widthPx))
            add(screen to d)
        }
        AppColors.textFactor = state.textScale / de.valutacheck.ui.DEFAULT_TEXT_SCALE
        for ((sc, tx) in layers) {
            androidx.compose.runtime.key(screenKey(sc)) {
                androidx.compose.foundation.layout.Box(
                    androidx.compose.ui.Modifier
                        .fillMaxSize()
                        .graphicsLayer { translationX = tx }
                ) {
                    // Einstellungen behalten immer den Standard-Hintergrund
                    AppColors.fixedBg = sc == Screen.Settings
                    ScreenContent(sc, state, vm) { screen = it }
                }
            }
        }
    }
}

private fun screenKey(sc: Screen): String = when (sc) {
    Screen.Main -> "M"
    Screen.Settings -> "S"
    is Screen.Picker -> "P:" + sc.replaceIndex
    is Screen.Chart -> "C:" + sc.base + ":" + sc.target + ":" + sc.compare
}

/** Ein gemeinsamer Chart-Zustand je Währungspaar, damit Zeitraum und Vergleichswährungen beim
 *  Wischen zwischen Chart und Vergleich erhalten bleiben (nur das zuletzt geöffnete Paar) */
private var lastChartShared: Pair<String, de.valutacheck.ui.ChartShared>? = null
private fun chartShared(base: String, target: String): de.valutacheck.ui.ChartShared {
    val k = "$base:$target"
    lastChartShared?.let { if (it.first == k) return it.second }
    return de.valutacheck.ui.ChartShared().also { lastChartShared = k to it }
}

@Composable
private fun ScreenContent(
    s: Screen,
    state: de.valutacheck.ui.UiState,
    vm: ConverterViewModel,
    go: (Screen) -> Unit,
) {
    when (s) {
        Screen.Main -> MainScreen(
            state = state,
            vm = vm,
            onSettings = { go(Screen.Settings) },
            onAdd = { go(Screen.Picker(null)) },
            // v2.26: Währung/▾ in der Zeile öffnet dieselbe Mehrfachauswahl wie „+“
            onPick = { _ -> go(Screen.Picker(null)) },
            onChart = { target -> go(Screen.Chart(state.activeCode, target)) },
        )

        Screen.Settings -> SettingsScreen(state = state, vm = vm, onBack = { go(Screen.Main) })

        is Screen.Picker -> PickerScreen(
            selected = state.selected,
            available = state.snapshot?.rates?.keys,
            title = if (s.replaceIndex == null) tr(S.ADD_CURRENCY) else tr(S.CHANGE_CURRENCY),
            onBack = { go(Screen.Main) },
            onPick = { code ->
                if (s.replaceIndex == null) vm.addCurrency(code) else vm.replaceCurrency(s.replaceIndex, code)
                go(Screen.Main)
            },
            // über „+“: mehrere Währungen an- und abwählen, „Fertig“ übernimmt
            onDone = if (s.replaceIndex == null) { codes ->
                vm.setSelection(codes)
                go(Screen.Main)
            } else null,
        )

        is Screen.Chart -> ChartScreen(
            base = s.base,
            target = s.target,
            decimals = state.decimals,
            currentRate = { b, t -> state.rate(b, t) },
            load = { b, t, days -> vm.history(b, t, days) },
            loadCached = { b, t, days -> vm.historyCached(b, t, days) },
            loadRange = { b, t, from, to -> vm.historyRange(b, t, from, to) },
            loadRangeCached = { b, t, from, to -> vm.historyRangeCached(b, t, from, to) },
            rateOn = { b, t, d -> vm.rateOn(b, t, d) },
            loadDay = { b, t, d -> vm.dayCurve(b, t, d) },
            myCodes = state.selected,
            onBack = { go(Screen.Main) },
            onPairChange = { nb, nt -> go(Screen.Chart(nb, nt, s.compare)) },
            compare = s.compare,
            onCompareChange = { c -> go(s.copy(compare = c)) },
            shared = chartShared(s.base, s.target),
        )
    }
}
