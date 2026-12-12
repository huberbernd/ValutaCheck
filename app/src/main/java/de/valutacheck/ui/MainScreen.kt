package de.valutacheck.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.boundsInRoot
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.valutacheck.data.Currencies
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.stateDescription
import de.valutacheck.data.Expr
import de.valutacheck.data.Fmt
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    state: UiState,
    vm: ConverterViewModel,
    onSettings: () -> Unit,
    onAdd: () -> Unit,
    onPick: (Int) -> Unit,
    onChart: (String) -> Unit,
) {
    // Barrierefreiheit: System-Schriftgröße wird übernommen, im Rechner (feste Zeilen/Tasten)
    // aber bei 130 % begrenzt, damit nichts abgeschnitten wird. Eigene Textgröße: Einstellungen.
    val dens = androidx.compose.ui.platform.LocalDensity.current
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalDensity provides
            androidx.compose.ui.unit.Density(dens.density, dens.fontScale.coerceAtMost(1.3f))
    ) {
    // Animationszustand des Tastenfelds: Zeilenhöhe der Liste wird nur bei voll geöffnetem,
    // ruhendem Tastenfeld neu bestimmt -> beim Auf- und Zuklappen wackelt die Liste nicht.
    val keypadAnim = androidx.compose.runtime.remember {
        androidx.compose.animation.core.MutableTransitionState(state.keypadVisible)
    }
    // v2.18: Langer Druck auf eine Zeile hebt sie sofort an, ziehen verschiebt sie (kein Sortier-Modus mehr)
    var dragCode by remember { mutableStateOf<String?>(null) }
    // v2.37: Beim Ziehen verschwindet das Tastenfeld, unten erscheint der Papierkorb. Nach dem
    // Loslassen kommt das Tastenfeld mit kurzer Verzögerung zurück.
    var keypadHold by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(dragCode) {
        if (dragCode != null) keypadHold = true
        else if (keypadHold) {
            kotlinx.coroutines.delay(250)
            keypadHold = false
        }
    }
    // v2.43: ohne Währung kein Tastenfeld
    keypadAnim.targetState = state.keypadVisible && !keypadHold && state.selected.isNotEmpty()
    // Papierkorb nur, solange mehr als 2 Währungen da sind (mindestens 2 bleiben)
    val trashShown = dragCode != null && state.selected.isNotEmpty()
    var overTrash by remember { mutableStateOf(false) }
    var listOrigin by remember { mutableStateOf(Offset.Zero) }
    var trashRect by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    // v2.19: Fingerposition (Listen-Koordinaten) und Griffpunkt innerhalb der Zeile. Die Zeile wird
    // aus der echten Listenposition an den Finger gesetzt -> sie bleibt auch beim Auto-Rollen am Finger.
    var fingerY by remember { mutableStateOf(0f) }
    var grabY by remember { mutableStateOf(Float.NaN) }
    val dragCodeState = androidx.compose.runtime.rememberUpdatedState(dragCode)
    val haptic = LocalHapticFeedback.current
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    Column(
        Modifier
            .fillMaxSize()
            .background(AppColors.Bg)
    ) {
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            HeaderBackground(
                header = state.header,
                version = state.headerVersion,
                alpha = state.headerAlpha,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
            )
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                // v2.15: 9 dp Abstand oben (gewonnen durch das niedrigere Tastenfeld) –
                // Zahnrad, Schnellwahl und Liste rücken tiefer und sind leichter erreichbar
                Spacer(Modifier.height(9.dp))
                TopBar(onSettings = onSettings, onAdd = onAdd)
                // v2.43: leere Liste -> Schnellwahl blass
                Box(Modifier.alpha(if (state.selected.isEmpty()) 0.35f else 1f)) {
                    QuickButtons(
                        values = state.quickValues,
                        bgAlpha = state.quickAlpha,
                        textScale = state.textScale,
                        onTap = { i -> vm.applyQuick(i) },
                        onSave = { i, v -> vm.setQuick(i, v) },
                    )
                }
                // v2.32: Abstände je 4 dp kleiner, dafür ist die Zeile 48 dp hoch (Tippfläche),
                // die sichtbaren Blasen bleiben 40 dp – optisch alles wie vorher
                Spacer(Modifier.height(2.dp))
                // v2.18: Kurs-Blase und Gebühr-Blase zusammen mittig (gleicher Abstand zu beiden
                // Bildschirmrändern), beide 40 dp hoch
                Row(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .fillMaxWidth(0.94f)
                        .height(48.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    UpdatedLine(state, vm, Modifier.weight(1f, fill = false))
                    FeeBadge(state, vm)
                }
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier
                        // genauso breit wie das Tastenfeld darunter (90 %, mittig)
                        .align(Alignment.CenterHorizontally)
                        .weight(1f)
                        .fillMaxWidth(0.90f)
                        .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                        .background(AppColors.RowDark)
                ) {
                  // v2.31: Herunterziehen aktualisiert weiter, aber es erscheint kein eigener Kreis mehr –
                  // nur der Pfeil in der Blase dreht sich. pullKick wechselt kurz auf true und zurück,
                  // damit der Zieh-Zustand nach dem Loslassen sicher wieder auf 0 geht (v2.30 blieb hängen).
                  val pullState = androidx.compose.material3.pulltorefresh.rememberPullToRefreshState()
                  var pullKick by remember { mutableStateOf(false) }
                  androidx.compose.runtime.LaunchedEffect(pullKick) {
                      if (pullKick) {
                          kotlinx.coroutines.delay(150)
                          pullKick = false
                      }
                  }
                  PullToRefreshBox(
                    isRefreshing = pullKick,
                    onRefresh = { pullKick = true; vm.refresh() },
                    modifier = Modifier.fillMaxSize(),
                    state = pullState,
                    indicator = {}
                  ) {
                  BoxWithConstraints(Modifier.fillMaxSize()) {
                    // Immer 5 Währungen gleichzeitig sichtbar – Zeilenhöhe wird mit sichtbarem
                    // Tastenfeld bestimmt und bleibt beim Zuklappen gleich (kein Auseinanderziehen)
                    var stableRow by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(0f) }
                    val computed = (maxHeight / 5).coerceIn(48.dp, 78.dp)
                    val keypadSettled = keypadAnim.isIdle && keypadAnim.currentState
                    if (keypadSettled && computed.value != stableRow) {
                        androidx.compose.runtime.SideEffect { stableRow = computed.value }
                    }
                    val baseRow = when {
                        stableRow > 0f -> stableRow.dp
                        keypadSettled -> computed
                        else -> 64.dp
                    }
                    // Größere Schrift -> Zeile wächst mit (dann sind entsprechend weniger Zeilen sichtbar)
                    val rowHeight = if (state.textScale > 1f) baseRow * state.textScale else baseRow
                    val hPx = with(androidx.compose.ui.platform.LocalDensity.current) { rowHeight.toPx() }
                    // v2.19: Platzwechsel anhand der echten Zeilenpositionen. Nach einem Wechsel erst die
                    // nächste Messung abwarten (sonst doppelte Sprünge mit veralteten Positionen).
                    val lastMoveLayout = remember { arrayOfNulls<Any>(1) }
                    fun checkSwap() {
                        val code = dragCodeState.value ?: return
                        val info = listState.layoutInfo
                        if (info === lastMoveLayout[0] || grabY.isNaN()) return
                        val items = info.visibleItemsInfo
                        val me = items.firstOrNull { it.key == code } ?: return
                        val center = fingerY - grabY + me.size / 2f
                        val list = vm.state.value.selected
                        val idx = list.indexOf(code)
                        if (idx < 0) return
                        val next = items.firstOrNull { it.index == idx + 1 }
                        val prev = items.firstOrNull { it.index == idx - 1 }
                        val target = when {
                            next != null && center > next.offset + next.size / 2f -> idx + 1
                            prev != null && center < prev.offset + prev.size / 2f -> idx - 1
                            else -> return
                        }
                        // LazyColumn hält sonst die oberste sichtbare Zeile per Schlüssel fest und
                        // springt mit, wenn genau diese verschoben wird -> Position per Index halten
                        val first = listState.firstVisibleItemIndex
                        val firstOff = listState.firstVisibleItemScrollOffset
                        vm.moveTo(idx, target)
                        if (idx == first || target == first) listState.requestScrollToItem(first, firstOff)
                        lastMoveLayout[0] = info
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    // v2.19: Auto-Rollen am oberen/unteren Listenrand, je näher am Rand desto schneller
                    androidx.compose.runtime.LaunchedEffect(dragCode) {
                        if (dragCode == null) return@LaunchedEffect
                        val edge = hPx * 0.9f
                        val maxStep = hPx * 0.12f
                        while (dragCodeState.value != null) {
                            androidx.compose.runtime.withFrameNanos { }
                            val vhAll = listState.layoutInfo.viewportSize.height.toFloat()
                            if (vhAll <= 0f || grabY.isNaN()) continue
                            // v2.37: unterhalb der Liste liegt der Papierkorb -> dort nicht rollen
                            val vh = vhAll - listState.layoutInfo.afterContentPadding
                            val f = when {
                                overTrash || fingerY > vh -> 0f
                                fingerY > vh - edge -> ((fingerY - (vh - edge)) / edge).coerceAtMost(1f)
                                fingerY < edge -> -((edge - fingerY) / edge).coerceAtMost(1f)
                                else -> 0f
                            }
                            if (f != 0f) {
                                listState.scrollBy(maxStep * f * kotlin.math.abs(f).coerceAtLeast(0.25f))
                                checkSwap()
                            }
                        }
                    }
                    // v2.37: Papierkorb unter der Liste (liegt hinter den Zeilen, die gezogene Zeile bleibt sichtbar)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = trashShown,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 28.dp),
                        enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.scaleIn(initialScale = 0.6f),
                        exit = androidx.compose.animation.fadeOut(),
                    ) {
                        TrashTarget(
                            hot = overTrash,
                            modifier = Modifier.onGloballyPositioned { trashRect = it.boundsInRoot() }
                        )
                    }
                    LazyColumn(
                        Modifier
                            .fillMaxSize()
                            .onGloballyPositioned { listOrigin = it.positionInRoot() }
                            // Ziehen nach langem Druck: Bewegungen schon im ersten Durchlauf abgreifen,
                            // damit weder die Liste scrollt noch Wischen/Seitenwechsel startet
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                                    fingerY = down.position.y
                                    while (true) {
                                        val ev = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                                        val ch = ev.changes.firstOrNull() ?: break
                                        val code = dragCodeState.value
                                        if (!ch.pressed) {
                                            if (code != null) {
                                                // v2.37: über dem Papierkorb losgelassen -> entfernen (ohne Rückgängig)
                                                val idx = vm.state.value.selected.indexOf(code)
                                                if (overTrash && idx >= 0) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    vm.removeCurrency(idx, undo = false)
                                                }
                                                dragCode = null; grabY = Float.NaN; overTrash = false; ch.consume()
                                            }
                                            break
                                        }
                                        fingerY = ch.position.y
                                        if (code != null) {
                                            ch.consume()
                                            if (grabY.isNaN()) {
                                                val me = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == code }
                                                grabY = fingerY - (me?.offset ?: 0)
                                            }
                                            val r = trashRect
                                            val hot = r != null && vm.state.value.selected.isNotEmpty() &&
                                                r.inflate(24f).contains(listOrigin + ch.position)
                                            if (hot != overTrash) {
                                                overTrash = hot
                                                if (hot) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            if (!hot) checkSwap()
                                        }
                                    }
                                    if (dragCodeState.value != null) { dragCode = null; grabY = Float.NaN }
                                    overTrash = false
                                }
                            },
                        state = listState,
                        userScrollEnabled = dragCode == null,
                        // Platz für den Papierkorb, mit Abstand zur letzten Währung
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = if (trashShown) 150.dp else 0.dp)
                    ) {
                        itemsIndexed(state.selected, key = { _, code -> code }) { i, code ->
                            val dragging = dragCode == code
                            val active = i == state.activeIndex
                            val text = if (active) {
                                Fmt.input(state.input)
                            } else {
                                state.displayValueFor(i)?.let { Fmt.number(it, state.decimals, fixed = true, wholeNoComma = state.wholeNoComma) } ?: "—"
                            }
                            Box(
                                Modifier
                                    .zIndex(if (dragging) 1f else 0f)
                                    .graphicsLayer {
                                        translationY = if (dragging && !grabY.isNaN()) {
                                            val me = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == code }
                                            if (me != null) fingerY - grabY - me.offset else 0f
                                        } else 0f
                                        val sc = if (dragging) 1.03f else 1f
                                        scaleX = sc; scaleY = sc
                                        shadowElevation = if (dragging) 16f else 0f
                                    }
                            ) {
                            CurrencyRow(
                                code = code,
                                rowHeight = rowHeight,
                                valueText = text,
                                placeholder = if (active) Fmt.inputPlaceholder(state.input, state.decimals, state.wholeNoComma) else "",
                                scale = state.textScale,
                                active = active,
                                afterFee = state.afterFeeFor(i)?.let {
                                    tr(S.AFTER_FEE).replace("%s", Fmt.number(it, state.decimals, fixed = true, wholeNoComma = state.wholeNoComma))
                                },
                                // v2.42: Kurs ungeprüft (Plausibilitätsprüfung) -> orange Zeile statt „nach Gebühr“
                                warn = state.snapshot?.unchecked?.get(code)?.let { d ->
                                    "⚠ " + tr(S.RATE_UNCHECKED).replace("%s", rateDateShort(d) ?: d)
                                },
                                onClick = { vm.selectRow(i) },
                                onPick = { onPick(i) },
                                onChart = { onChart(code) },
                                // Tastenfeld bleibt sichtbar, Zeile hängt sofort am Finger
                                // v2.39: Griffpunkt sofort beim langen Druck festhalten. Vorher erst bei der ersten
                                // Bewegung – war das Tastenfeld da schon weg und die Liste nachgerutscht, lag die
                                // Zeile danach dauerhaft unter dem Finger versetzt.
                                onLongPress = {
                                    val me = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == code }
                                    grabY = if (me != null) fingerY - me.offset else Float.NaN
                                    dragCode = code
                                },
                                lifted = dragging,
                                overTrash = dragging && overTrash,
                                position = i + 1,
                                count = state.selected.size,
                                // v2.41: TalkBack-Aktionen statt Ziehen (Sortieren, Entfernen, Kursverlauf)
                                a11yActions = rowA11yActions(i, state.selected.size, vm, onChart = if (active) null else ({ onChart(code) })),
                            )
                            }
                        }
                        // v2.42: Nur noch eine Währung -> Feld zum Hinzufügen unter der Zeile
                        // v2.43: leere Liste -> nur dieses Feld (ohne Hinweistext), etwas tiefer
                        if (state.selected.size <= 1 && dragCode == null) {
                            item(key = "add_hint") {
                                Column {
                                    if (state.selected.isEmpty()) Spacer(Modifier.height(48.dp))
                                    AddCurrencyHint(onAdd)
                                }
                            }
                        }
                    }
                  }
                  }
                  UndoBar(state, vm, Modifier.align(Alignment.BottomCenter))
                }
            }
        }

        AnimatedVisibility(
            visibleState = keypadAnim,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            Keypad(state = state, vm = vm)
        }
        // Abstand zur Navigationsleiste steht immer fest unter dem Tastenfeld. Vorher kam er beim
        // Zuklappen sofort dazu und schob das Tastenfeld kurz nach oben, bevor es schloss.
        Spacer(Modifier.navigationBarsPadding())
    }
    }
}

/** v2.37: Papierkorb unter der Liste (v2.48: 10 % größer); [hot] = Zeile liegt darüber (rot, etwas größer) */
@Composable
private fun TrashTarget(hot: Boolean, modifier: Modifier = Modifier) {
    val red = Color(0xFFFF6B6B)
    val size = androidx.compose.animation.core.animateDpAsState(if (hot) 92.dp else 79.dp, label = "trash").value
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(if (hot) red.copy(alpha = 0.18f) else Color(0xFF141414))
            .border(2.dp, if (hot) red else Color(0xFF2E2E2E), CircleShape)
            .semantics { contentDescription = tr(S.REMOVE) },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Filled.Delete, null,
            tint = if (hot) red else Color(0xFF9A9A9E),
            modifier = Modifier.size(if (hot) 44.dp else 37.dp)
        )
    }
}

private val shadowStyle = TextStyle(
    shadow = Shadow(color = Color(0x99000000), offset = Offset(1f, 2f), blurRadius = 6f)
)

@Composable
private fun TopBar(onSettings: () -> Unit, onAdd: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onSettings) {
            Icon(Icons.Outlined.Settings, tr(S.SETTINGS), tint = Color.White, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onAdd) {
            Icon(Icons.Filled.Add, tr(S.ADD_CURRENCY), tint = Color.White, modifier = Modifier.size(36.dp))
        }
    }
}

/** Kurs-Blase: „Kurse vom 08.12.“ / darunter „vor 3 Min. geprüft“ – ganz antippbar (aktualisieren) */
@Composable
private fun UpdatedLine(state: UiState, vm: ConverterViewModel, modifier: Modifier = Modifier) {
    val snap = state.snapshot
    // relative Zeitangabe regelmäßig neu berechnen
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    androidx.compose.runtime.LaunchedEffect(snap?.fetchedAt) {
        while (true) {
            now = System.currentTimeMillis()
            kotlinx.coroutines.delay(30_000)
        }
    }
    val (bold, rest) = when {
        snap != null -> {
            val date = rateDateShort(snap.dataDate) ?: java.time.Instant.ofEpochMilli(snap.fetchedAt).atZone(java.time.ZoneId.systemDefault()).format(Dates.dayMonth)
            // v2.27: Datum gilt nur für die Währungen (Notenbank); Krypto kommt live
            val hasCrypto = state.selected.any { Currencies.isCrypto(it) }
            tr(S.RATES_FROM).replace("%s", date) to
                if (hasCrypto) tr(S.CRYPTO_LIVE) + " · " + agoShort(now - snap.fetchedAt)
                else checkedAgo(now - snap.fetchedAt)
        }
        state.loading -> tr(S.LOADING) to ""
        else -> tr(S.NO_RATES) to ""
    }
    val tapSrc = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Row(
        modifier
            .fillMaxHeight()
            // v2.32: Tippfläche 48 dp (ganze Zeile), sichtbare Blase 40 dp
            .clickable(interactionSource = tapSrc, indication = null, onClickLabel = tr(S.REFRESH)) { vm.refresh() }
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = state.quickAlpha)) // v2.31: folgt der Button-Deckkraft
            .indication(tapSrc, androidx.compose.foundation.LocalIndication.current)
            .padding(start = 7.dp, end = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // v2.24: Pfeil 4 dp größer (28 statt 24 dp)
        Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
            // v2.28: der Pfeil selbst dreht sich während des Ladens
            val spin = remember { androidx.compose.animation.core.Animatable(0f) }
            androidx.compose.runtime.LaunchedEffect(state.loading) {
                if (state.loading) {
                    while (true) {
                        spin.animateTo(spin.value + 360f, androidx.compose.animation.core.tween(800, easing = androidx.compose.animation.core.LinearEasing))
                    }
                } else if (spin.value % 360f != 0f) {
                    // Drehung sauber zu Ende bringen
                    spin.animateTo(spin.value + (360f - spin.value % 360f), androidx.compose.animation.core.tween(300))
                    spin.snapTo(0f)
                }
            }
            Icon(
                ThinRefreshIcon, null, tint = Color.White,
                modifier = Modifier.size(28.dp).graphicsLayer { rotationZ = spin.value }
            )
        }
        Spacer(Modifier.width(6.dp))
        Column(verticalArrangement = Arrangement.Center) {
            Text(
                bold, color = Color.White, fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            if (rest.isNotEmpty()) {
                Text(
                    rest, color = Color.White.copy(alpha = 0.85f), fontSize = 9.5.sp, lineHeight = 11.sp,
                    maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Kursdatum der Quelle als „08.12.“; null, wenn nicht lesbar */
private fun rateDateShort(raw: String): String? = runCatching {
    java.time.LocalDate.parse(de.valutacheck.data.normalizeDate(raw).take(10))
        .format(Dates.dayMonth)
}.getOrNull()

/** Kurzform ohne „geprüft“: „gerade eben“ / „vor 3 Min.“ / „vor 2 Std.“ / „vor 3 Tg.“ */
internal fun agoShort(ms: Long): String {
    val min = (ms / 60_000L).coerceAtLeast(0L)
    return when {
        min < 1 -> tr(S.AGO_NOW)
        min < 60 -> tr(S.AGO_MIN).replace("%d", min.toString())
        min < 60 * 24 -> tr(S.AGO_HOURS).replace("%d", (min / 60).toString())
        else -> tr(S.AGO_DAYS).replace("%d", (min / (60 * 24)).toString())
    }
}

/** „gerade geprüft“ / „vor 3 Min. geprüft“ / „vor 2 Std. geprüft“ / „vor 3 Tagen geprüft“ */
private fun checkedAgo(ms: Long): String {
    val min = (ms / 60_000L).coerceAtLeast(0L)
    return when {
        min < 1 -> tr(S.CHECKED_NOW)
        min < 60 -> tr(S.CHECKED_MIN).replace("%d", min.toString())
        min < 60 * 24 -> tr(S.CHECKED_HOURS).replace("%d", (min / 60).toString())
        else -> tr(S.CHECKED_DAYS).replace("%d", (min / (60 * 24)).toString())
    }
}

/** Gebühr-Schild: antippen öffnet ein kleines Menü mit − / + und festen Werten */
@Composable
private fun FeeBadge(state: UiState, vm: ConverterViewModel) {
    var open by remember { mutableStateOf(false) }
    val on = state.effectiveFee > 0f
    // gleich hoch wie die Kurs-Blase (Höhe kommt von der umgebenden Zeile)
    val tapSrc = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Box(Modifier.fillMaxHeight()) {
        Box(
            Modifier
                .fillMaxHeight()
                // v2.32: Tippfläche 48 dp, sichtbare Blase 40 dp
                .clickable(interactionSource = tapSrc, indication = null, onClickLabel = tr(S.FEE)) { open = true }
                .padding(vertical = 4.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (on) AppColors.GreenLight else Color.Black.copy(alpha = state.quickAlpha)) // v2.31
                .indication(tapSrc, androidx.compose.foundation.LocalIndication.current)
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            // Beide Texte (an/aus) liegen übereinander, der unsichtbare hält die Breite fest
            val onText = "−" + Fmt.number(state.feePercent.toDouble().coerceAtLeast(0.1), 1) + " % " + tr(S.FEE_SHORT) + " ▾"
            val offText = tr(S.FEE_OFF) + " ▾"
            for ((txt, visible) in listOf(onText to on, offText to !on)) {
                Text(
                    txt,
                    color = if (on) AppColors.OnAccent else Color.White.copy(alpha = 0.85f),
                    fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false,
                    modifier = Modifier.alpha(if (visible) 1f else 0f)
                )
            }
        }
        if (open) {
            // v2.44: Hintergrund abdunkeln wie beim Ändern eines Schnellwahl-Knopfs (Dialog)
            androidx.compose.ui.window.Popup(
                popupPositionProvider = FullScreenProvider,
                properties = androidx.compose.ui.window.PopupProperties(focusable = false, clippingEnabled = false)
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.6f))
                )
            }
            // Menü waagerecht mittig zum Bildschirm, direkt unter der Blase
            androidx.compose.ui.window.Popup(
                popupPositionProvider = CenteredBelowProvider,
                onDismissRequest = { open = false },
                properties = androidx.compose.ui.window.PopupProperties(focusable = true)
            ) {
                Box(
                    Modifier
                        .shadow(8.dp, RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(vertical = 8.dp)
                ) {
                    FeeMenu(state, vm, onDone = { open = false })
                }
            }
        }
    }
}

@Composable
private fun FeeMenu(state: UiState, vm: ConverterViewModel, onDone: () -> Unit) {
    val fee = state.effectiveFee
    Column(
        Modifier.width(320.dp).padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // „Gebühr  1,5 %“ mittig
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr(S.FEE), color = AppColors.OnBg, fontSize = 15.sp)
            Spacer(Modifier.width(10.dp))
            Text(
                if (fee <= 0f) "0 %" else Fmt.number(fee.toDouble(), 1) + " %",
                color = AppColors.GreenLight, fontSize = 22.sp, fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(10.dp))
        // − [0 · 1 · 1,5 · 2 · 3 %] +
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FeeStep("−") { vm.setFee(fee - 0.1f) }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(0f, 1f, 1.5f, 2f, 3f).forEach { p ->
                val sel = kotlin.math.abs(fee - p) < 0.05f
                Text(
                    Fmt.number(p.toDouble(), 1) + " %",
                    color = if (sel) AppColors.GreenLight else AppColors.OnBg,
                    fontSize = 12.sp, maxLines = 1, softWrap = false, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (sel) AppColors.GreenDark else Color(0x22FFFFFF))
                        .then(if (sel) Modifier.border(1.5.dp, AppColors.GreenLight, RoundedCornerShape(8.dp)) else Modifier)
                        .clickable { if (p == 0f) vm.setFeeOn(false) else vm.setFee(p) }
                        .padding(vertical = 8.dp)
                )
            }
            }
            FeeStep("+") { vm.setFee(fee + 0.1f) }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            tr(S.FEE_STEP_HINT), color = AppColors.TextGray, fontSize = 11.5.sp,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
        )
        // v2.44: „Fertig“ im Stil der Währungsauswahl
        Spacer(Modifier.height(12.dp))
        androidx.compose.material3.Button(
            onClick = onDone,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(14.dp),
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                containerColor = AppColors.GreenLight,
                contentColor = AppColors.OnAccent,
            )
        ) {
            Text(tr(S.DONE), fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(4.dp))
    }
}

/** v2.44: Popup über den ganzen Bildschirm (für die Abdunklung hinter dem Gebühr-Menü) */
private object FullScreenProvider : androidx.compose.ui.window.PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: androidx.compose.ui.unit.IntRect,
        windowSize: androidx.compose.ui.unit.IntSize,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection,
        popupContentSize: androidx.compose.ui.unit.IntSize,
    ): androidx.compose.ui.unit.IntOffset = androidx.compose.ui.unit.IntOffset.Zero
}

@Composable
private fun FeeStep(label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Color(0x22FFFFFF))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = AppColors.GreenLight, fontSize = 24.sp)
    }
}

/** „GBP entfernt · RÜCKGÄNGIG“ – 5 Sekunden sichtbar, mit ablaufendem Balken */
@Composable
private fun UndoBar(state: UiState, vm: ConverterViewModel, modifier: Modifier) {
    val removed = state.lastRemoved
    val progress = remember { androidx.compose.animation.core.Animatable(1f) }
    androidx.compose.runtime.LaunchedEffect(removed) {
        if (removed != null) {
            progress.snapTo(1f)
            progress.animateTo(
                0f, androidx.compose.animation.core.tween(5000, easing = androidx.compose.animation.core.LinearEasing)
            )
            vm.clearUndo()
        }
    }
    AnimatedVisibility(
        visible = removed != null, modifier = modifier,
        enter = androidx.compose.animation.fadeIn(), exit = androidx.compose.animation.fadeOut()
    ) {
        val code = removed?.first ?: ""
        Box(
            Modifier
                .padding(10.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF2E2F33))
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(tr(S.REMOVED).replace("%s", code), color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
                TextButton(onClick = { vm.undoRemove() }) {
                    Text(tr(S.UNDO).uppercase(I18n.locale), color = AppColors.GreenLight, fontWeight = FontWeight.Bold)
                }
            }
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(progress.value)
                    .height(3.dp)
                    .background(AppColors.GreenLight)
            )
        }
    }
}

/**
 * v2.41: Sortieren und Entfernen ohne Ziehen – im TalkBack-Menü der Zeile (Wischen nach oben/unten bzw. Aktionen).
 * Sichtbar ändert sich nichts.
 */
private fun rowA11yActions(i: Int, size: Int, vm: ConverterViewModel, onChart: (() -> Unit)?): List<CustomAccessibilityAction> {
    val list = mutableListOf<CustomAccessibilityAction>()
    if (i > 0) {
        list += CustomAccessibilityAction(tr(S.MOVE_UP)) { vm.moveTo(i, i - 1); true }
    }
    if (i < size - 1) {
        list += CustomAccessibilityAction(tr(S.MOVE_DOWN)) { vm.moveTo(i, i + 1); true }
    }
    if (i > 1) {
        list += CustomAccessibilityAction(tr(S.MOVE_TOP)) { vm.moveTo(i, 0); true }
    }
    if (size >= 1) {
        list += CustomAccessibilityAction(tr(S.REMOVE)) { vm.removeCurrency(i, undo = false); true }
    }
    if (onChart != null) list += CustomAccessibilityAction(tr(S.HISTORY)) { onChart(); true }
    return list
}

/** v2.42: gestricheltes Feld „+ Währung hinzufügen“, wenn nur eine Währung in der Liste ist */
@Composable
private fun AddCurrencyHint(onAdd: () -> Unit) {
    val accent = AppColors.GreenLight
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .height(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .drawBehind {
                drawRoundRect(
                    color = accent,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(12.dp.toPx()),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))
                    )
                )
            }
            .clickable(onClick = onAdd),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Add, null, tint = accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
            Text(tr(S.ADD_CURRENCY), color = accent, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CurrencyRow(
    code: String,
    rowHeight: Dp,
    valueText: String,
    /** Blasse Platzhalter-Nachkommastellen hinter dem Wert (nur aktive Zeile) */
    placeholder: String = "",
    scale: Float,
    active: Boolean,
    /** Kleine zweite Zeile „≈ 106,93 nach Gebühr“; null = keine */
    afterFee: String? = null,
    /** v2.42: Warnung „Kurs ungeprüft“ (orange, ersetzt die Gebühr-Zeile) */
    warn: String? = null,
    onClick: () -> Unit,
    onPick: () -> Unit,
    onChart: () -> Unit,
    onLongPress: () -> Unit,
    /** Zeile wird gerade gezogen (hervorgehoben) */
    lifted: Boolean = false,
    /** v2.37: gezogene Zeile liegt über dem Papierkorb (rot umrandet) */
    overTrash: Boolean = false,
    /** v2.41: Position für TalkBack („Position 3 von 7“) */
    position: Int = 0,
    count: Int = 0,
    /** v2.41: TalkBack-Aktionen (Nach oben, Nach unten, An den Anfang, Entfernen, Kursverlauf) */
    a11yActions: List<CustomAccessibilityAction> = emptyList(),
) {
    val haptic = LocalHapticFeedback.current
    // v2.37: Kein Wischen mehr auf der Zeile. Wischen nach rechts/links geht an den Bildschirm-Wechsel
    // (Einstellungen/Chart); entfernt wird über langes Drücken und Ziehen auf den Papierkorb.
    Box(
        Modifier
            .fillMaxWidth()
            .height(rowHeight)
    ) {
        Box(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxSize()
                .background(if (lifted) AppColors.GreenDark else if (active) AppColors.RowActive else AppColors.RowDark)
                .then(if (overTrash) Modifier.border(2.dp, Color(0xFFFF6B6B)) else Modifier)
                .combinedClickable(onClick = onClick, onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongPress()
                })
                .semantics {
                    // TalkBack: „EUR, 100,00“ + Auswahlstatus
                    contentDescription = Currencies.displayName(code, I18n.locale) + ", " + valueText +
                        (warn?.let { ", $it" } ?: afterFee?.let { ", $it" } ?: "")
                    selected = active
                    if (count > 0) {
                        stateDescription = tr(S.POSITION).replace("%1", position.toString()).replace("%2", count.toString())
                    }
                    if (a11yActions.isNotEmpty()) customActions = a11yActions
                }
                .padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onPick)
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CurrencyIcon(code, 30.sp * scale)
                Spacer(Modifier.width(12.dp))
                Text(code, color = AppColors.RowText, fontSize = 22.sp * scale, fontWeight = FontWeight.Bold)
                Icon(Icons.Filled.ArrowDropDown, tr(S.CHANGE_CURRENCY), tint = AppColors.TextGray)
            }
            Spacer(Modifier.width(6.dp))
            val size = when {
                valueText.length + placeholder.length > 18 -> 16.sp
                valueText.length + placeholder.length > 14 -> 19.sp
                else -> 23.sp
            } * scale
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text(
                    androidx.compose.ui.text.buildAnnotatedString {
                        append(valueText)
                        if (placeholder.isNotEmpty()) {
                            pushStyle(androidx.compose.ui.text.SpanStyle(color = AppColors.RowText.copy(alpha = 0.20f)))
                            append(placeholder)
                            pop()
                        }
                    },
                    color = AppColors.RowText,
                    fontSize = size,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                    maxLines = 1
                )
                if (warn != null) {
                    Text(
                        warn, color = Color(0xFFF2A33A), fontSize = 11.sp * scale.coerceAtMost(1f),
                        textAlign = TextAlign.End, maxLines = 1,
                        lineHeight = 12.sp
                    )
                } else if (afterFee != null) {
                    Text(
                        afterFee, color = AppColors.TextGray, fontSize = 11.sp * scale.coerceAtMost(1f),
                        textAlign = TextAlign.End, maxLines = 1,
                        lineHeight = 12.sp
                    )
                }
            }
            if (active) {
                Spacer(Modifier.width(48.dp))
            } else {
                IconButton(onClick = onChart) {
                    Icon(Icons.AutoMirrored.Filled.TrendingUp, tr(S.HISTORY), tint = AppColors.TextGray)
                }
            }
        }
        if (active) {
            Box(
                Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(AppColors.GreenLight)
            )
        }
        }
    }
}

// ---------------- Tastatur ----------------

@Composable
private fun Keypad(state: UiState, vm: ConverterViewModel) {
    val haptic = LocalHapticFeedback.current
    fun tap(action: () -> Unit): () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        action()
    }
    val calc = state.calcMode

    Column(
        Modifier
            .fillMaxWidth()
            .background(AppColors.Bg)
            .padding(top = 8.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 90 % Breite = je 5 % Abstand links und rechts
        Column(
            Modifier
                .fillMaxWidth(0.90f)
                .height(291.dp)   // v2.14: 3 % niedriger (vorher 300 dp)
                .clip(RoundedCornerShape(14.dp))
                .background(AppColors.KeyDivider),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            KeyRow {
                DigitKey("7", tap { vm.digit('7') })
                DigitKey("8", tap { vm.digit('8') })
                DigitKey("9", tap { vm.digit('9') })
                if (calc) OpKey("÷", tap { vm.operator(Expr.DIV) })
                Key(AppColors.GreenDark, tap(vm::backspace), onLongClick = tap(vm::clear)) {
                    Icon(Icons.Filled.Backspace, tr(S.DELETE), tint = Color.White, modifier = Modifier.size(34.dp))
                }
            }
            KeyRow {
                DigitKey("4", tap { vm.digit('4') })
                DigitKey("5", tap { vm.digit('5') })
                DigitKey("6", tap { vm.digit('6') })
                if (calc) OpKey("×", tap { vm.operator(Expr.TIMES) })
                Key(AppColors.GreenDark, tap(vm::clear)) {
                    Text("C", color = Color.White, fontSize = 40.sp)
                }
            }
            KeyRow {
                DigitKey("1", tap { vm.digit('1') })
                DigitKey("2", tap { vm.digit('2') })
                DigitKey("3", tap { vm.digit('3') })
                if (calc) OpKey("−", tap { vm.operator(Expr.MINUS) })
                // Gebühr an/aus (früher: Aktualisieren – das geht über die Kurs-Zeile und Ziehen nach unten)
                val feeOn = state.effectiveFee > 0f
                Key(AppColors.GreenDark, tap(vm::toggleFee)) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.semantics { contentDescription = tr(S.FEE_TOGGLE) }
                    ) {
                        Text(
                            "%", fontSize = 32.sp, lineHeight = 34.sp,
                            color = if (feeOn) Color.White else Color.White.copy(alpha = 0.45f),
                            textDecoration = if (feeOn) null else androidx.compose.ui.text.style.TextDecoration.LineThrough
                        )
                        Text(
                            if (feeOn) tr(S.FEE_ON_SHORT) else tr(S.FEE_OFF_SHORT),
                            fontSize = 9.sp, lineHeight = 10.sp, fontWeight = FontWeight.Bold,
                            color = if (feeOn) Color.White else Color.White.copy(alpha = 0.45f)
                        )
                    }
                }
            }
            KeyRow {
                DigitKey(Fmt.decimalSep.toString(), tap(vm::dot))
                DigitKey("0", tap { vm.digit('0') })
                Key(AppColors.KeyBg, tap(vm::hideKeypad)) {
                    Icon(
                        Icons.Filled.KeyboardArrowDown, tr(S.HIDE_KEYPAD),
                        tint = AppColors.KeyText, modifier = Modifier.size(44.dp)
                    )
                }
                if (calc) OpKey("+", tap { vm.operator(Expr.PLUS) })
                Key(AppColors.GreenLight, tap(vm::toggleCalc)) {
                    if (calc) {
                        Text("=", color = AppColors.OnAccent, fontSize = 44.sp, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Outlined.Calculate, tr(S.CALCULATOR), tint = AppColors.OnAccent, modifier = Modifier.size(44.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.KeyRow(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier
            .weight(1f)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(1.dp),
        content = content
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RowScope.Key(
    bg: Color,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .background(bg)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
private fun RowScope.DigitKey(label: String, onClick: () -> Unit) {
    Key(AppColors.KeyBg, onClick) {
        Text(label, color = AppColors.KeyText, fontSize = 38.sp, fontWeight = FontWeight.Light)
    }
}

@Composable
private fun RowScope.OpKey(label: String, onClick: () -> Unit) {
    Key(AppColors.OpBg, onClick) {
        Text(label, color = AppColors.GreenLight, fontSize = 36.sp)
    }
}

// ---------------- Schnellwahl-Buttons ----------------

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuickButtons(
    values: List<String>,
    bgAlpha: Float,
    /** Schriftgröße-Einstellung; bei der Voreinstellung bleibt die Beschriftung wie bisher */
    textScale: Float = DEFAULT_TEXT_SCALE,
    onTap: (Int) -> Unit,
    onSave: (Int, String) -> Unit,
) {
    // relativ zur Voreinstellung; lange Werte (z. B. „1.000“) wachsen weniger, damit sie in den Kreis passen
    val baseFactor = textScale / DEFAULT_TEXT_SCALE
    var editIndex by remember { mutableStateOf<Int?>(null) }
    val haptic = LocalHapticFeedback.current

    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        values.forEachIndexed { i, v ->
            val empty = v.isBlank()
            val label = if (empty) "+" else Fmt.number(v.toDoubleOrNull() ?: 0.0, 2)
            Box(
                Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = bgAlpha))
                    .border(2.dp, AppColors.GreenLight, CircleShape)
                    .combinedClickable(
                        onClickLabel = if (empty) tr(S.QUICK_VALUE) else null,
                        onLongClickLabel = tr(S.QUICK_VALUE),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (empty) editIndex = i else onTap(i)
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            editIndex = i
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    color = AppColors.QuickText,
                    fontWeight = FontWeight.Bold,
                    fontSize = when {
                        label.length > 6 -> 12.sp * baseFactor.coerceAtMost(1.1f)
                        label.length > 4 -> 15.sp * baseFactor.coerceAtMost(1.15f)
                        else -> 19.sp * baseFactor
                    },
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }

    editIndex?.let { i ->
        QuickEditDialog(
            initial = values.getOrElse(i) { "" },
            onDismiss = { editIndex = null },
            onSave = { v -> onSave(i, v); editIndex = null }
        )
    }
}

@Composable
fun QuickEditDialog(initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(S.QUICK_VALUE)) },
        text = {
            Column {
                Text(
                    tr(S.QUICK_HINT),
                    color = AppColors.TextGray, fontSize = 14.sp
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { new -> text = new.filter { it.isDigit() || it == '.' || it == ',' } },
                    singleLine = true,
                    placeholder = { Text(tr(S.EXAMPLE)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }
        },
        confirmButton = { TextButton(onClick = { onSave(text) }) { Text(tr(S.SAVE)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr(S.CANCEL)) } }
    )
}


/** Popup waagerecht mittig im Fenster, direkt unter dem Auslöser (passt sonst darüber) */
private object CenteredBelowProvider : androidx.compose.ui.window.PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: androidx.compose.ui.unit.IntRect,
        windowSize: androidx.compose.ui.unit.IntSize,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection,
        popupContentSize: androidx.compose.ui.unit.IntSize
    ): androidx.compose.ui.unit.IntOffset {
        val x = ((windowSize.width - popupContentSize.width) / 2).coerceAtLeast(0)
        val gap = (anchorBounds.height / 6)
        val below = anchorBounds.bottom + gap
        val y = if (below + popupContentSize.height <= windowSize.height) below
            else (anchorBounds.top - gap - popupContentSize.height).coerceAtLeast(0)
        return androidx.compose.ui.unit.IntOffset(x, y)
    }
}

/** Aktualisieren-Pfeil als dünne Linie (1,5 dp bei 24 dp), statt des gefüllten Material-Symbols */
private val ThinRefreshIcon: androidx.compose.ui.graphics.vector.ImageVector by lazy {
    androidx.compose.ui.graphics.vector.ImageVector.Builder(
        name = "ThinRefresh", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).apply {
        val stroke = androidx.compose.ui.graphics.SolidColor(Color.White)
        // Kreisbogen (315°) von rechts über unten, links und oben bis rechts oben
        addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser()
                .parsePathString("M19 12a7 7 0 1 1-2.05-4.95").toNodes(),
            fill = null, stroke = stroke, strokeLineWidth = 1.5f,
            strokeLineCap = androidx.compose.ui.graphics.StrokeCap.Round,
            strokeLineJoin = androidx.compose.ui.graphics.StrokeJoin.Round
        )
        // Pfeilspitze
        addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser()
                .parsePathString("M17.3 3.6v3.9h-3.9").toNodes(),
            fill = null, stroke = stroke, strokeLineWidth = 1.5f,
            strokeLineCap = androidx.compose.ui.graphics.StrokeCap.Round,
            strokeLineJoin = androidx.compose.ui.graphics.StrokeJoin.Round
        )
    }.build()
}
