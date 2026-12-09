package de.waehrungsrechner.ui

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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.waehrungsrechner.data.Currencies
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import de.waehrungsrechner.data.Expr
import de.waehrungsrechner.data.Fmt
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
    keypadAnim.targetState = state.keypadVisible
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
                TopBar(onSettings = onSettings, onAdd = onAdd)
                QuickButtons(
                    values = state.quickValues,
                    bgAlpha = state.quickAlpha,
                    textScale = state.textScale,
                    onTap = { i -> vm.applyQuick(i) },
                    onSave = { i, v -> vm.setQuick(i, v) },
                )
                Spacer(Modifier.height(10.dp))
                UpdatedLine(state, vm)
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier
                        // genauso breit wie das Tastenfeld darunter (90 %, mittig)
                        .align(Alignment.CenterHorizontally)
                        .weight(1f)
                        .fillMaxWidth(0.90f)
                        .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                        .background(AppColors.RowDark)
                ) {
                  PullToRefreshBox(
                    isRefreshing = state.loading,
                    onRefresh = { vm.refresh() },
                    modifier = Modifier.fillMaxSize()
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
                    LazyColumn(Modifier.fillMaxSize()) {
                        itemsIndexed(state.selected, key = { _, code -> code }) { i, code ->
                            val active = i == state.activeIndex
                            val text = if (active) {
                                Fmt.input(state.input)
                            } else {
                                state.displayValueFor(i)?.let { Fmt.number(it, state.decimals, fixed = true) } ?: "—"
                            }
                            CurrencyRow(
                                code = code,
                                rowHeight = rowHeight,
                                valueText = text,
                                placeholder = if (active) Fmt.inputPlaceholder(state.input, state.decimals) else "",
                                scale = state.textScale,
                                active = active,
                                onClick = { vm.selectRow(i) },
                                onPick = { onPick(i) },
                                onChart = { onChart(code) },
                                canMoveUp = i > 0,
                                canMoveDown = i < state.selected.lastIndex,
                                canRemove = state.selected.size > 2,
                                onMoveUp = { vm.move(i, -1) },
                                onMoveDown = { vm.move(i, 1) },
                                onRemove = { vm.removeCurrency(i) },
                            )
                        }
                    }
                  }
                  }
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

@Composable
private fun UpdatedLine(state: UiState, vm: ConverterViewModel) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val snap = state.snapshot
        // Statt „Aktualisiert:“ nur ein Kreis-Symbol; beim Laden dreht sich der Ladekreis
        if (state.loading) {
            CircularProgressIndicator(Modifier.size(14.dp), color = Color.White, strokeWidth = 2.dp)
        } else if (snap != null) {
            Icon(
                Icons.Filled.Refresh, tr(S.REFRESH), tint = Color.White,
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .clickable { vm.refresh() }
            )
        }
        val text = when {
            snap != null -> SimpleDateFormat("dd.MM.yyyy - HH:mm", Locale.ROOT).format(Date(snap.fetchedAt))
            state.loading -> tr(S.LOADING)
            else -> tr(S.NO_RATES)
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text, color = Color.White, fontSize = 13.sp, style = shadowStyle,
            modifier = Modifier.semantics {
                if (snap != null) contentDescription = tr(S.UPDATED).replace("%s", text)
            }
        )
        if (state.feePercent > 0f) {
            Spacer(Modifier.width(16.dp))   // etwas mehr Abstand zwischen Datum und Gebühr
            Text(
                "−" + Fmt.number(state.feePercent.toDouble(), 1) + " % " + tr(S.FEE_SHORT),
                color = AppColors.OnAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(AppColors.GreenLight)
                    .padding(horizontal = 6.dp, vertical = 1.dp)
            )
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
    onClick: () -> Unit,
    onPick: () -> Unit,
    onChart: () -> Unit,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    canRemove: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .height(rowHeight)
                .background(if (active) AppColors.RowActive else AppColors.RowDark)
                .combinedClickable(onClick = onClick, onLongClick = { menu = true })
                .semantics {
                    // TalkBack: „EUR, 100,00“ + Auswahlstatus
                    contentDescription = Currencies.displayName(code, I18n.locale) + ", " + valueText
                    selected = active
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
            Text(
                androidx.compose.ui.text.buildAnnotatedString {
                    append(valueText)
                    if (placeholder.isNotEmpty()) {
                        pushStyle(androidx.compose.ui.text.SpanStyle(color = AppColors.RowText.copy(alpha = 0.20f)))
                        append(placeholder)
                        pop()
                    }
                },
                modifier = Modifier.weight(1f),
                color = AppColors.RowText,
                fontSize = size,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.End,
                maxLines = 1
            )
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
                    .height(rowHeight)
                    .background(AppColors.GreenLight)
            )
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text(tr(S.MOVE_UP)) }, enabled = canMoveUp,
                onClick = { menu = false; onMoveUp() })
            DropdownMenuItem(
                text = { Text(tr(S.MOVE_DOWN)) }, enabled = canMoveDown,
                onClick = { menu = false; onMoveDown() })
            DropdownMenuItem(
                text = { Text(tr(S.CHANGE_CURRENCY)) },
                onClick = { menu = false; onPick() })
            DropdownMenuItem(
                text = { Text(tr(S.REMOVE)) }, enabled = canRemove,
                onClick = { menu = false; onRemove() })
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
                .height(300.dp)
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
                Key(AppColors.GreenDark, tap { vm.refresh() }) {
                    if (state.loading) {
                        CircularProgressIndicator(Modifier.size(30.dp), color = Color.White, strokeWidth = 3.dp)
                    } else {
                        Icon(Icons.Filled.Refresh, tr(S.REFRESH), tint = Color.White, modifier = Modifier.size(40.dp))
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
