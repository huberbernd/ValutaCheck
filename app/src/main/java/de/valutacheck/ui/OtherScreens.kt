package de.valutacheck.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.lerp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.TextButton
import kotlin.math.roundToInt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.valutacheck.BuildConfig
import de.valutacheck.R
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.requiredSize
import de.valutacheck.data.Currencies
import de.valutacheck.data.DayCurve
import de.valutacheck.data.Fmt
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ArrowDropUp
import de.valutacheck.data.RateSources
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.SelectableDates
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.layout.heightIn
import java.text.SimpleDateFormat
import androidx.compose.material.icons.filled.StackedLineChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import androidx.compose.runtime.key
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.material.icons.filled.Share
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.log10
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppTopBar(
    title: String,
    onBack: () -> Unit,
    /** Titel antippbar (z. B. Währungspaar im Chart wechseln); null = normaler Titel */
    onTitleClick: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {},
) {
    TopAppBar(
        title = {
            if (onTitleClick == null) Text(title)
            else Row(
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClickLabel = tr(S.CURRENCY_PAIR), onClick = onTitleClick)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title)
                Icon(Icons.Filled.ArrowDropDown, null, tint = AppColors.GreenLight)
            }
        },
        navigationIcon = {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, tr(S.BACK)) }
        },
        actions = { actions() },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = AppColors.Bg,
            titleContentColor = AppColors.OnBg,
            navigationIconContentColor = AppColors.OnBg,
            actionIconContentColor = AppColors.OnBg,
        )
    )
}

// ---------------- Währungsauswahl ----------------

@Composable
fun PickerScreen(
    selected: List<String>,
    available: Set<String>?,
    title: String,
    onBack: () -> Unit,
    onPick: (String) -> Unit,
    /** Diese Codes stehen in jedem Tab ganz oben (z. B. die eigenen Währungen) */
    pinned: List<String> = emptyList(),
    /** Diese Codes werden nicht angeboten */
    exclude: Set<String> = emptySet(),
    /**
     * Mehrfachauswahl: gesetzt = Antippen hakt an/ab, das Fenster bleibt offen,
     * „Fertig · n Währungen“ unten übernimmt die Auswahl (Zurück bricht ab).
     */
    onDone: ((List<String>) -> Unit)? = null,
    /** Mehrfachauswahl: höchstens so viele (v2.45: Vergleich max. 6), übrige werden blass */
    maxCount: Int = Int.MAX_VALUE,
    /** Mehrfachauswahl: „Fertig“ auch ohne Auswahl (Vergleich darf leer sein) */
    allowEmpty: Boolean = false,
    /** v2.64: Aussehen wie die Mehrfachauswahl, aber nur eine Währung (Antippen setzt den Haken um) */
    singlePick: Boolean = false,
) {
    var query by remember { mutableStateOf("") }
    val multi = onDone != null
    // Entwurf der Auswahl: bisherige in alter Reihenfolge, neue werden hinten angehängt
    val draft = remember { androidx.compose.runtime.mutableStateListOf<String>().apply { addAll(selected) } }
    val rowSelected: List<String> = if (multi) draft else selected
    val rowClick: (String) -> Unit = if (multi && singlePick) { code ->
        draft.clear(); draft.add(code)
    } else if (multi) { code ->
        if (code in draft) draft.remove(code) else if (draft.size < maxCount) draft.add(code)
    } else onPick
    val full = multi && draft.size >= maxCount
    var tab by remember { mutableIntStateOf(0) }   // 0 = Währungen, 1 = Krypto
    Scaffold(
        containerColor = AppColors.Bg,
        topBar = { AppTopBar(title, onBack) }
    ) { pad ->
        Column(
            Modifier
                .padding(pad)
                .fillMaxSize()
        ) {
            TabRow(
                selectedTabIndex = tab,
                containerColor = AppColors.Bg,
                contentColor = AppColors.GreenLight,
                indicator = { pos ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(pos[tab]),
                        color = AppColors.GreenLight
                    )
                },
                divider = { HorizontalDivider(color = AppColors.TextGray.copy(alpha = 0.3f)) }
            ) {
                // Mehrfachauswahl: Anzahl der Gewählten je Reiter, z. B. „Währungen (4)“
                val nCrypto = if (multi) draft.count { Currencies.isCrypto(it) } else 0
                val nFiat = if (multi) draft.size - nCrypto else 0
                listOf(
                    tr(S.CURRENCIES) + if (multi) " ($nFiat)" else "",
                    tr(S.CRYPTO) + if (multi) " ($nCrypto)" else "",
                ).forEachIndexed { i, label ->
                    Tab(
                        selected = tab == i,
                        onClick = { tab = i },
                        text = {
                            Text(
                                label, fontSize = 16.sp,
                                fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Normal,
                                color = if (tab == i) AppColors.GreenLight else AppColors.TextGray
                            )
                        }
                    )
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                placeholder = { Text(tr(S.SEARCH)) },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                singleLine = true,
            )
            val q = query.trim()
            val loc = I18n.locale
            fun matches(c: de.valutacheck.data.CurrencyInfo): Boolean =
                q.isEmpty() || c.code.contains(q, ignoreCase = true) ||
                    c.name.contains(q, ignoreCase = true) ||
                    Currencies.displayName(c.code, loc).contains(q, ignoreCase = true)
            // Mehrfachauswahl: Gewählte rücken nach oben (in Reihenfolge der Auswahl), sonst die angehefteten
            val top = if (multi) draft.toList() + pinned.filter { it !in draft } else pinned
            fun sortPinned(l: List<de.valutacheck.data.CurrencyInfo>) =
                if (top.isEmpty()) l
                else l.sortedBy { c -> top.indexOf(c.code).let { i -> if (i < 0) Int.MAX_VALUE else i } }
            val list = sortPinned(Currencies.all.filter {
                (Currencies.isCrypto(it.code) == (tab == 1)) && matches(it)
            }.filter { it.code !in exclude })
            // Suche über beide Tabs: Treffer aus dem anderen Tab darunter anzeigen
            val others = if (q.isEmpty()) emptyList() else sortPinned(Currencies.all.filter {
                (Currencies.isCrypto(it.code) != (tab == 1)) && matches(it)
            }.filter { it.code !in exclude })
            LazyColumn(
                Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(list, key = { it.code }) { c ->
                    Box(Modifier.animateItem()) { Column { PickerRow(c, available, rowSelected, rowClick, multi, dim = full && c.code !in draft) } }
                }
                if (others.isNotEmpty()) {
                    item(key = "other_header") {
                        Text(
                            tr(S.RESULTS_IN).replace("%s", if (tab == 0) tr(S.CRYPTO) else tr(S.CURRENCIES)).uppercase(loc),
                            color = AppColors.GreenLight, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.padding(start = 16.dp, top = if (list.isEmpty()) 8.dp else 18.dp, bottom = 4.dp)
                        )
                    }
                    items(others, key = { "o_" + it.code }) { c ->
                        Box(Modifier.animateItem()) { Column { PickerRow(c, available, rowSelected, rowClick, multi, dim = full && c.code !in draft) } }
                    }
                }
            }
            if (onDone != null) {
                val enough = allowEmpty || draft.isNotEmpty()
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(AppColors.RowActive)
                        .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 12.dp)
                ) {
                    Button(
                        onClick = { onDone(draft.toList()) },
                        enabled = enough,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AppColors.GreenLight,
                            contentColor = AppColors.OnAccent,
                            disabledContainerColor = AppColors.GreenLight.copy(alpha = 0.35f),
                            disabledContentColor = AppColors.OnAccent.copy(alpha = 0.7f),
                        )
                    ) {
                        Text(
                            tr(S.DONE),
                            fontSize = 16.sp, fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerRow(
    c: de.valutacheck.data.CurrencyInfo,
    available: Set<String>?,
    selected: List<String>,
    onPick: (String) -> Unit,
    multi: Boolean = false,
    /** v2.45: Höchstzahl erreicht – Zeile blass und nicht antippbar */
    dim: Boolean = false,
) {
    val loc = I18n.locale
    val missing = available != null && c.code !in available
    val isSel = c.code in selected
    // v2.47: Schriftgröße-Einstellung gilt auch hier; Abstand wächst/schrumpft mit, Zeile mind. 48 dp
    val f = AppColors.textFactor
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .then(if (multi && isSel) Modifier.background(AppColors.GreenLight.copy(alpha = 0.10f)) else Modifier)
            .clickable(enabled = !dim) { onPick(c.code) }
            .alpha(if (dim) 0.35f else 1f)
            .padding(horizontal = 16.dp, vertical = (10.3f * f).dp),   // 5 % geringerer Zeilenabstand
        verticalAlignment = Alignment.CenterVertically
    ) {
        CurrencyIcon(c.code, (28 * f).sp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(c.code, color = AppColors.OnBg, fontSize = (18 * f).sp, fontWeight = FontWeight.Bold)
            Text(
                Currencies.displayName(c.code, loc).let { n -> if (missing) n + " · " + tr(S.NO_RATE) else n },
                color = AppColors.TextGray, fontSize = (14 * f).sp
            )
        }
        if (multi) {
            // Kreis zum Abhaken: leer = nicht gewählt, gefüllt mit Haken = gewählt
            if (isSel) {
                Icon(Icons.Filled.CheckCircle, null, tint = AppColors.GreenLight, modifier = Modifier.size((26 * f).dp))
            } else {
                Box(
                    Modifier
                        .size((26 * f).dp)
                        .padding(2.dp)
                        .border(2.dp, AppColors.TextGray.copy(alpha = 0.7f), CircleShape)
                )
            }
        } else if (isSel) {
            Icon(Icons.Filled.Check, null, tint = AppColors.GreenLight, modifier = Modifier.size((24 * f).dp))
        }
    }
    HorizontalDivider(color = Color(0xFF2C2C2E))
}

@Composable
fun SettingsScreen(state: UiState, vm: ConverterViewModel, onBack: () -> Unit) {
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.setHeaderPhoto(uri)
    }
    var editQuick by remember { mutableStateOf<Int?>(null) }
    var showLang by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = AppColors.Bg,
        topBar = { AppTopBar(tr(S.SETTINGS), onBack) }
    ) { pad ->
        Column(
            Modifier
                .padding(pad)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .navigationBarsPadding()
        ) {
            // ---------- Logo + Version oben mittig ----------
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    // Vordergrund des App-Symbols, wie im Launcher auf den sichtbaren Bereich vergrößert
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_foreground),
                        contentDescription = "ValutaCheck",
                        modifier = Modifier.requiredSize(132.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "ValutaCheck - " + tr(S.VERSION) + " " + BuildConfig.VERSION_NAME,
                    color = AppColors.TextGray,
                    fontSize = 11.sp
                )
            }
            Spacer(Modifier.height(16.dp))   // v2.74: Karten nochmals 6 dp höher (v2.68: 22 dp, davor 36 dp)

            // ---------- Systemeinstellungen (aufklappbar): Sprache, Kursquelle, Nachkommastellen, Gebühr,
            // Aktualisieren, Vorladen, Datenstand ----------
            var systemOpen by rememberSaveable { mutableStateOf(false) }
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(AppColors.CardBg)
            ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = tr(S.SYSTEM_SETTINGS)) { systemOpen = !systemOpen }
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Tune, null, tint = AppColors.CardTitle)
                Spacer(Modifier.width(12.dp))
                Text(tr(S.SYSTEM_SETTINGS), color = AppColors.CardTitle, fontSize = 17.sp, modifier = Modifier.weight(1f))
                Icon(
                    if (systemOpen) Icons.Filled.ArrowDropUp else Icons.Filled.ArrowDropDown,
                    null, tint = AppColors.TextGray
                )
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = systemOpen,
                // nur von oben nach unten aufklappen (nicht diagonal aus der Ecke)
                enter = androidx.compose.animation.expandVertically(expandFrom = Alignment.Top) + androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.shrinkVertically(shrinkTowards = Alignment.Top) + androidx.compose.animation.fadeOut()
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                ) {
                        SectionTitle(tr(S.LANGUAGE))
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(AppColors.RowActive)
                                .clickable { showLang = true }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Translate, null, tint = AppColors.GreenLight)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                if (state.language == "system") tr(S.SYSTEM_LANG)
                                else I18n.languages.firstOrNull { it.first == state.language }?.second ?: state.language,
                                color = AppColors.OnRow, fontSize = 17.sp, modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Filled.ArrowDropDown, null, tint = AppColors.TextGray)
                        }
                        if (showLang) {
                            LanguageDialog(
                                current = state.language,
                                onPick = { code -> vm.setLanguage(code); showLang = false },
                                onDismiss = { showLang = false }
                            )
                        }

                        Spacer(Modifier.height(28.dp))
                        SectionTitle(tr(S.RATE_SOURCE))
                        SourceDropdown(state.source) { vm.setSource(it) }

                        Spacer(Modifier.height(28.dp))
                        SectionTitle(tr(S.DECIMALS))
                        // 6 Optionen in einer Zeile: etwas engere Abstände als vorher bei 4 Buttons
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0, 2, 3, 4, 5, 6).forEach { d ->
                                val sel = state.decimals == d
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (sel) AppColors.GreenDark else AppColors.RowActive)
                                        .border(1.dp, if (sel) AppColors.GreenLight else Color.Transparent, RoundedCornerShape(10.dp))
                                        .selectable(selected = sel, role = Role.RadioButton) { vm.setDecimals(d) }
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("$d", color = AppColors.OnRow, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { vm.setWholeNoComma(!state.wholeNoComma) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(tr(S.WHOLE_NO_COMMA), color = AppColors.GreenLight, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Text(wholeNoCommaHint(state.decimals), color = AppColors.TextGray, fontSize = 13.sp)
                            }
                            Switch(checked = state.wholeNoComma, onCheckedChange = { vm.setWholeNoComma(it) })
                        }

                        // ---------- Bank-/Wechselgebühr ----------
                        Spacer(Modifier.height(28.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(tr(S.FEE), color = AppColors.GreenLight, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text(
                                if (state.feePercent <= 0f) "0 %" else "−" + Fmt.number(state.feePercent.toDouble(), 1) + " %",
                                color = if (state.feePercent > 0f) AppColors.GreenLight else AppColors.TextGray, fontSize = 15.sp,
                                fontWeight = if (state.feePercent > 0f) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                        // − / + für genaue 0,1-%-Schritte, dazwischen der Regler
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StepButton(Icons.Filled.Remove, "−0,1 %") { vm.setFee(state.feePercent - 0.1f) }
                            AppSlider(
                                value = state.feePercent,
                                onValueChange = { vm.setFee(it) },
                                valueRange = 0f..10f,
                                modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                            )
                            StepButton(Icons.Filled.Add, "+0,1 %") { vm.setFee(state.feePercent + 0.1f) }
                        }
                        Text(tr(S.FEE_SUB), color = AppColors.TextGray, fontSize = 13.sp)

                // ---------- Aktualisieren, Vorladen, Datenstand ----------
                Spacer(Modifier.height(20.dp))
                HorizontalDivider(color = AppColors.TextGray.copy(alpha = 0.25f))
                Spacer(Modifier.height(12.dp))
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { vm.setAutoRefresh(!state.autoRefresh) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(tr(S.AUTO_REFRESH), color = AppColors.GreenLight, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Text(tr(S.AUTO_REFRESH_SUB), color = AppColors.TextGray, fontSize = 13.sp)
                            }
                            Switch(checked = state.autoRefresh, onCheckedChange = { vm.setAutoRefresh(it) })
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { vm.setPrefetchWifi(!state.prefetchWifi) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(tr(S.PREFETCH), color = AppColors.GreenLight, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Text(tr(S.PREFETCH_SUB), color = AppColors.TextGray, fontSize = 13.sp)
                            }
                            Switch(checked = state.prefetchWifi, onCheckedChange = { vm.setPrefetchWifi(it) })
                        }

                        // ---------- Manuell: alle Kursverläufe jetzt laden (WLAN oder mobile Daten) ----------
                        var confirmMobile by remember { mutableStateOf(false) }
                        Spacer(Modifier.height(10.dp))
                        val prog = state.prefetchProgress
                        if (prog == null) {
                            OutlinedButton(
                                onClick = { if (vm.isUnmetered()) vm.prefetchAllNow() else confirmMobile = true },
                                border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.GreenLight),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.Download, null, tint = AppColors.GreenLight, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(tr(S.PREFETCH_ALL), color = AppColors.GreenLight, maxLines = 1)
                            }
                            // „Alle geladen“ + Datum/Uhrzeit des letzten vollständigen Ladens
                            if (state.prefetchAllAt > 0L) {
                                val at = java.text.SimpleDateFormat("dd.MM.yyyy - HH:mm", java.util.Locale.ROOT)
                                    .format(java.util.Date(state.prefetchAllAt))
                                Row(Modifier.padding(top = 6.dp, start = 4.dp), verticalAlignment = Alignment.Top) {
                                    Icon(Icons.Filled.Check, null, tint = AppColors.GreenLight, modifier = Modifier.padding(top = 1.dp).size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    // Text und darunter Datum/Uhrzeit
                                    Column {
                                        Text(tr(S.PREFETCH_DONE), color = AppColors.TextGray, fontSize = 13.sp)
                                        Text(at, color = AppColors.TextGray, fontSize = 13.sp)
                                    }
                                }
                            }
                        } else {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(24.dp))
                                    .border(1.dp, AppColors.GreenLight, RoundedCornerShape(24.dp))
                                    .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                                    .semantics { contentDescription = tr(S.PREFETCH_ALL) + " ${(prog * 100).roundToInt()} %" },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    progress = { prog },
                                    modifier = Modifier.size(22.dp),
                                    color = AppColors.GreenLight,
                                    trackColor = AppColors.RowActive,
                                    strokeWidth = 3.dp
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    "${(prog * 100).roundToInt()} %", color = AppColors.OnBg, fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { vm.cancelPrefetch() }) {
                                    Text(tr(S.CANCEL), color = AppColors.GreenLight)
                                }
                            }
                        }
                        if (confirmMobile) {
                            AlertDialog(
                                onDismissRequest = { confirmMobile = false },
                                title = { Text(tr(S.PREFETCH_ALL)) },
                                text = { Text(tr(S.PREFETCH_MOBILE)) },
                                confirmButton = {
                                    TextButton(onClick = { confirmMobile = false; vm.prefetchAllNow() }) {
                                        Text(tr(S.PREFETCH_CONTINUE), color = AppColors.GreenLight)
                                    }
                                },
                                dismissButton = { TextButton(onClick = { confirmMobile = false }) { Text(tr(S.CANCEL)) } }
                            )
                        }

                        Spacer(Modifier.height(28.dp))
                        SectionTitle(tr(S.DATA))
                        val snap = state.snapshot
                        if (snap == null) {
                            Text(tr(S.NO_RATES), color = AppColors.TextGray)
                        } else {
                            // v2.29: Quelle nur Notenbank/Markt, Krypto als eigene Zeile (mit Pflicht-Namensnennung)
                            val (fiatSource, cryptoSource) = splitSource(snap.sourceLabel)
                            InfoLine(tr(S.SOURCE), friendlySource(fiatSource))
                            InfoLine(tr(S.RATE_DATE), displayDate(snap.dataDate))
                            if (cryptoSource != null) {
                                InfoLine(tr(S.CRYPTO), tr(S.LIVE_RATES) + " · " + cryptoSource)
                            }
                            InfoLine(
                                tr(S.FETCHED),
                                SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.ROOT).format(Date(snap.fetchedAt))
                            )
                            InfoLine(tr(S.CURRENCIES), snap.rates.size.toString())
                        }
                        Spacer(Modifier.height(12.dp))
                        // gleicher Stil wie „Jetzt alle Kursverläufe laden“; beim Laden Ladekreis statt Text
                        OutlinedButton(
                            onClick = { vm.refresh() },
                            enabled = !state.loading,
                            border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.GreenLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (state.loading) {
                                CircularProgressIndicator(Modifier.size(18.dp), color = AppColors.GreenLight, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Refresh, null, tint = AppColors.GreenLight, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(tr(S.REFRESH_NOW), color = AppColors.GreenLight, maxLines = 1)
                        }
                }
            }
            }

            // ---------- v2.38: Kursalarme (aufklappbar) ----------
            Spacer(Modifier.height(16.dp))
            AlertsCard(myCodes = state.selected, rate = { b, t -> state.rate(b, t) })

            // ---------- Theme bearbeiten (aufklappbar): Farben, Schriftgröße, Bild, Deckkraft, Reset ----------
            var themeOpen by rememberSaveable { mutableStateOf(false) }
            Spacer(Modifier.height(16.dp))
            // Eine Karte: Kopfzeile zum Auf-/Zuklappen, beim Aufklappen wird dieselbe Karte nach unten erweitert
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(AppColors.CardBg)
            ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = tr(S.THEME_EDIT)) { themeOpen = !themeOpen }
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Kopfzeile „Theme bearbeiten“ bleibt immer lesbar, auch bei verstellten Farben
                Icon(Icons.Outlined.Palette, null, tint = AppColors.CardTitle)  // v2.60: Umriss wie die Glocke
                Spacer(Modifier.width(12.dp))
                Text(
                    tr(S.THEME_EDIT), color = AppColors.CardTitle,
                    fontSize = 17.sp, modifier = Modifier.weight(1f)
                )
                Icon(
                    if (themeOpen) Icons.Filled.ArrowDropUp else Icons.Filled.ArrowDropDown,
                    null, tint = AppColors.readableOn(AppColors.TextGray, AppColors.CardBg, AppColors.CardHint)
                )
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = themeOpen,
                // nur von oben nach unten aufklappen (nicht diagonal aus der Ecke)
                enter = androidx.compose.animation.expandVertically(expandFrom = Alignment.Top) + androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.shrinkVertically(shrinkTowards = Alignment.Top) + androidx.compose.animation.fadeOut()
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                ) {
                // ---------- v2.32: Vorlagen (Farben + Kopfbild auf einmal) ----------
                SectionTitle(tr(S.TEMPLATES))
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ThemeTemplates.all.forEach { t ->
                        val sel = state.accent == t.accent && state.bgStyle == t.bg && state.header == t.header &&
                            state.hexAccent.isEmpty() && state.hexText.isEmpty() &&
                            state.hexBg == t.hexBg && state.hexRow == t.hexRow && state.hexKey == t.hexKey
                        TemplateTile(t, sel) { vm.applyTemplate(t) }
                    }
                }
                Spacer(Modifier.height(28.dp))

                // Eigene Hex-Farbe aktiv -> Markierung der Vorgaben aufheben
                val customAccent = AppColors.parseHex(state.hexAccent) != null
                SectionTitle(tr(S.ACCENT))
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ThemeOptions.accents.forEachIndexed { i, (_, color) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        3.dp,
                                        if (state.accent == i && !customAccent) Color.White else Color.Transparent,
                                        CircleShape
                                    )
                                    .selectable(selected = state.accent == i && !customAccent, role = Role.RadioButton) { vm.setAccent(i) }
                                    .semantics { contentDescription = tr(S.ACCENT) + " " + (i + 1) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (state.accent == i && !customAccent) Icon(Icons.Filled.Check, null, tint = Color.White)
                            }
                        }
                    }
                }

                // ---------- Schriftgröße der Währungen ----------
                Spacer(Modifier.height(28.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr(S.TEXT_SIZE), color = AppColors.GreenLight, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("${(state.textScale * 100).roundToInt()} %", color = AppColors.TextGray, fontSize = 15.sp)
                }
                // − / + für 5-%-Schritte, dazwischen der Regler (wie bei der Gebühr)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StepButton(Icons.Filled.Remove, "−5 %") { vm.setTextScale(step5(state.textScale, -1)) }
                    AppSlider(
                        value = state.textScale,
                        onValueChange = { vm.setTextScale(it) },
                        valueRange = 0.7f..1.15f,
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                    )
                    StepButton(Icons.Filled.Add, "+5 %") { vm.setTextScale(step5(state.textScale, 1)) }
                }

                Spacer(Modifier.height(28.dp))
                // ---------- Eigene Hex-Farben (die Vorauswahl für den Hintergrund ist entfallen) ----------
                SectionTitle(tr(S.CUSTOM_COLORS))
                Text(tr(S.CUSTOM_HINT), color = AppColors.TextGray, fontSize = 13.sp)
                Spacer(Modifier.height(6.dp))
                HexColorRow(tr(S.ACCENT), state.hexAccent, AppColors.GreenLight) {
                    vm.setHex(ConverterViewModel.HexTarget.ACCENT, it)
                }
                HexColorRow(tr(S.BG_COLOR), state.hexBg, AppColors.MainBg) {
                    vm.setHex(ConverterViewModel.HexTarget.BG, it)
                }
                HexColorRow(tr(S.ROWS), state.hexRow, AppColors.MainRowDark) {
                    vm.setHex(ConverterViewModel.HexTarget.ROW, it)
                }
                HexColorRow(tr(S.KEYPAD), state.hexKey, AppColors.KeyBg) {
                    vm.setHex(ConverterViewModel.HexTarget.KEY, it)
                }
                // Textfarbe: Währungen/Beträge, Tastenzahlen, Schnellwahlzahlen
                HexColorRow(tr(S.TEXT_COLOR), state.hexText, AppColors.MainRowText) {
                    vm.setHex(ConverterViewModel.HexTarget.TEXT, it)
                }
                // Hintergrund nur der Einstellungsseite (leer = Standard Schwarz)
                HexColorRow(tr(S.BG_SETTINGS), state.hexSettingsBg, AppColors.SettingsBg) {
                    vm.setHex(ConverterViewModel.HexTarget.SETTINGS_BG, it)
                }
                // Farbe der aufklappbaren Karten der Einstellungsseite (leer = Standard)
                HexColorRow(tr(S.CARD_SETTINGS), state.hexCard, AppColors.CardBg) {
                    vm.setHex(ConverterViewModel.HexTarget.CARD, it)
                }
                Spacer(Modifier.height(28.dp))
                SectionTitle(tr(S.HEADER_IMAGE))
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // v2.40: gleiche Reihenfolge wie die Vorlagen (Standard, Nacht, Abendrot, Wald, Wüste, Hell),
                    // danach die übrigen Bilder. Gespeichert bleibt "preset:N" mit dem alten Index.
                    val tplOrder = ThemeTemplates.all.mapNotNull { it.header.removePrefix("preset:").toIntOrNull() }.distinct()
                    val order = tplOrder + HeaderPresets.presets.indices.filter { it !in tplOrder }
                    order.forEach { i ->
                        val preset = HeaderPresets.presets.getOrNull(i) ?: return@forEach
                        HeaderTile(
                            title = "",
                            selected = state.header == "preset:$i",
                            onClick = { vm.setHeader("preset:$i") }
                        ) {
                            LandscapeBackground(preset, Modifier.fillMaxSize())
                        }
                    }
                    HeaderTile(
                        title = tr(S.PLAIN),
                        selected = state.header == HeaderPresets.PLAIN,
                        onClick = { vm.setHeader(HeaderPresets.PLAIN) }
                    ) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(AppColors.GreenDark)
                        )
                    }
                    HeaderTile(
                        title = tr(S.OWN_PHOTO),
                        selected = state.header == HeaderPresets.PHOTO,
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        val bmp = if (state.header == HeaderPresets.PHOTO) rememberHeaderBitmap(state.headerVersion) else null
                        if (bmp != null) {
                            Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        } else {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(AppColors.RowActive),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.AddPhotoAlternate, null, tint = AppColors.OnRow)
                            }
                        }
                    }
                }
                if (state.header == HeaderPresets.PHOTO) {
                    Text(
                        tr(S.PHOTO_HINT),
                        color = AppColors.TextGray, fontSize = 12.sp,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                Spacer(Modifier.height(28.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr(S.OPACITY), color = AppColors.GreenLight, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("${(state.headerAlpha * 100).roundToInt()} %", color = AppColors.TextGray, fontSize = 15.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StepButton(Icons.Filled.Remove, "−5 %") { vm.setHeaderAlpha(step5(state.headerAlpha, -1)) }
                    AppSlider(
                        value = state.headerAlpha,
                        onValueChange = { vm.setHeaderAlpha(it) },
                        valueRange = 0f..1f,
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                    )
                    StepButton(Icons.Filled.Add, "+5 %") { vm.setHeaderAlpha(step5(state.headerAlpha, 1)) }
                }

                Spacer(Modifier.height(28.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr(S.QUICK_OPACITY), color = AppColors.GreenLight, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("${(state.quickAlpha * 100).roundToInt()} %", color = AppColors.TextGray, fontSize = 15.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StepButton(Icons.Filled.Remove, "−5 %") { vm.setQuickAlpha(step5(state.quickAlpha, -1)) }
                    AppSlider(
                        value = state.quickAlpha,
                        onValueChange = { vm.setQuickAlpha(it) },
                        valueRange = 0f..1f,
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                    )
                    StepButton(Icons.Filled.Add, "+5 %") { vm.setQuickAlpha(step5(state.quickAlpha, 1)) }
                }
                // ---------- Schnellwahl ----------
                Spacer(Modifier.height(28.dp))
                SectionTitle(tr(S.QUICK_BUTTONS))
                Text(
                    tr(S.QUICK_BUTTONS_SUB),
                    color = AppColors.TextGray, fontSize = 13.sp
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    state.quickValues.forEachIndexed { i, v ->
                        Box(
                            Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(AppColors.RowActive)
                                .border(2.dp, AppColors.GreenLight, CircleShape)
                                .clickable { editQuick = i },
                            contentAlignment = Alignment.Center
                        ) {
                            val label = if (v.isBlank()) "+" else Fmt.number(v.toDoubleOrNull() ?: 0.0, 2)
                            Text(
                                label, color = AppColors.OnRow, fontWeight = FontWeight.Bold,
                                fontSize = if (label.length > 5) 13.sp else 17.sp, maxLines = 1
                            )
                        }
                    }
                }
                editQuick?.let { i ->
                    QuickEditDialog(
                        initial = state.quickValues.getOrElse(i) { "" },
                        onDismiss = { editQuick = null },
                        onSave = { v -> vm.setQuick(i, v); editQuick = null }
                    )
                }

                // ---------- v2.53: Widget-Textfarbe (eigene Farbe für die Startbildschirm-Widgets) ----------
                Spacer(Modifier.height(28.dp))
                WidgetTextColorSection()

                // Layout auf Ursprung zurücksetzen (ohne Währungen und Werte)
                var confirmLayout by remember { mutableStateOf(false) }
                // Notfall-Knopf: immer lesbar, auch wenn Akzent- und Kartenfarbe kaum zu unterscheiden sind
                val resetColor = AppColors.readableOn(AppColors.GreenLight, AppColors.CardBg)
                Spacer(Modifier.height(28.dp))
                OutlinedButton(
                    onClick = { confirmLayout = true },
                    border = androidx.compose.foundation.BorderStroke(1.dp, resetColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Refresh, null, tint = resetColor, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(tr(S.RESET_LAYOUT), color = resetColor)
                }
                Text(
                    tr(S.RESET_LAYOUT_HINT),
                    color = AppColors.readableOn(AppColors.TextGray, AppColors.CardBg, AppColors.CardHint),
                    fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                )
                if (confirmLayout) {
                    AlertDialog(
                        onDismissRequest = { confirmLayout = false },
                        title = { Text(tr(S.RESET_LAYOUT)) },
                        text = { Text(tr(S.RESET_LAYOUT_HINT)) },
                        confirmButton = {
                            TextButton(onClick = { vm.resetLayout(); confirmLayout = false }) {
                                Text(tr(S.RESET), color = AppColors.readableOn(AppColors.GreenLight, AlertDialogDefaults.containerColor))
                            }
                        },
                        dismissButton = { TextButton(onClick = { confirmLayout = false }) { Text(tr(S.CANCEL)) } }
                    )
                }
                }
            }
            }

            // ---------- Unterstützen (nur GitHub-Version, aufklappbar) ----------
            if (BuildConfig.DONATIONS) {
                var supportOpen by rememberSaveable { mutableStateOf(false) }
                Spacer(Modifier.height(16.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(AppColors.CardBg)
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable(onClickLabel = tr(S.SUPPORT)) { supportOpen = !supportOpen }
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.FavoriteBorder, null, tint = AppColors.CardTitle)
                        Spacer(Modifier.width(12.dp))
                        Text(tr(S.SUPPORT), color = AppColors.CardTitle, fontSize = 17.sp, modifier = Modifier.weight(1f))
                        Icon(
                            if (supportOpen) Icons.Filled.ArrowDropUp else Icons.Filled.ArrowDropDown,
                            null, tint = AppColors.TextGray
                        )
                    }
                    androidx.compose.animation.AnimatedVisibility(
                        visible = supportOpen,
                        enter = androidx.compose.animation.expandVertically(expandFrom = Alignment.Top) + androidx.compose.animation.fadeIn(),
                        exit = androidx.compose.animation.shrinkVertically(shrinkTowards = Alignment.Top) + androidx.compose.animation.fadeOut()
                    ) {
                        DonationSection(embedded = true)
                    }
                }
            }

            // ---------- Über die App: Datenquellen, Rechtliches, Datenschutz, Lizenzen (aufklappbar) ----------
            var aboutOpen by rememberSaveable { mutableStateOf(false) }
            Spacer(Modifier.height(16.dp))
            // Eine Karte: Kopfzeile zum Auf-/Zuklappen, beim Aufklappen wird dieselbe Karte nach unten erweitert
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(AppColors.CardBg)
            ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = tr(S.ABOUT)) { aboutOpen = !aboutOpen }
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Info, null, tint = AppColors.CardTitle)
                Spacer(Modifier.width(12.dp))
                Text(tr(S.ABOUT), color = AppColors.CardTitle, fontSize = 17.sp, modifier = Modifier.weight(1f))
                Icon(
                    if (aboutOpen) Icons.Filled.ArrowDropUp else Icons.Filled.ArrowDropDown,
                    null, tint = AppColors.TextGray
                )
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = aboutOpen,
                // nur von oben nach unten aufklappen (nicht diagonal aus der Ecke)
                enter = androidx.compose.animation.expandVertically(expandFrom = Alignment.Top) + androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.shrinkVertically(shrinkTowards = Alignment.Top) + androidx.compose.animation.fadeOut()
            ) {
                Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                    // Bedienung (Hilfetext) – liest man einmal, darum hier eingeklappt
                    Spacer(Modifier.height(4.dp))
                    SectionTitle(tr(S.USAGE))
                    Text(
                        tr(S.USAGE_TEXT),
                        color = AppColors.TextGray, fontSize = 14.sp, lineHeight = 22.sp
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        tr(S.PRIVACY),
                        color = AppColors.TextGray, fontSize = 13.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    LegalSection()
                }
            }
            }
            UpdateCard(vm)
        }
    }
}

/** v2.32: kleine Vorschau einer Theme-Vorlage (Kopfbild, drei Zeilen, Tastenfeld mit Akzent) */
/**
 * v2.53: Eigene Widget-Farben, unabhängig vom App-Theme.
 * Schalter aus = Widgets wie bisher (Akzent = App-Akzentfarbe, Text weiß).
 * An = Vorauswahl-Knöpfe (setzen die Widget-Akzentfarbe), darunter Widget-Textfarbe und Widget-Akzentfarbe mit Hex.
 * Prefs „widgetAccentOn“, „widgetText“, „widgetAccent“ (Farben bleiben beim Ausschalten erhalten).
 */
@Composable
private fun WidgetTextColorSection() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("settings", android.content.Context.MODE_PRIVATE) }
    // v2.55: nach „Theme zurücksetzen“ (widgetResetVersion) die Werte neu aus den Prefs lesen
    val rv = AppColors.widgetResetVersion
    var accentHex by remember(rv) { mutableStateOf(prefs.getString("widgetAccent", "") ?: "") }
    var textHex by remember(rv) { mutableStateOf(prefs.getString("widgetText", "") ?: "") }
    var on by remember(rv) { mutableStateOf(de.valutacheck.widget.Widgets.ownAccentOn(prefs)) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    fun refresh() {
        scope.launch(kotlinx.coroutines.Dispatchers.Default) { de.valutacheck.widget.Widgets.render(context.applicationContext) }
    }
    fun clean(raw: String) = raw.uppercase().filter { it == '#' || it in '0'..'9' || it in 'A'..'F' }.take(7)
    fun storeAccent(v: String) {
        accentHex = v
        if (v.isEmpty() || AppColors.parseHex(v) != null) { prefs.edit().putString("widgetAccent", v).apply(); refresh() }
    }
    fun storeText(v: String) {
        textHex = v
        if (v.isEmpty() || AppColors.parseHex(v) != null) { prefs.edit().putString("widgetText", v).apply(); refresh() }
    }
    val ownAccent = AppColors.parseHex(accentHex)
    val ownText = AppColors.parseHex(textHex)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(tr(S.WIDGET_COLORS), color = AppColors.GreenLight, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Switch(
            checked = on,
            onCheckedChange = { v ->
                on = v
                val e = prefs.edit().putBoolean("widgetAccentOn", v)
                // erstes Einschalten: Standard Blau als Akzent und weißer Text (v2.55)
                if (v && ownAccent == null) { accentHex = de.valutacheck.widget.Widgets.DEFAULT_WIDGET_ACCENT; e.putString("widgetAccent", accentHex) }
                if (v && ownText == null) { textHex = "#FFFFFF"; e.putString("widgetText", textHex) }
                e.apply()
                refresh()
            },
            modifier = Modifier.semantics { contentDescription = tr(S.WIDGET_COLORS) }
        )
    }
    // v2.61: kein Hinweis mehr, wenn eigene Widget-Farben an sind
    if (!on) Text(
        tr(S.WIDGET_COLOR_OFF),
        color = AppColors.readableOn(AppColors.TextGray, AppColors.CardBg, AppColors.CardHint), fontSize = 13.sp
    )
    if (on) {
        Spacer(Modifier.height(10.dp))
        val choices: List<Color> = ThemeOptions.accents.map { it.second } + Color(0xFFF2F2F5)
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            choices.forEach { c ->
                val sel = ownAccent == c
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(c)
                        .border(3.dp, if (sel) Color.White else Color.Transparent, CircleShape)
                        .selectable(selected = sel, role = Role.RadioButton) { storeAccent(c.toHex()) }
                        .semantics { contentDescription = tr(S.WIDGET_ACCENT_COLOR) + " " + c.toHex() },
                    contentAlignment = Alignment.Center
                ) {
                    if (sel) Icon(Icons.Filled.Check, null, tint = if (c.luminance() > 0.6f) Color.Black else Color.White)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        HexColorRow(tr(S.WIDGET_TEXT_COLOR), textHex, ownText ?: Color.White) { storeText(clean(it)) }
        HexColorRow(tr(S.WIDGET_ACCENT_COLOR), accentHex, ownAccent ?: AppColors.GreenLight) { storeAccent(clean(it)) }
    }
    // v2.55: Flaggen/Krypto-Symbole in den Widgets an/aus (gilt immer, Standard an)
    var icons by remember(rv) { mutableStateOf(prefs.getBoolean("widgetIcons", true)) }
    Spacer(Modifier.height(22.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(tr(S.WIDGET_ICONS), color = AppColors.GreenLight, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Switch(
            checked = icons,
            onCheckedChange = { v -> icons = v; prefs.edit().putBoolean("widgetIcons", v).apply(); refresh() },
            modifier = Modifier.semantics { contentDescription = tr(S.WIDGET_ICONS) }
        )
    }
    Text(
        tr(S.WIDGET_ICONS_HINT),
        color = AppColors.readableOn(AppColors.TextGray, AppColors.CardBg, AppColors.CardHint), fontSize = 13.sp
    )
}

@Composable
private fun TemplateTile(t: ThemeTemplate, selected: Boolean, onClick: () -> Unit) {
    val style = ThemeOptions.backgrounds.getOrElse(t.bg) { ThemeOptions.backgrounds[0] }
    val accent = ThemeOptions.accents.getOrElse(t.accent) { ThemeOptions.accents[0] }.second
    val bg = AppColors.parseHex(t.hexBg) ?: style.bg
    val row = AppColors.parseHex(t.hexRow) ?: style.rowDark
    val key = AppColors.parseHex(t.hexKey) ?: style.key
    val preset = HeaderPresets.presets.getOrNull(t.header.removePrefix("preset:").toIntOrNull() ?: -1)
    val name = tr(t.name)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .width(64.dp)
                .height(112.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(bg)
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
                .semantics { contentDescription = tr(S.TEMPLATES) + ": " + name }
        ) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().height(40.dp)) {
                    if (preset != null) LandscapeBackground(preset, Modifier.fillMaxSize())
                }
                Spacer(Modifier.height(4.dp))
                repeat(3) { i ->
                    Box(
                        Modifier
                            .padding(horizontal = 4.dp)
                            .fillMaxWidth()
                            .height(10.dp)
                            .background(if (i == 0) lerp(row, if (row.luminance() > 0.5f) Color.Black else Color.White, 0.08f) else row)
                    ) {
                        if (i == 0) Box(Modifier.align(Alignment.CenterEnd).width(2.dp).fillMaxHeight().background(accent))
                    }
                    Spacer(Modifier.height(1.dp))
                }
                Spacer(Modifier.height(4.dp))
                repeat(3) { r ->
                    Row(Modifier.padding(horizontal = 4.dp).fillMaxWidth().height(9.dp)) {
                        repeat(4) { c ->
                            Box(
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .padding(0.5.dp)
                                    .background(if (r == 2 && c == 3) accent else key)
                            )
                        }
                    }
                }
            }
            Box(
                Modifier
                    .matchParentSize()
                    .border(
                        if (selected) 3.dp else 1.dp,
                        if (selected) AppColors.readableOn(Color.White, AppColors.CardBg) else Color(0x33FFFFFF),
                        RoundedCornerShape(10.dp)
                    )
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            name, fontSize = 12.sp, maxLines = 1,
            color = if (selected) AppColors.CardTitle else AppColors.CardHint,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun HeaderTile(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    preview: @Composable () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .width(96.dp)
                .height(60.dp)
                .clip(RoundedCornerShape(10.dp))
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
                .semantics { contentDescription = title.ifEmpty { tr(S.HEADER_IMAGE) } }
        ) {
            preview()
            // Rahmen über der Vorschau zeichnen
            Box(
                Modifier
                    .matchParentSize()
                    .border(
                        3.dp,
                        if (selected) AppColors.GreenLight else Color.Transparent,
                        RoundedCornerShape(10.dp)
                    )
            )
        }
        if (title.isNotEmpty()) Text(title, color = AppColors.TextGray, fontSize = 11.sp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HexColorRow(label: String, value: String, current: Color, onChange: (String) -> Unit) {
    val valid = value.isEmpty() || AppColors.parseHex(value) != null
    // Farbfeld nur füllen, wenn eine eigene Farbe eingetragen ist – sonst neutral
    val own = AppColors.parseHex(value)
    var showPicker by remember { mutableStateOf(false) }
    if (showPicker) {
        ColorPickerDialog(
            initial = current,
            onDismiss = { showPicker = false },
            onPick = { c -> onChange(c.toHex()); showPicker = false }
        )
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(40.dp)   // v2.12: nochmals 5 % größer (38 -> 40 dp)
                .clip(RoundedCornerShape(8.dp))
                .background(own ?: Color.Transparent)
                .border(1.dp, AppColors.TextGray, RoundedCornerShape(8.dp))
                .clickable { showPicker = true },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.Palette, tr(S.PICK_COLOR),
                tint = when {
                    own == null -> AppColors.TextGray
                    own.luminance() > 0.5f -> Color.Black
                    else -> Color.White
                },
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        // Label bricht bei langen Übersetzungen um, statt ans Feld zu stoßen
        // v2.68: Beschriftung im leichten Grau wie die übrigen Hinweistexte
        Text(label, color = AppColors.readableOn(AppColors.TextGray, AppColors.CardBg, AppColors.CardHint), fontSize = 15.sp, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        // Nur noch #RRGGBB (6 Stellen): schmaleres Feld, kleinerer Innenabstand
        val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
        androidx.compose.foundation.text.BasicTextField(
            value = value,
            onValueChange = { v ->
                val hex = v.uppercase().filter { it in "0123456789ABCDEF" }.take(6)
                onChange(if (hex.isEmpty() && v.trim().let { it.isEmpty() }) "" else "#$hex")
            },
            modifier = Modifier.width(92.dp).height(44.dp),
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(
                color = AppColors.OnBg, fontSize = 15.sp, fontFamily = FontFamily.Monospace
            ),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(AppColors.GreenLight),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            interactionSource = interaction,
        ) { inner ->
            androidx.compose.material3.OutlinedTextFieldDefaults.DecorationBox(
                value = value,
                innerTextField = inner,
                enabled = true,
                singleLine = true,
                visualTransformation = androidx.compose.ui.text.input.VisualTransformation.None,
                interactionSource = interaction,
                isError = !valid,
                placeholder = { Text("#RRGGBB", fontSize = 13.sp, fontFamily = FontFamily.Monospace) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                container = {
                    androidx.compose.material3.OutlinedTextFieldDefaults.Container(
                        enabled = true,
                        isError = !valid,
                        interactionSource = interaction,
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(),
                    )
                }
            )
        }
    }
}

/** Abgesetzte Fläche für eine Gruppe von Einstellungen */
@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(AppColors.CardBg)
            .padding(16.dp),
        content = content
    )
}

/** Einheitlicher Regler: runder Griff, schmale Spur ohne Lücke (statt des neuen Balken-Griffs) */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
) {
    val accent = AppColors.GreenLight
    val track = AppColors.RowActive
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        modifier = modifier,
        interactionSource = interaction,
        thumb = {
            Box(
                Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(accent)
                    .border(3.dp, Color.White.copy(alpha = 0.9f), CircleShape)
            )
        },
        track = { st ->
            val span = (st.valueRange.endInclusive - st.valueRange.start).takeIf { it > 0f } ?: 1f
            val f = ((st.value - st.valueRange.start) / span).coerceIn(0f, 1f)
            Canvas(Modifier.fillMaxWidth().height(6.dp)) {
                val y = size.height / 2
                drawLine(track, Offset(0f, y), Offset(size.width, y), strokeWidth = size.height, cap = StrokeCap.Round)
                drawLine(accent, Offset(0f, y), Offset(size.width * f, y), strokeWidth = size.height, cap = StrokeCap.Round)
            }
        }
    )
}

/** Kleine runde −/+ Taste */
/** Nächster 5-%-Schritt (0,05) nach oben oder unten, ausgehend vom gerundeten Wert */
private fun step5(v: Float, dir: Int): Float = ((v * 20f).roundToInt() + dir) / 20f

@Composable
private fun StepButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(AppColors.RowActive)
            .clickable(onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, label, tint = AppColors.GreenLight, modifier = Modifier.size(20.dp))
    }
}

/**
 * Wie runCatching { }.getOrNull(), reicht aber einen Abbruch (z. B. schneller Zeitraumwechsel) weiter,
 * damit ein abgebrochenes Laden nicht kurz als „nicht verfügbar“ erscheint.
 */
private inline fun <T> catchingOrNull(block: () -> T): T? = try {
    block()
} catch (e: kotlinx.coroutines.CancellationException) {
    throw e
} catch (e: Exception) {
    null
}

/**
 * v2.18: Update-Karte (nur GitHub-Version), immer sichtbar, gleiche Form wie „Hilfe & Über die App“.
 * Kein Update: „Neueste Version installiert“, antippen sieht sofort nach.
 * v2.21: Update da -> antippen lädt die APK in der App (Fortschritt auf der Karte, erneut tippen bricht ab),
 * danach öffnet sich das Installationsfenster von Android („Aktualisieren“).
 * Ist im Release keine APK angehängt, öffnet die Karte wie bisher die Release-Seite im Browser.
 */
@Composable
private fun UpdateCard(vm: ConverterViewModel) {
    if (BuildConfig.UPDATE_REPO.isEmpty()) return
    val info by de.valutacheck.data.UpdateCheck.info.collectAsState()
    val checking by de.valutacheck.data.UpdateCheck.checking.collectAsState()
    val install by de.valutacheck.data.UpdateInstaller.state.collectAsState()
    val u = info?.takeIf { it.url.isNotEmpty() }
    val context = androidx.compose.ui.platform.LocalContext.current
    val inApp = u != null && de.valutacheck.data.UpdateInstaller.isApkUrl(u.url)
    LaunchedEffect(u?.version, u?.url) {
        de.valutacheck.data.UpdateInstaller.refresh(context, u?.takeIf { inApp }, BuildConfig.VERSION_NAME)
    }
    // Zustand gehört nur zur aktuell angebotenen Version
    val st = when (val s = install) {
        is de.valutacheck.data.InstallState.Loading -> s.takeIf { inApp && it.version == u?.version }
        is de.valutacheck.data.InstallState.Ready -> s.takeIf { inApp && it.version == u?.version }
        is de.valutacheck.data.InstallState.Failed -> s.takeIf { inApp && it.version == u?.version }
        else -> null
    }
    val vText = u?.let { "v" + it.version.trim().trimStart('v', 'V') } ?: ""
    // Akzentfarbe, bei zu wenig Kontrast zur Karte weiß/fast schwarz
    val accent = AppColors.readableOn(AppColors.GreenLight, AppColors.CardBg)
    // v2.71: 20 dp höher als vorher (88 -> 68 dp)
    Spacer(Modifier.height(68.dp))
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(AppColors.CardBg)
            .clickable {
                when {
                    u == null -> vm.checkUpdateNow()
                    !inApp -> runCatching {
                        context.startActivity(
                            android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(u.url))
                                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                    st is de.valutacheck.data.InstallState.Loading -> de.valutacheck.data.UpdateInstaller.cancel()
                    st is de.valutacheck.data.InstallState.Ready ->
                        de.valutacheck.data.UpdateInstaller.install(context, tr(S.UPDATE_ALLOW))
                    else -> de.valutacheck.data.UpdateInstaller.start(
                        context, u, BuildConfig.VERSION_CODE.toLong(), tr(S.UPDATE_ALLOW)
                    )
                }
            }
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            when {
                st is de.valutacheck.data.InstallState.Loading ->
                    if (st.total > 0) CircularProgressIndicator(
                        progress = { (st.done.toFloat() / st.total).coerceIn(0f, 1f) },
                        modifier = Modifier.size(20.dp), color = accent, strokeWidth = 2.dp,
                        trackColor = AppColors.TextGray.copy(alpha = 0.3f)
                    ) else CircularProgressIndicator(Modifier.size(20.dp), color = accent, strokeWidth = 2.dp)
                st is de.valutacheck.data.InstallState.Ready -> Icon(Icons.Filled.CheckCircle, null, tint = accent)
                checking -> CircularProgressIndicator(Modifier.size(20.dp), color = accent, strokeWidth = 2.dp)
                u != null -> Icon(Icons.Filled.Download, null, tint = accent)
                else -> Icon(Icons.Outlined.CheckCircle, null, tint = AppColors.CardTitle)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            when {
                st is de.valutacheck.data.InstallState.Loading -> {
                    val pct = if (st.total > 0) (st.done * 100 / st.total).toInt().coerceIn(0, 100) else 0
                    Text(
                        tr(S.UPDATE_LOADING).replace("%s", vText).replace("%d", pct.toString()),
                        color = AppColors.OnRow, fontSize = 17.sp, maxLines = 2
                    )
                    Spacer(Modifier.height(8.dp))
                    if (st.total > 0) androidx.compose.material3.LinearProgressIndicator(
                        progress = { (st.done.toFloat() / st.total).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                        color = accent, trackColor = AppColors.TextGray.copy(alpha = 0.3f)
                    ) else androidx.compose.material3.LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                        color = accent, trackColor = AppColors.TextGray.copy(alpha = 0.3f)
                    )
                    Spacer(Modifier.height(6.dp))
                    fun mb(b: Long) = String.format(I18n.numberLocale, "%.1f", b / 1_048_576.0)
                    val size = if (st.total > 0) mb(st.done) + " / " + mb(st.total) + " MB" else mb(st.done) + " MB"
                    Text(size + " · " + tr(S.UPDATE_CANCEL_HINT), color = AppColors.TextGray, fontSize = 13.sp)
                }
                st is de.valutacheck.data.InstallState.Ready -> Text(
                    tr(S.UPDATE_READY).replace("%s", vText),
                    color = accent, fontSize = 17.sp, maxLines = 2
                )
                u != null -> {
                    Text(
                        tr(S.UPDATE_TO).replace("%s", vText),
                        color = accent, fontSize = 17.sp, maxLines = 2
                    )
                    if (inApp) Text(
                        tr(if (st is de.valutacheck.data.InstallState.Failed) S.UPDATE_FAILED else S.UPDATE_TAP_INSTALL),
                        color = AppColors.TextGray, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp)
                    )
                }
                else -> Text(tr(S.UP_TO_DATE), color = AppColors.CardTitle, fontSize = 17.sp, maxLines = 2)
            }
        }
    }
}

/** „2026-12-07“ -> „07.12.2026“ (andere Formate bleiben unverändert) */
private fun displayDate(raw: String): String {
    if (raw.isBlank()) return "–"
    return runCatching {
        LocalDate.parse(de.valutacheck.data.normalizeDate(raw).take(10)).format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
    }.getOrDefault(raw)
}

/** Interne Quellnamen für Nutzer lesbar machen (Anzeige im Bereich „Datenstand“) */
/** Trennt „EZB · Powered by CoinGecko (Cache)“ in („EZB (Cache)“, „Powered by CoinGecko“) */
private fun splitSource(label: String): Pair<String, String?> {
    val idx = label.lastIndexOf(" · ")
    if (idx < 0) return label to null
    val tail = label.substring(idx + 3)
    val crypto = listOf(de.valutacheck.data.RatesRepository.COINGECKO_LABEL, "Binance")
        .firstOrNull { tail.startsWith(it) } ?: return label to null
    return (label.substring(0, idx) + tail.removePrefix(crypto)) to crypto
}

private fun friendlySource(label: String): String =
    label.replace("fawazahmed0 currency-api", tr(S.MARKET))
        .replace("open.er-api.com", tr(S.MARKET))
        .replace(" (Cache)", " (" + tr(S.CACHED) + ")")
        .replace(" offline)", " – " + tr(S.OFFLINE_SHORT) + ")")

@Composable
private fun SectionTitle(t: String) {
    Text(t, color = AppColors.GreenLight, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(Modifier.padding(vertical = 3.dp)) {
        Text(label, color = AppColors.TextGray, modifier = Modifier.width(120.dp), fontSize = 14.sp)
        Text(value, color = AppColors.OnBg, fontSize = 14.sp)
    }
}

@Composable
private fun SourceIcon(id: String) {
    val bank = RateSources.bank(id)
    Box(Modifier.width(26.dp), contentAlignment = Alignment.Center) {
        if (bank == null) Icon(Icons.AutoMirrored.Filled.TrendingUp, null, tint = AppColors.GreenLight, modifier = Modifier.size(24.dp))
        else CurrencyIcon(bank.home, 20.sp)
    }
}

private fun sourceTitle(id: String): String {
    val b = RateSources.bank(id) ?: return tr(S.MARKET)
    return b.short + " – " + b.name
}

@Composable
private fun SourceDropdown(current: String, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    // Gleiche Optik wie die Sprachauswahl: einzeilige Zeile, Auswahl im Dialog
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(AppColors.RowActive)
            .clickable { open = true }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SourceIcon(current)
        Spacer(Modifier.width(12.dp))
        Text(
            sourceTitle(current), color = AppColors.OnRow, fontSize = 17.sp,
            maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Icon(Icons.Filled.ArrowDropDown, null, tint = AppColors.TextGray)
    }
    Text(
        (if (RateSources.bank(current) == null) tr(S.MARKET_SUB) else tr(S.BANK_SUB)) + ".",
        color = AppColors.TextGray, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp, start = 4.dp)
    )
    if (open) {
        val ids = listOf(RateSources.MARKET) + RateSources.banks.map { it.id }
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(tr(S.RATE_SOURCE)) },
            text = {
                LazyColumn(Modifier.height(420.dp)) {
                    items(ids, key = { it }) { id ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { open = false; onPick(id) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = id == current, onClick = { open = false; onPick(id) })
                            SourceIcon(id)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(sourceTitle(id), color = AppColors.OnRow, fontSize = 17.sp)
                                RateSources.bank(id)?.let {
                                    Text(
                                        it.home + " · " + Currencies.displayName(it.home, I18n.locale),
                                        color = AppColors.TextGray, fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { open = false }) { Text(tr(S.CANCEL)) } }
        )
    }
}


@Composable
private fun RadioRow(selected: Boolean, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Column {
            Text(title, color = AppColors.OnBg, fontSize = 17.sp)
            Text(subtitle, color = AppColors.TextGray, fontSize = 13.sp)
        }
    }
}

// ---------------- Kursverlauf ----------------

/** Gemeinsamer Zustand von Chart- und Vergleichsseite eines Währungspaars (bleibt beim Wischen erhalten) */
class ChartShared {
    val inverted = mutableStateOf(false)
    // v2.46: Start auf 5 Jahren, danach immer der zuletzt gewählte Zeitraum (auch nach Neustart)
    val days = mutableIntStateOf(ChartPeriodStore.days())
    val custom = mutableStateOf(ChartPeriodStore.custom())
    val compareCodes = mutableStateListOf<String>()
}

/** v2.46: zuletzt gewählter Chart-Zeitraum, gilt für jedes Währungspaar (Prefs „settings“) */
object ChartPeriodStore {
    const val DEFAULT_DAYS = 5 * 365
    private var prefs: android.content.SharedPreferences? = null
    fun init(ctx: android.content.Context) {
        if (prefs == null) prefs = ctx.applicationContext.getSharedPreferences("settings", android.content.Context.MODE_PRIVATE)
    }
    fun days(): Int = prefs?.getInt("chart_days", DEFAULT_DAYS) ?: DEFAULT_DAYS
    fun custom(): Pair<LocalDate, LocalDate>? = try {
        prefs?.getString("chart_custom", null)?.split("|")?.takeIf { it.size == 2 }
            ?.let { LocalDate.parse(it[0]) to LocalDate.parse(it[1]) }
    } catch (e: Exception) { null }
    fun save(days: Int, custom: Pair<LocalDate, LocalDate>?) {
        prefs?.edit()
            ?.putInt("chart_days", days)
            ?.putString("chart_custom", custom?.let { it.first.toString() + "|" + it.second.toString() })
            ?.apply()
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChartScreen(
    base: String,
    target: String,
    decimals: Int,
    currentRate: (String, String) -> Double?,
    load: suspend (String, String, Int) -> List<Pair<LocalDate, Double>>,
    loadCached: suspend (String, String, Int) -> List<Pair<LocalDate, Double>> = { _, _, _ -> emptyList() },
    loadRange: suspend (String, String, LocalDate, LocalDate) -> List<Pair<LocalDate, Double>> = { _, _, _, _ -> emptyList() },
    loadRangeCached: suspend (String, String, LocalDate, LocalDate) -> List<Pair<LocalDate, Double>> = { _, _, _, _ -> emptyList() },
    rateOn: suspend (String, String, LocalDate) -> Double? = { _, _, _ -> null },
    /** v2.58: Verlauf eines einzelnen Tages (Krypto stündlich, sonst ein Tageskurs) */
    loadDay: suspend (String, String, LocalDate) -> List<Pair<LocalDate, Double>> = { _, _, _ -> emptyList() },
    myCodes: List<String> = emptyList(),
    onBack: () -> Unit,
    /** Anderes Währungspaar gewählt (Titel antippen) */
    onPairChange: (String, String) -> Unit = { _, _ -> },
    /** v2.18: Vergleich ist eine eigene Seite rechts neben dem Chart (nach links wischen) */
    compare: Boolean = false,
    onCompareChange: (Boolean) -> Unit = {},
    /** Zeitraum, Umkehrung und Vergleichswährungen – gemeinsam für Chart- und Vergleichsseite */
    shared: ChartShared = remember { ChartShared() },
) {
    var showPairSheet by remember { mutableStateOf(false) }
    // v2.38: Kursalarm (Glocke oben, Fenster von unten)
    var showAlertSheet by remember { mutableStateOf(false) }
    val alertContext = androidx.compose.ui.platform.LocalContext.current
    val allAlerts by de.valutacheck.data.RateAlerts.flow(alertContext).collectAsState()
    var inverted by shared.inverted
    var days by shared.days
    // Eigener Zeitraum (Von/Bis), darf ganz in der Vergangenheit liegen; null = feste Zeiträume
    var custom by shared.custom
    var showRangeDialog by remember { mutableStateOf(false) }
    var points by remember { mutableStateOf<List<Pair<LocalDate, Double>>?>(null) }
    var failed by remember { mutableStateOf(false) }

    // Vergleich mehrerer Währungen gegenüber der Zielwährung
    val compareCodes = shared.compareCodes
    var compareData by remember { mutableStateOf<Map<String, List<Pair<LocalDate, Double>>>>(emptyMap()) }
    var compareLoading by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    // Ergebnis als Bild teilen / speichern
    var showExport by remember { mutableStateOf(false) }
    var exportPortrait by rememberSaveable { mutableStateOf(true) }
    var exportBusy by remember { mutableStateOf(false) }

    val b = if (inverted) target else base
    val t = if (inverted) base else target
    val pairAlerts = allAlerts.orEmpty().filter { it.base == b && it.target == t }
    // v2.49: mehrere Alarme pro Paar, jeder Zielkurs als eigene Linie
    val activePairAlerts = pairAlerts.count { it.enabled }
    val alertLines = pairAlerts.filter { it.enabled && it.type != de.valutacheck.data.RateAlert.PCT }.map { it.value }
    val shownDecimals = maxOf(decimals, 4)
    // v2.42: große Kurse (ab 1.000) mit 2 Nachkommastellen, z. B. „42.952,00“ statt „42.952,0000“
    fun shownDec(v: Double): Int = if (kotlin.math.abs(v) >= 1000) 2 else shownDecimals
    val dateFmt = DateTimeFormatter.ofPattern("dd.MM.yyyy")
    // v2.58: ein einzelner Tag ist ein eigener Zeitraum mit Von = Bis
    val singleDay = custom?.takeIf { it.first == it.second }?.first
    val periodText = custom?.let { if (singleDay != null) singleDay.format(dateFmt) else it.first.format(dateFmt) + " – " + it.second.format(dateFmt) } ?: periodLong(days)

    // v2.46: Zeitraum merken, damit er für das nächste Paar und nach einem Neustart gilt
    LaunchedEffect(days, custom) { ChartPeriodStore.save(days, custom) }
    LaunchedEffect(b, t, days, custom) {
        failed = false
        val c = custom
        // Sofort aus dem Speicher anzeigen, dann im Hintergrund ergänzen
        val cached = catchingOrNull {
            if (c != null && c.first == c.second) null
            else if (c != null) loadRangeCached(b, t, c.first, c.second) else loadCached(b, t, days)
        }
        points = cached?.takeIf { it.size >= 2 }
        val r = catchingOrNull {
            if (c != null && c.first == c.second) loadDay(b, t, c.first)
            else if (c != null) loadRange(b, t, c.first, c.second) else load(b, t, days)
        }
        if (r != null && r.size >= 2) {
            points = r
        } else if (points == null) {
            failed = true
            points = r ?: emptyList()
        }
    }

    // Beim ersten Öffnen des Vergleichs die Ausgangswährung schon eintragen
    LaunchedEffect(compare, b, t) {
        if (compare && compareCodes.isEmpty() && b != t) compareCodes.add(b)
    }
    val codesKey = compareCodes.toList()
    LaunchedEffect(compare, t, days, custom, codesKey) {
        if (!compare) return@LaunchedEffect
        val c = custom
        val codes = codesKey.filter { it != t }
        val cached = codes.mapNotNull { code ->
            val s = catchingOrNull {
                if (c != null && c.first == c.second) null
                else if (c != null) loadRangeCached(code, t, c.first, c.second) else loadCached(code, t, days)
            }
            if (s != null && s.size >= 2) code to s else null
        }.toMap()
        compareData = cached
        compareLoading = true
        val loaded = codes.map { code ->
            async {
                code to catchingOrNull {
                    if (c != null && c.first == c.second) loadDay(code, t, c.first)
                    else if (c != null) loadRange(code, t, c.first, c.second) else load(code, t, days)
                }.orEmpty()
            }
        }.awaitAll()
        compareData = codes.mapNotNull { code ->
            val s = loaded.firstOrNull { it.first == code }?.second?.takeIf { it.size >= 2 } ?: cached[code]
            s?.let { code to it }
        }.toMap()
        compareLoading = false
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val accentArgb = AppColors.GreenLight.toArgb()
    val exportPeriod = periodText
    // v2.75: bei eigenem Zeitraum steht das Datum nur in der Zeile unter den Zeitraum-Knöpfen
    val headPeriod = if (custom != null) "" else " · " + periodText
    /** Bild im Hintergrund zeichnen, dann [action] ausführen (Dateizugriffe darin im Hintergrund) */
    fun withExportBitmap(action: suspend (android.graphics.Bitmap) -> Unit) {
        if (exportBusy) return
        // v2.35: Im Vergleich alle Linien, im normalen Chart der einzelne Verlauf
        val render: () -> android.graphics.Bitmap
        if (compare) {
            val lines = compareCodes.filter { it != t }.mapNotNull { code ->
                compareData[code]?.let { ExportLine(code, compareColor(compareCodes.indexOf(code)).toArgb(), it) }
            }
            if (lines.isEmpty()) return
            render = { CompareExport.render(context, exportPortrait, t, exportPeriod, accentArgb, lines) }
        } else {
            val pts = points?.takeIf { it.size >= 2 } ?: return
            val bb = b; val tt = t; val dec = shownDec(pts.last().second)
            render = { CompareExport.renderSingle(context, exportPortrait, bb, tt, exportPeriod, accentArgb, pts, dec) }
        }
        exportBusy = true
        scope.launch {
            val bmp = runCatching {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { render() }
            }.getOrNull()
            exportBusy = false
            if (bmp != null) action(bmp)
            else android.widget.Toast.makeText(context, tr(S.SAVE_FAILED), android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    fun saveNow() = withExportBitmap { bmp ->
        val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            CompareExport.saveToGallery(context, bmp)
        }
        android.widget.Toast.makeText(context, tr(if (ok) S.SAVED else S.SAVE_FAILED), android.widget.Toast.LENGTH_SHORT).show()
        if (ok) showExport = false
    }
    // Android 8/9 brauchen zum Speichern in die Galerie eine Berechtigung
    val storagePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) saveNow()
        else android.widget.Toast.makeText(context, tr(S.SAVE_FAILED), android.widget.Toast.LENGTH_SHORT).show()
    }

    // „+ Währung“ im Vergleich: dieselbe Auswahl wie beim Hinzufügen (Tabs Währungen/Krypto),
    // die eigenen Währungen stehen oben
    if (showAddDialog) {
        androidx.activity.compose.BackHandler { showAddDialog = false }
        PickerScreen(
            selected = compareCodes.toList(),
            available = null,
            title = tr(S.ADD_CURRENCY),
            onBack = { showAddDialog = false },
            onPick = { },
            pinned = myCodes,
            exclude = setOf(t),
            // v2.45: Mehrfachauswahl wie auf der Hauptseite, höchstens COMPARE_MAX
            onDone = { codes ->
                compareCodes.clear()
                compareCodes.addAll(codes.filter { it != t }.distinct().take(COMPARE_MAX))
                showAddDialog = false
            },
            maxCount = COMPARE_MAX,
            allowEmpty = true,
        )
        return
    }

    Scaffold(
        containerColor = AppColors.Bg,
        topBar = {
            // v2.65: Kopfzeile nur Zurück + Symbole, das Paar steht darunter mittig
            AppTopBar("", onBack) {
                // v2.36: Teilen/Speichern ganz rechts, links daneben Vergleich.
                // v2.61: kein Wechsel-Symbol mehr oben, damit der Paar-Pfeil ▾ Platz hat;
                // getauscht wird in der Paarauswahl (⇄ zwischen Von und Nach)
                // v2.46: Glocke = Kursalarm (nur im normalen Chart), jetzt links vom Vergleich
                if (!compare) {
                    AlertBell(active = activePairAlerts > 0, count = activePairAlerts) { showAlertSheet = true }
                }
                IconButton(onClick = {
                    onCompareChange(!compare)
                }) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (compare) AppColors.GreenDark else Color.Transparent)
                            .padding(6.dp)
                    ) {
                        Icon(
                            CompareIcon, tr(S.COMPARE),
                            tint = if (compare) AppColors.GreenLight else AppColors.OnBg
                        )
                    }
                }
                IconButton(
                    onClick = { showExport = true },
                    enabled = if (compare) compareData.isNotEmpty() else (points?.size ?: 0) >= 2
                ) {
                    Icon(Icons.Filled.Share, tr(S.EXPORT_TITLE))
                }
            }
        }
    ) { pad ->
        Column(
            Modifier
                .padding(pad)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            val p = points
            // v2.65: Währungspaar eine Zeile unter der Kopfzeile, mittig; Antippen = Paarauswahl
            Row(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClickLabel = tr(S.CURRENCY_PAIR)) { showPairSheet = true }
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("$b → $t", color = AppColors.OnBg, fontSize = 22.sp)
                Icon(Icons.Filled.ArrowDropDown, null, tint = AppColors.GreenLight)
            }
            // v2.73: Zeilen unter dem Währungspaar mittig
            if (compare) {
                Text(
                    tr(S.COMPARE_VS).replace("%s", t),
                    color = AppColors.OnBg, fontSize = 24.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.CenterHorizontally), textAlign = TextAlign.Center
                )
                Text(
                    tr(S.CHANGE_PCT) + headPeriod,
                    color = AppColors.TextGray, fontSize = 16.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally), textAlign = TextAlign.Center
                )
            } else {
                // v2.63: bei einem gewählten Tag (nicht heute) der Schlusskurs dieses Tages statt des heutigen Kurses
                val now = if (singleDay != null && singleDay != LocalDate.now()) p?.takeIf { it.size >= 2 }?.last()?.second
                    else currentRate(b, t)
                Text(
                    "1 $b = " + (now?.let { Fmt.number(it, shownDec(it), fixed = true) } ?: "—") + " $t",
                    color = AppColors.OnBg, fontSize = 26.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.CenterHorizontally), textAlign = TextAlign.Center
                )
                if (p != null && p.size >= 2) {
                    val first = p.first().second
                    val last = p.last().second
                    val change = (last - first) / first * 100
                    if (singleDay != null && p.all { it.second == first }) {
                        // v2.58: nur ein Tageskurs – keine Veränderung anzeigen
                        Text(if (custom != null) " " else periodText, color = AppColors.TextGray, fontSize = 16.sp, modifier = Modifier.align(Alignment.CenterHorizontally), textAlign = TextAlign.Center)
                    } else
                    Text(
                        (if (change >= 0) "+" else "") + java.text.DecimalFormat("0.00", Fmt.symbols).format(change) +
                                " %" + headPeriod,
                        color = if (change >= 0) AppColors.Up else AppColors.Down,
                        fontSize = 16.sp,
                        modifier = Modifier.align(Alignment.CenterHorizontally), textAlign = TextAlign.Center
                    )
                } else {
                    Text(" ", fontSize = 16.sp)
                }
            }

            // v2.32: 5 dp weniger Abstand, dafür 48 dp hohe Tippfläche (sichtbar weiter 38 dp)
            Spacer(Modifier.height(11.dp))
            // Alle Zeiträume passen in eine Zeile; „Eigener“ ist das Kalender-Symbol am Ende (immer sichtbar)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                PERIODS.forEach { d ->
                    val sel = custom == null && d == days
                    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                    Box(
                        Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable(interactionSource = src, indication = null) { custom = null; days = d }
                            .padding(vertical = 5.dp)   // sichtbar 38 dp (v2.17: alle Felder exakt gleich hoch)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) AppColors.GreenDark else AppColors.RowActive)
                            .indication(src, androidx.compose.foundation.LocalIndication.current),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            periodShort(d), color = if (sel) AppColors.GreenLight else AppColors.OnRow,
                            fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, softWrap = false
                        )
                    }
                }
                val calSrc = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                Box(
                    Modifier
                        .weight(1.1f)
                        .height(48.dp)
                        .clickable(interactionSource = calSrc, indication = null, onClickLabel = tr(S.CUSTOM)) { showRangeDialog = true }
                        .padding(vertical = 5.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (custom != null) AppColors.GreenDark else AppColors.RowActive)
                        .indication(calSrc, androidx.compose.foundation.LocalIndication.current),
                    contentAlignment = Alignment.Center
                ) {
                    // v2.17: weiß wie die Text-Felder, erst bei Auswahl in der Akzentfarbe
                    Icon(
                        Icons.Filled.CalendarMonth, tr(S.CUSTOM),
                        tint = if (custom != null) AppColors.GreenLight else AppColors.OnRow,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            custom?.let { c ->
                Spacer(Modifier.height(5.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppColors.RowDark)
                        .clickable { showRangeDialog = true }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.CalendarMonth, null, tint = AppColors.GreenLight, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        periodText,
                        color = AppColors.OnRow, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(tr(S.CHANGE), color = AppColors.GreenLight, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(if (custom == null) 11.dp else 16.dp))

            if (compare) {
                val series = compareCodes.filter { it != t }.mapNotNull { code ->
                    compareData[code]?.let { Triple(code, compareColor(compareCodes.indexOf(code)), it) }
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(AppColors.RowDark)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        series.isNotEmpty() -> MultiLineChart(series, Modifier.fillMaxSize(), singleDay = singleDay != null)
                        compareLoading -> CircularProgressIndicator(color = AppColors.GreenLight)
                        compareCodes.isEmpty() -> Text(tr(S.ADD_CURRENCY), color = AppColors.TextGray)
                        else -> Text(tr(S.UNAVAILABLE), color = AppColors.TextGray)
                    }
                }
                Spacer(Modifier.height(10.dp))
                // Legende: Währungen entfernen oder hinzufügen
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    compareCodes.forEachIndexed { i, code ->
                        Row(
                            Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(AppColors.RowActive)
                                .clickable { compareCodes.remove(code) }
                                .padding(start = 9.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(9.dp).clip(CircleShape).background(compareColor(i)))
                            Spacer(Modifier.width(6.dp))
                            Text(code, color = AppColors.OnRow, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Filled.Close, tr(S.REMOVE), tint = AppColors.TextGray, modifier = Modifier.size(14.dp))
                        }
                    }
                    if (compareCodes.size < COMPARE_MAX) {
                        Row(
                            Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, AppColors.GreenLight, RoundedCornerShape(12.dp))
                                .clickable { showAddDialog = true }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Add, null, tint = AppColors.GreenLight, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tr(S.CURRENCY), color = AppColors.GreenLight, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                // Rangliste
                if (series.isNotEmpty()) {
                    Spacer(Modifier.height(18.dp))
                    Text(
                        tr(S.RANKING) + headPeriod,
                        color = AppColors.GreenLight, fontSize = 15.sp, fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    val ranked = series.map { (code, col, s) ->
                        Triple(code, col, (s.last().second / s.first().second - 1) * 100)
                    }.sortedByDescending { it.third }
                    val maxAbs = ranked.maxOf { abs(it.third) }.coerceAtLeast(0.1)
                    ranked.forEach { (code, col, pct) ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(9.dp).clip(CircleShape).background(col))
                            Spacer(Modifier.width(10.dp))
                            Box(Modifier.width(30.dp), contentAlignment = Alignment.Center) { CurrencyIcon(code, 20.sp) }
                            Spacer(Modifier.width(8.dp))
                            Text(code, color = AppColors.OnBg, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(48.dp))
                            Canvas(
                                Modifier
                                    .weight(1f)
                                    .height(8.dp)
                            ) {
                                val r = androidx.compose.ui.geometry.CornerRadius(size.height / 2)
                                drawRoundRect(Color(0xFF26272B), cornerRadius = r)
                                val mid = size.width / 2
                                val len = (abs(pct) / maxAbs * mid).toFloat().coerceAtLeast(size.height)
                                val left = if (pct >= 0) mid else mid - len
                                drawRoundRect(
                                    if (pct >= 0) AppColors.Up else AppColors.Down,
                                    topLeft = Offset(left, 0f),
                                    size = androidx.compose.ui.geometry.Size(len, size.height),
                                    cornerRadius = r
                                )
                            }
                            Text(
                                pctText(pct),
                                color = if (pct >= 0) AppColors.Up else AppColors.Down,
                                fontSize = 15.sp, fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(78.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            } else {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(AppColors.RowDark)
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                when {
                    p == null -> CircularProgressIndicator(color = AppColors.GreenLight)
                    failed -> Text(
                        tr(S.UNAVAILABLE),
                        color = AppColors.TextGray
                    )
                    else -> LineChart(
                        p, Modifier.fillMaxSize(), alertLines,
                        // v2.58: ein Tag – Stundenverlauf mit Uhrzeiten, sonst nur das Datum
                        xLabelsOverride = singleDay?.let { d ->
                            if (p is DayCurve) DAY_LABELS else listOf(d.format(dateFmt))
                        }
                    )
                }
            }

            if (p != null && p.size >= 2) {
                if (singleDay != null) {
                    if (p.all { it.second == p.first().second }) {
                        Text(tr(S.ONE_RATE_PER_DAY), color = AppColors.TextGray, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                    }
                } else
                Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    Text(p.first().first.format(dateFmt), color = AppColors.TextGray, fontSize = 12.sp)
                    Spacer(Modifier.weight(1f))
                    Text(p.last().first.format(dateFmt), color = AppColors.TextGray, fontSize = 12.sp)
                }
                Spacer(Modifier.height(16.dp))
                val values = p.map { it.second }
                InfoLine(tr(S.HIGH), Fmt.number(values.max(), shownDec(values.max()), fixed = true) + " $t")
                InfoLine(tr(S.LOW), Fmt.number(values.min(), shownDec(values.max()), fixed = true) + " $t")
                InfoLine(tr(S.AVG), Fmt.number(values.average(), shownDec(values.max()), fixed = true) + " $t")
            }

            Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showAlertSheet) {
        AlertSheet(b, t, currentRate(b, t), existing = null, onDismiss = { showAlertSheet = false }, pairList = true)
    }

    if (showPairSheet) {
        PairSheet(
            base = b, target = t, myCodes = myCodes,
            onDismiss = { showPairSheet = false },
            onApply = { nb, nt ->
                showPairSheet = false
                if (nb != b || nt != t) onPairChange(nb, nt)
            }
        )
    }

    if (showExport) {
        androidx.compose.material3.ModalBottomSheet(
            onDismissRequest = { showExport = false },
            containerColor = AppColors.RowActive,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = 28.dp)
            ) {
                Text(tr(if (compare) S.EXPORT_TITLE else S.EXPORT_CHART), color = AppColors.OnRow, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                if (compare) Text(tr(S.EXPORT_SUB), color = AppColors.TextGray, fontSize = 13.sp)
                Spacer(Modifier.height(14.dp))
                // Format: Hoch- oder Querformat
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(true to tr(S.PORTRAIT), false to tr(S.LANDSCAPE)).forEach { (portrait, label) ->
                        val sel = exportPortrait == portrait
                        Box(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) AppColors.GreenDark else AppColors.RowDark)
                                .border(1.dp, if (sel) AppColors.GreenLight else Color.Transparent, RoundedCornerShape(10.dp))
                                .selectable(selected = sel, role = Role.RadioButton) { exportPortrait = portrait }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, color = AppColors.OnRow, fontSize = 14.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                ExportOption(Icons.Filled.Share, tr(S.SHARE), tr(S.SHARE_HINT), exportBusy) {
                    withExportBitmap { bmp ->
                        val uri = catchingOrNull {
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                CompareExport.writeShareFile(context, bmp)
                            }
                        }
                        val ok = uri != null && runCatching { CompareExport.share(context, uri) }.isSuccess
                        if (!ok) android.widget.Toast.makeText(context, tr(S.SAVE_FAILED), android.widget.Toast.LENGTH_SHORT).show()
                        showExport = false
                    }
                }
                ExportOption(Icons.Filled.Download, tr(S.SAVE_GALLERY), android.os.Environment.DIRECTORY_PICTURES + "/ValutaCheck", exportBusy) {
                    val needsPermission = android.os.Build.VERSION.SDK_INT < 29 &&
                        androidx.core.content.ContextCompat.checkSelfPermission(
                            context, android.Manifest.permission.WRITE_EXTERNAL_STORAGE
                        ) != android.content.pm.PackageManager.PERMISSION_GRANTED
                    if (needsPermission) storagePermission.launch(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    else saveNow()
                }
            }
        }
    }

    if (showRangeDialog) {
        RangeDialog(
            initial = custom,
            onApply = { custom = it; showRangeDialog = false },
            // v2.56: nur „Von“ = Kurs an diesem Tag (nicht auf der Vergleichsseite)
            // v2.58: nur „Von“ = dieser eine Tag als Zeitraum (Von = Bis)
            onSingle = { d: LocalDate -> custom = d to d; showRangeDialog = false },
            onDismiss = { showRangeDialog = false }
        )
    }

}

/** Zeile im Fenster „Ergebnis als Bild“ */
@Composable
private fun ExportOption(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    hint: String,
    busy: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = !busy, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (busy) CircularProgressIndicator(color = AppColors.GreenLight, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
        else Icon(icon, null, tint = AppColors.OnRow, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Text(title, color = AppColors.OnRow, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text(hint, color = AppColors.TextGray, fontSize = 12.sp, maxLines = 1)
    }
}

/**
 * Symbol „Vergleichen“: der Trendpfeil aus der Hauptliste (TrendingUp) mit einer zweiten,
 * blasseren Linie darunter – mehrere Verläufe, gleiche Optik wie das Chart-Symbol.
 */
private val CompareIcon: androidx.compose.ui.graphics.vector.ImageVector by lazy {
    androidx.compose.ui.graphics.vector.ImageVector.Builder(
        name = "CompareTrend", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).apply {
        // Trendpfeil (Material „trending_up“)
        addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser()
                .parsePathString("M16 6l2.29 2.29-4.88 4.88-4-4L2 16.59 3.41 18l6-6 4 4 6.3-6.29L22 12V6z").toNodes(),
            fill = androidx.compose.ui.graphics.SolidColor(Color.Black)
        )
        // zweite Linie, halb transparent
        addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser()
                .parsePathString("M2 21.5L8 16.5L12 19.7L17.2 15.1L22 17.7").toNodes(),
            stroke = androidx.compose.ui.graphics.SolidColor(Color.Black),
            strokeAlpha = 0.55f,
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        )
    }.build()
}

/** Höchstzahl der Linien im Vergleich */
private const val COMPARE_MAX = 6

/** Linienfarben im Vergleich: erste = Akzentfarbe */
private fun compareColor(i: Int): Color = when (i % COMPARE_MAX) {
    0 -> AppColors.GreenLight
    1 -> Color(0xFFF5B342)
    2 -> Color(0xFFB47CF0)
    3 -> Color(0xFF4CC3B0)
    4 -> Color(0xFFF07FB0)
    else -> Color(0xFF9BD35A)
}

/** „+3,2 %“ / „−4,1 %“ */
private fun pctText(v: Double, digits: Int = 1): String {
    val f = java.text.DecimalFormat(if (digits <= 0) "0" else "0." + "0".repeat(digits), Fmt.symbols)
    val s = f.format(abs(v))
    val zero = s.all { it == '0' || !it.isDigit() }
    return (if (zero) "±" else if (v > 0) "+" else "−") + s + " %"
}

private val EARLIEST_DATE: LocalDate = LocalDate.of(2000, 1, 3)

private fun parseDate(raw: String): LocalDate? {
    val s = raw.trim()
    val digits = s.filter { it.isDigit() }
    val parts = s.split('.', '/', '-', ' ').filter { it.isNotBlank() }
    return runCatching {
        when {
            parts.size == 3 -> {
                var y = parts[2].toInt()
                if (y < 100) y += 2000
                LocalDate.of(y, parts[1].toInt(), parts[0].toInt())
            }
            digits.length == 8 && digits == s -> LocalDate.of(
                digits.substring(4).toInt(), digits.substring(2, 4).toInt(), digits.substring(0, 2).toInt()
            )
            else -> null
        }
    }.getOrNull()
}

/** Dialog „Zeitraum wählen“: Von/Bis eintippen oder im Kalender wählen, dazu Schnellwahl */
@Composable
private fun RangeDialog(
    initial: Pair<LocalDate, LocalDate>?,
    onApply: (Pair<LocalDate, LocalDate>) -> Unit,
    onDismiss: () -> Unit,
    /** v2.56: wenn gesetzt, darf „Bis“ leer bleiben – dann gilt nur der Tag „Von“ */
    onSingle: ((LocalDate) -> Unit)? = null,
) {
    val fmt = DateTimeFormatter.ofPattern("dd.MM.yyyy")
    val today = LocalDate.now()
    // v2.58: auf der Chartseite öffnet der Kalender immer leer
    var fromText by remember { mutableStateOf(if (onSingle != null) "" else initial?.first?.format(fmt) ?: today.minusYears(1).format(fmt)) }
    // v2.56: ohne eigenen Zeitraum bleibt „Bis“ leer (= Kurs an einem Tag), sofern erlaubt
    var toText by remember { mutableStateOf(if (onSingle != null) "" else initial?.second?.format(fmt) ?: today.format(fmt)) }
    var calendarFor by remember { mutableIntStateOf(0) } // 0 = zu, 1 = Von, 2 = Bis
    // Wird nach jeder Kalenderauswahl erhöht: Die Textfelder werden dann neu aufgebaut.
    // Sonst kann die noch verbundene Tastatur (IME) beim Zurückkehren in den Dialog
    // den alten Text wieder hineinschreiben und das Kalenderdatum überschreiben.
    var fieldVersion by remember { mutableIntStateOf(0) }

    val from = parseDate(fromText)
    val to = parseDate(toText)
    val valid = from != null && to != null && from.isBefore(to) &&
            !from.isBefore(EARLIEST_DATE) && !to.isAfter(today)
    val single = onSingle != null && toText.isBlank() && from != null &&
            !from.isBefore(EARLIEST_DATE) && !from.isAfter(today)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(tr(S.PICK_RANGE), fontSize = 14.sp, color = AppColors.TextGray)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (valid) from!!.format(fmt) + " – " + to!!.format(fmt) else if (single) from!!.format(fmt) else "–",
                    fontSize = 22.sp
                )
            }
        },
        text = {
            Column {
                val focusManager = LocalFocusManager.current
                val keyboard = LocalSoftwareKeyboardController.current
                listOf(1 to fromText, 2 to toText).forEach { (which, value) ->
                    key(which, fieldVersion) {
                    OutlinedTextField(
                        value = value,
                        onValueChange = { v -> if (which == 1) fromText = v.take(10) else toText = v.take(10) },
                        label = { Text(if (which == 1) tr(S.FROM) else tr(S.TO)) },
                        singleLine = true,
                        isError = value.isNotBlank() && parseDate(value) == null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        trailingIcon = {
                            IconButton(onClick = {
                                // Fokus und Tastatur lösen, bevor der Kalender aufgeht
                                focusManager.clearFocus(force = true)
                                keyboard?.hide()
                                calendarFor = which
                            }) {
                                Icon(Icons.Filled.CalendarMonth, tr(S.PICK_DATE))
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                    )
                    }
                }
                Text(
                    tr(S.DATE_FORMAT) + " · " + tr(S.EARLIEST).replace("%s", EARLIEST_DATE.format(fmt)),
                    color = if (from != null && to != null && !valid) AppColors.Down else AppColors.TextGray,
                    fontSize = 12.sp
                )
                if (from != null && to != null && !valid) {
                    Text(tr(S.RANGE_INVALID), color = AppColors.Down, fontSize = 12.sp)
                }
                if (onSingle != null) {
                    Text(tr(S.SINGLE_DAY_HINT), color = AppColors.GreenLight, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(12.dp))
                // Schnellwahl: letztes Kalenderjahr, die zwei Jahre davor, seit sechs Jahren
                val y = today.year
                val quick = listOf(
                    tr(S.LAST_YEAR) to (LocalDate.of(y - 1, 1, 1) to LocalDate.of(y - 1, 12, 31)),
                    "${y - 2}" to (LocalDate.of(y - 2, 1, 1) to LocalDate.of(y - 2, 12, 31)),
                    "${y - 3}" to (LocalDate.of(y - 3, 1, 1) to LocalDate.of(y - 3, 12, 31)),
                    tr(S.SINCE).replace("%s", "${y - 6}") to (LocalDate.of(y - 6, 1, 1) to today),
                )
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quick.forEach { (label, r) ->
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(AppColors.RowActive)
                                .clickable { fromText = r.first.format(fmt); toText = r.second.format(fmt) }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(label, color = AppColors.OnRow, fontSize = 13.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = valid || single, onClick = { if (valid) onApply(from!! to to!!) else onSingle?.invoke(from!!) }) {
                Text(tr(S.APPLY), color = if (valid || single) AppColors.GreenLight else AppColors.TextGray)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr(S.CANCEL)) } }
    )

    if (calendarFor != 0) {
        val start = (if (calendarFor == 1) from else to) ?: today
        SingleDateDialog(
            initial = start,
            onPick = { d ->
                if (calendarFor == 1) fromText = d.format(fmt) else toText = d.format(fmt)
                fieldVersion++
            },
            onDismiss = { calendarFor = 0 }
        )
    }
}

/** Kalender für ein einzelnes Datum (03.01.2000 bis heute) */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SingleDateDialog(initial: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val zone = java.time.ZoneOffset.UTC
    val minMs = EARLIEST_DATE.atStartOfDay(zone).toInstant().toEpochMilli()
    val maxMs = LocalDate.now().atStartOfDay(zone).toInstant().toEpochMilli()
    val dpState = rememberDatePickerState(
        initialSelectedDateMillis = initial.atStartOfDay(zone).toInstant().toEpochMilli().coerceIn(minMs, maxMs),
        yearRange = 2000..LocalDate.now().year,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis in minMs..maxMs
        }
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                dpState.selectedDateMillis?.let {
                    onPick(java.time.Instant.ofEpochMilli(it).atZone(zone).toLocalDate())
                }
                onDismiss()
            }) { Text(tr(S.APPLY), color = AppColors.GreenLight) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr(S.CANCEL)) }
        }
    ) {
        DatePicker(state = dpState)
    }
}

/** Mehrere Verläufe als Veränderung in % ab Beginn (alle starten bei 0 %), x-Achse nach Datum */
@Composable
private fun MultiLineChart(
    series: List<Triple<String, Color, List<Pair<LocalDate, Double>>>>,
    modifier: Modifier,
    /** v2.59: ein einzelner Tag – x-Achse in Minuten 0..1440 (Stundenkurse bzw. ein Tageskurs) */
    singleDay: Boolean = false,
) {
    val pct = series.map { (code, col, pts) ->
        val f = pts.first().second
        val n = pts.size
        Triple(code, col, pts.mapIndexed { i, it ->
            val dm = (pts as? DayCurve)?.minutes
            val x = if (!singleDay) it.first.toEpochDay()
            else if (dm != null) dm[i].toLong()                   // v2.62: Uhrzeit des Kurses
            else if (n <= 2) (if (i == 0) 0L else 1440L)          // ein Tageskurs: gerade Linie über den Tag
            else i * 1440L / (n - 1)
            x to (it.second / f - 1) * 100
        })
    }
    val x0 = if (singleDay) 0L else pct.minOf { it.third.first().first }
    val x1 = if (singleDay) 1440L else pct.maxOf { it.third.last().first }.coerceAtLeast(x0 + 1)
    val all = pct.flatMap { s -> s.third.map { it.second } } + 0.0
    val mn = all.min()
    val mx = all.max()
    val range = (mx - mn).takeIf { it > 0 } ?: 1.0
    val lo = mn - range * 0.08
    val hi = mx + range * 0.08
    val step = (hi - lo) / 3
    val yDigits = if (step >= 3) 0 else if (step >= 0.3) 1 else 2
    val yLabels = (3 downTo 0).map { pctText(lo + step * it, yDigits) }

    val first = LocalDate.ofEpochDay(x0)
    val last = LocalDate.ofEpochDay(x1)
    val spanDays = x1 - x0
    val xFmt = DateTimeFormatter.ofPattern(
        when {
            spanDays > 3 * 365 -> "yyyy"
            spanDays > 120 -> "MM.yy"
            else -> "dd.MM."
        }
    )
    val xLabels = if (singleDay) DAY_LABELS
    else if (spanDays < 3) listOf(first.format(xFmt), last.format(xFmt))
    else (0..3).map { i -> first.plusDays(spanDays * i / 3).format(xFmt) }

    // Achsenspalte nur so breit wie der längste Wert -> rechter Rand = linker Rand
    val axisMeasurer = androidx.compose.ui.text.rememberTextMeasurer()
    val axisStyle = androidx.compose.material3.LocalTextStyle.current.merge(androidx.compose.ui.text.TextStyle(fontSize = 10.sp, lineHeight = 14.sp))
    val axisDensity = androidx.compose.ui.platform.LocalDensity.current
    val axisWidth = with(axisDensity) {
        // v2.42: mit demselben Stil messen wie gezeichnet (vorher wurde die letzte Ziffer abgeschnitten)
        yLabels.maxOf { axisMeasurer.measure(it, axisStyle).size.width }.toDp() + 2.dp
    } + 6.dp + 2.dp
    val labelPad = 7.dp
    val gridColor = Color(0xFF2E2F33)
    var touchX by remember(series, singleDay) { mutableStateOf<Float?>(null) }
    var chartWidth by remember { mutableStateOf(1f) }
    val touchDay = touchX?.let { tx -> x0 + ((tx / chartWidth).coerceIn(0f, 1f) * (x1 - x0)).roundToInt() }

    Column(modifier) {
        Row(Modifier.weight(1f).fillMaxWidth()) {
            Box(Modifier.weight(1f).fillMaxHeight()) {
                Canvas(
                    Modifier
                        .fillMaxSize()
                        .onSizeChanged { chartWidth = it.width.toFloat() }
                        .semantics {
                            contentDescription = tr(S.COMPARE) + ": " + pct.joinToString(", ") { (c, _, s) ->
                                c + " " + pctText(s.last().second)
                            }
                        }
                        .pointerInput(series) {
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                touchX = down.position.x
                                down.consume()
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull() ?: break
                                    if (!change.pressed) break
                                    touchX = change.position.x
                                    change.consume()
                                }
                                touchX = null
                            }
                        }
                ) {
                    val pad = labelPad.toPx()
                    val w = size.width
                    val h = size.height - 2 * pad
                    fun y(v: Double) = (pad + h - (v - lo) / (hi - lo) * h).toFloat()
                    fun x(d: Long) = ((d - x0).toDouble() / (x1 - x0) * w).toFloat()
                    for (i in 0..3) {
                        val gy = pad + h * i / 3f
                        drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
                    }
                    // v2.62: senkrechte Linien passend zu den Achsen-Beschriftungen (ein Tag: alle 6 Stunden)
                    val cols = if (singleDay) 4 else 3
                    for (i in 0..cols) {
                        val gx = w * i / cols.toFloat()
                        drawLine(gridColor, Offset(gx, pad), Offset(gx, pad + h), strokeWidth = 1f)
                    }
                    // 0-%-Linie gestrichelt
                    drawLine(
                        Color.White.copy(alpha = 0.35f), Offset(0f, y(0.0)), Offset(w, y(0.0)),
                        strokeWidth = 2f,
                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                    )
                    pct.forEach { (_, col, s) ->
                        val line = Path()
                        s.forEachIndexed { i, (d, v) -> if (i == 0) line.moveTo(x(d), y(v)) else line.lineTo(x(d), y(v)) }
                        drawPath(line, col, style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        val (ld, lv) = s.last()
                        drawCircle(col, radius = 6f, center = Offset(x(ld), y(lv)))
                    }
                    touchDay?.let { td ->
                        val px = x(td)
                        drawLine(
                            Color.White.copy(alpha = 0.55f), Offset(px, pad), Offset(px, pad + h),
                            strokeWidth = 2f,
                            pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                        )
                        pct.forEach { (_, col, s) ->
                            val near = s.minByOrNull { abs(it.first - td) } ?: return@forEach
                            drawCircle(Color.White, radius = 8f, center = Offset(x(near.first), y(near.second)))
                            drawCircle(col, radius = 5.5f, center = Offset(x(near.first), y(near.second)))
                        }
                    }
                }
                touchDay?.let { td ->
                    Column(
                        Modifier
                            .align(Alignment.TopCenter)
                            .clip(RoundedCornerShape(10.dp))
                            .background(AppColors.RowActive)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            // v2.62: Uhrzeit des nächsten Kurses statt der Fingerposition
                            if (singleDay) dayTimeText((pct.flatMap { it.third }.minByOrNull { abs(it.first - td) }?.first ?: td).toInt())
                            else LocalDate.ofEpochDay(td).format(DateTimeFormatter.ofPattern("dd.MM.yyyy")),
                            color = AppColors.OnRow, fontSize = 12.sp, fontWeight = FontWeight.Bold
                        )
                        pct.forEach { (code, col, s) ->
                            val near = s.minByOrNull { abs(it.first - td) } ?: return@forEach
                            Text("● $code " + pctText(near.second), color = col, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            Column(
                Modifier
                    .width(axisWidth)
                    .fillMaxHeight()
                    .padding(start = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.Start
            ) {
                yLabels.forEach {
                    Text(it, color = AppColors.TextGray, fontSize = 10.sp, maxLines = 1, lineHeight = 14.sp)
                }
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(end = axisWidth, top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            xLabels.forEach { Text(it, color = AppColors.TextGray, fontSize = 10.sp, maxLines = 1) }
        }
    }
}

/** Zeiträume in Tagen, 0 = maximal (ab 2000) */
/** Zeiträume im Chart: 1T, 1W, 1M, 1J, 5J, Max (0 = maximal) */
private val PERIODS = listOf(1, 7, 30, 365, 5 * 365, 0)

private fun periodShort(d: Int): String = when (d) {
    0 -> tr(S.MAX)
    1 -> "1" + tr(S.DAY_SHORT)
    7 -> "1" + tr(S.WEEK_SHORT)
    30 -> "1" + tr(S.MONTH_SHORT)
    else -> if (d < 365) "$d" + tr(S.DAY_SHORT) else "${d / 365}" + tr(S.YEAR_SHORT)
}

private fun periodLong(d: Int): String = when (d) {
    0 -> tr(S.MAX)
    1 -> tr(S.ONE_DAY)
    7 -> tr(S.ONE_WEEK)
    30 -> tr(S.ONE_MONTH)
    365 -> tr(S.ONE_YEAR)
    else -> if (d < 365) "$d " + tr(S.DAYS) else "${d / 365} " + tr(S.YEARS)
}

@Composable
private fun LanguageDialog(current: String, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val options = listOf("system" to tr(S.SYSTEM_LANG)) + I18n.languages
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(S.LANGUAGE)) },
        text = {
            LazyColumn(Modifier.height(420.dp)) {
                items(options, key = { it.first }) { (code, name) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onPick(code) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = code == current, onClick = { onPick(code) })
                        Text(name, color = AppColors.OnRow, fontSize = 17.sp)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr(S.CANCEL)) } }
    )
}

/** v2.62: Achsen-Beschriftung eines einzelnen Tages */
private val DAY_LABELS = listOf("00:00", "06:00", "12:00", "18:00", "24:00")

/** v2.62: Uhrzeit aus Minuten seit 0 Uhr, z. B. „07:00 Uhr“ (Deutsch) bzw. „07:00“ */
internal fun dayTimeText(minutes: Int): String {
    val m = minutes.coerceIn(0, 1440)
    return String.format(java.util.Locale.ROOT, "%02d:%02d", m / 60, m % 60) + if (I18n.effective == "de") " Uhr" else ""
}

@Composable
private fun LineChart(
    points: List<Pair<LocalDate, Double>>,
    modifier: Modifier,
    alertLines: List<Double> = emptyList(),
    xLabelsOverride: List<String>? = null,
) {
    val values = points.map { it.second }
    val alertLine = alertLines.minOrNull()
    val alertLineHi = alertLines.maxOrNull()
    // v2.38: Zielkurs eines Kursalarms als gestrichelte Linie; die Achse reicht bis dorthin
    val min = minOf(values.min(), alertLine ?: Double.MAX_VALUE)
    val max = maxOf(values.max(), alertLineHi ?: -Double.MAX_VALUE)
    val range = (max - min).takeIf { it > 0 } ?: (abs(max) * 0.01).takeIf { it > 0 } ?: 1.0
    // Kurse sind immer positiv: Achse nie unter 0 (z. B. kein „-4,987“)
    val lo = (min - range * 0.06).coerceAtLeast(0.0)
    val hi = max + range * 0.06
    // 4 Achsenwerte von oben nach unten
    val step = (hi - lo) / 3
    val yDecimals = ceil(-log10(step)).toInt().plus(1).coerceIn(0, 6)
    val yLabels = (3 downTo 0).map { Fmt.number(lo + step * it, yDecimals) }

    val first = points.first().first
    val last = points.last().first
    val spanDays = ChronoUnit.DAYS.between(first, last).coerceAtLeast(1)
    val xFmt = DateTimeFormatter.ofPattern(
        when {
            spanDays > 3 * 365 -> "yyyy"
            spanDays > 120 -> "MM.yy"
            else -> "dd.MM."
        }
    )
    // Bei sehr kurzen Zeiträumen (1T) nur Anfang und Ende, sonst doppelte Daten
    val xLabels = xLabelsOverride ?: if (spanDays < 3) listOf(first.format(xFmt), last.format(xFmt))
    else (0..3).map { i -> first.plusDays(spanDays * i / 3).format(xFmt) }

    // Achsenspalte nur so breit wie der längste Wert -> rechter Rand = linker Rand
    val axisMeasurer = androidx.compose.ui.text.rememberTextMeasurer()
    val axisStyle = androidx.compose.material3.LocalTextStyle.current.merge(androidx.compose.ui.text.TextStyle(fontSize = 10.sp, lineHeight = 14.sp))
    val axisDensity = androidx.compose.ui.platform.LocalDensity.current
    val axisWidth = with(axisDensity) {
        // v2.42: mit demselben Stil messen wie gezeichnet (vorher wurde die letzte Ziffer abgeschnitten)
        yLabels.maxOf { axisMeasurer.measure(it, axisStyle).size.width }.toDp() + 2.dp
    } + 6.dp + 2.dp
    val labelPad = 7.dp
    val gridColor = Color(0xFF2E2F33)
    val accent = AppColors.GreenLight
    // Finger auf dem Chart: x-Position (null = nicht berührt)
    var touchX by remember(points) { mutableStateOf<Float?>(null) }
    var chartWidth by remember { mutableStateOf(1f) }
    // v2.62: Tagesverlauf mit Uhrzeiten -> Punkte an ihrer Uhrzeit (0–24 Uhr), sonst gleichmäßig verteilt
    val dayMinutes = (points as? DayCurve)?.minutes
    fun xFrac(i: Int): Float =
        if (dayMinutes != null) dayMinutes[i] / 1440f else i / (values.size - 1).coerceAtLeast(1).toFloat()
    val touchIndex = touchX?.let { tx ->
        val f = tx / chartWidth.coerceAtLeast(1f)
        values.indices.minByOrNull { abs(xFrac(it) - f) } ?: 0
    }
    val valueDecimals = (yDecimals + 2).coerceIn(2, 8)

    Column(modifier) {
        Row(
            Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
            Canvas(
                Modifier
                    .fillMaxSize()
                    .onSizeChanged { chartWidth = it.width.toFloat() }
                    .semantics {
                        contentDescription = tr(S.HISTORY) + ": " + first.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) +
                            " " + Fmt.number(values.first(), valueDecimals) + " → " +
                            last.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) + " " + Fmt.number(values.last(), valueDecimals) +
                            ", " + tr(S.HIGH) + " " + Fmt.number(values.max(), valueDecimals) + ", " + tr(S.LOW) + " " + Fmt.number(values.min(), valueDecimals)
                    }
                    .pointerInput(points) {
                        // Gedrückt halten und wischen: Punkt fährt an der Linie entlang
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            touchX = down.position.x
                            down.consume()
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull() ?: break
                                if (!change.pressed) break
                                touchX = change.position.x
                                change.consume()
                            }
                            touchX = null
                        }
                    }
            ) {
                val pad = labelPad.toPx()
                val w = size.width
                val h = size.height - 2 * pad
                fun y(v: Double) = (pad + h - (v - lo) / (hi - lo) * h).toFloat()
                fun x(i: Int) = xFrac(i) * w

                // Gitter: waagerecht passend zu den Y-Werten, senkrecht passend zu den Daten
                for (i in 0..3) {
                    val gy = pad + h * i / 3f
                    drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
                }
                // v2.62: ein Tag mit Uhrzeiten -> senkrechte Linien alle 6 Stunden (passend zu 00/06/12/18/24)
                val cols = if (dayMinutes != null) 4 else 3
                for (i in 0..cols) {
                    val gx = w * i / cols.toFloat()
                    drawLine(gridColor, Offset(gx, pad), Offset(gx, pad + h), strokeWidth = 1f)
                }

                val line = Path()
                values.forEachIndexed { i, v ->
                    if (i == 0) line.moveTo(x(i), y(v)) else line.lineTo(x(i), y(v))
                }
                val fill = Path().apply {
                    addPath(line)
                    lineTo(x(values.lastIndex), pad + h)
                    lineTo(x(0), pad + h)
                    close()
                }
                drawPath(fill, Brush.verticalGradient(listOf(accent.copy(alpha = 0.35f), Color.Transparent)))
                alertLines.forEach { av ->
                    val ay = y(av)
                    drawLine(
                        AlertYellow, Offset(0f, ay), Offset(w, ay), strokeWidth = 3f,
                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
                    )
                    val label = axisMeasurer.measure(
                        tr(S.ALERT_AT).replace("%s", Fmt.number(av, valueDecimals)),
                        androidx.compose.ui.text.TextStyle(fontSize = 10.sp, color = AlertYellow, fontWeight = FontWeight.SemiBold)
                    )
                    val lx = (w - label.size.width - 8f).coerceAtLeast(0f)
                    // Beschriftung über der Linie, ganz oben darunter
                    val ly = if (ay - label.size.height - 6f >= 0f) ay - label.size.height - 6f else ay + 6f
                    drawRect(Color(0xCC1A1408), Offset(lx - 6f, ly - 2f), androidx.compose.ui.geometry.Size(label.size.width + 12f, label.size.height + 4f))
                    drawText(label, topLeft = Offset(lx, ly))
                }
                drawPath(line, accent, style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                val ti = touchIndex
                if (ti == null) {
                    drawCircle(Color.White, radius = 7f, center = Offset(x(values.lastIndex), y(values.last())))
                    drawCircle(accent, radius = 4.5f, center = Offset(x(values.lastIndex), y(values.last())))
                } else {
                    val px = x(ti)
                    val py = y(values[ti])
                    drawLine(
                        Color.White.copy(alpha = 0.55f), Offset(px, pad), Offset(px, pad + h),
                        strokeWidth = 2f,
                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                    )
                    drawCircle(accent.copy(alpha = 0.3f), radius = 18f, center = Offset(px, py))
                    drawCircle(Color.White, radius = 9f, center = Offset(px, py))
                    drawCircle(accent, radius = 6f, center = Offset(px, py))
                }
            }
            // Anzeige von Zeitpunkt und Kurs zum berührten Punkt
            touchIndex?.let { ti ->
                val (date, v) = points[ti]
                Text(
                    // v2.62: im Tagesverlauf die Uhrzeit statt des (immer gleichen) Datums
                    (dayMinutes?.let { dayTimeText(it[ti]) } ?: date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))) +
                        "  ·  " + Fmt.number(v, valueDecimals),
                    color = AppColors.OnRow, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AppColors.RowActive)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            }
            // Y-Achse rechts vom Chart
            Column(
                Modifier
                    .width(axisWidth)
                    .fillMaxHeight()
                    .padding(start = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.Start
            ) {
                yLabels.forEach {
                    Text(it, color = AppColors.TextGray, fontSize = 10.sp, maxLines = 1, lineHeight = 14.sp)
                }
            }
        }
        // X-Achse
        Row(
            Modifier
                .fillMaxWidth()
                .padding(end = axisWidth, top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            xLabels.forEach { Text(it, color = AppColors.TextGray, fontSize = 10.sp, maxLines = 1) }
        }
    }
}

/** Währungspaar im Chart wechseln: Von / Nach, ⇄ tauscht, Schnellwahl mit den eigenen Währungen */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun PairSheet(
    base: String,
    target: String,
    myCodes: List<String>,
    onDismiss: () -> Unit,
    onApply: (String, String) -> Unit,
) {
    var from by remember { mutableStateOf(base) }
    var to by remember { mutableStateOf(target) }
    var side by remember { mutableIntStateOf(1) }   // 0 = Von, 1 = Nach wird geändert
    var showAll by remember { mutableStateOf(false) }
    fun pick(code: String) {
        if (side == 0) {
            if (code == to) to = from
            from = code
            side = 1
        } else {
            if (code == from) from = to
            to = code
        }
    }
    if (showAll) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showAll = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            // v2.64: gleicher Stil wie die +-Seite (Kreise, Zahlen in den Reitern, „Fertig“), eine Währung
            PickerScreen(
                selected = listOf(if (side == 0) from else to),
                available = null,
                title = tr(S.CURRENCY_PAIR),
                onBack = { showAll = false },
                onPick = { },
                pinned = myCodes,
                onDone = { codes -> codes.firstOrNull()?.let { pick(it) }; showAll = false },
                singlePick = true,
            )
        }
    }
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = AppColors.RowActive,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp)
        ) {
            Text(tr(S.CURRENCY_PAIR), color = AppColors.OnRow, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                PairBox(tr(S.FROM), from, side == 0, Modifier.weight(1f)) { side = 0 }
                IconButton(onClick = { val f = from; from = to; to = f }) {
                    Icon(Icons.Filled.SwapHoriz, tr(S.SWAP), tint = AppColors.GreenLight)
                }
                PairBox(tr(S.PAIR_TO), to, side == 1, Modifier.weight(1f)) { side = 1 }
            }
            Spacer(Modifier.height(16.dp))
            Text(tr(S.MY_CURRENCIES), color = AppColors.TextGray, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                myCodes.forEach { code ->
                    val sel = code == (if (side == 0) from else to)
                    Text(
                        code, color = if (sel) AppColors.GreenLight else AppColors.OnRow,
                        fontSize = 14.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) AppColors.GreenDark else AppColors.RowDark)
                            .clickable { pick(code) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
                Text(
                    tr(S.ALL_CURRENCIES), color = AppColors.GreenLight, fontSize = 14.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, AppColors.GreenLight, RoundedCornerShape(8.dp))
                        .clickable { showAll = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { onApply(from, to) },
                enabled = from != to,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.GreenLight, contentColor = AppColors.OnAccent)
            ) {
                Text(tr(S.APPLY), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PairBox(label: String, code: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(AppColors.RowDark)
            .then(if (active) Modifier.border(1.5.dp, AppColors.GreenLight, RoundedCornerShape(10.dp)) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Text(label, color = AppColors.TextGray, fontSize = 11.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            CurrencyIcon(code, 18.sp)
            Spacer(Modifier.width(6.dp))
            Text(code, color = AppColors.OnRow, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Icon(Icons.Filled.ArrowDropDown, null, tint = AppColors.TextGray)
        }
    }
}


/**
 * v2.72: Beispiel im Hinweis „Ganze Werte ohne Komma“ passend zur gewählten Stellenzahl
 * ("3 statt 3,0000" bei 4 Stellen); bei 0 Stellen fällt das Beispiel in Klammern weg.
 */
private fun wholeNoCommaHint(decimals: Int): String {
    val text = tr(S.WHOLE_NO_COMMA_SUB)
    return if (decimals <= 0) text.replace(Regex("""\s*[(（][^()（）]*[)）]"""), "").trim()
    else text.replace(Regex("""3([.,])00(?!\d)""")) { "3" + it.groupValues[1] + "0".repeat(decimals) }
}
