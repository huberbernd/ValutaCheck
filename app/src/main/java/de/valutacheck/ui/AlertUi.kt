package de.valutacheck.ui

import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDropUp
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.valutacheck.data.Currencies
import de.valutacheck.data.Fmt
import de.valutacheck.data.RateAlert
import de.valutacheck.data.RateAlerts
import java.text.DecimalFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlinx.coroutines.launch

/** v2.38: Farbe für aktive Kursalarme (Glocke im Chart, Zielkurs-Linie) */
val AlertYellow = Color(0xFFF0B429)

/** Zahl für das Eingabefeld: feste Nachkommastellen, ohne Tausendertrennzeichen */
private fun plain(v: Double, decimals: Int): String =
    DecimalFormat(if (decimals > 0) "0." + "0".repeat(decimals) else "0", Fmt.symbols).format(v)

/**
 * Eingabe lesen: Dezimaltrennzeichen der Sprache, Punkt oder Komma.
 * Ein einzelnes fremdes Trennzeichen gilt als Komma.
 * v2.42: Ein einzelnes fremdes Trennzeichen mit genau 3 Ziffern danach („1.085“) ist mehrdeutig.
 * Dann gewinnt die Lesart, die näher am aktuellen Kurs [near] liegt (1,085 oder 1085). Ohne [near] wie bisher
 * Tausender. Zweiter Wert = true, wenn mehrdeutig war (die App zeigt dann „Erkannt als …“).
 */
private fun parseNumInfo(raw: String, near: Double?): Pair<Double, Boolean>? {
    val sep = Fmt.decimalSep
    val s0 = raw.trim().replace(" ", "").replace("\u00A0", "").replace("'", "")
    if (s0.isEmpty()) return null
    fun ok(d: Double?) = d?.takeIf { it > 0 && it.isFinite() }
    if (s0.contains(sep)) {
        return ok(s0.filter { it.isDigit() || it == sep }.replace(sep, '.').toDoubleOrNull())?.let { it to false }
    }
    val other = s0.filter { it == '.' || it == ',' }
    if (other.length != 1) return ok(s0.filter { it.isDigit() }.toDoubleOrNull())?.let { it to false }
    val asDecimal = ok(s0.replace(other[0], '.').toDoubleOrNull())
    if (s0.substringAfterLast(other[0]).length != 3) return asDecimal?.let { it to false }
    val asThousands = ok(s0.filter { it.isDigit() }.toDoubleOrNull())
    if (near == null || near <= 0 || asDecimal == null || asThousands == null) return asThousands?.let { it to false }
    val dDec = kotlin.math.abs(kotlin.math.ln(asDecimal / near))
    val dTh = kotlin.math.abs(kotlin.math.ln(asThousands / near))
    return (if (dDec < dTh) asDecimal else asThousands) to true
}

private fun defaultValue(type: Int, rate: Double?): Double = when (type) {
    RateAlert.PCT -> 2.0
    RateAlert.ABOVE -> (rate ?: 1.0) * 1.01
    else -> (rate ?: 1.0) * 0.99
}

/**
 * Fenster zum Anlegen oder Bearbeiten eines Kursalarms für „1 [base] = x [target]“.
 * [existing] = bestehender Alarm (bearbeiten), sonst neu.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertSheet(
    base: String,
    target: String,
    currentRate: Double?,
    existing: RateAlert?,
    onDismiss: () -> Unit,
    /** v2.49: oben die vorhandenen Alarme des Paares zeigen (Glocke im Chart); unten immer ein neuer Alarm */
    pairList: Boolean = false,
) {
    val context = LocalContext.current
    // v2.49: welcher Alarm gerade bearbeitet wird (null = neuer Alarm). Felder werden beim Wechsel neu gefüllt.
    var editingId by rememberSaveable { mutableStateOf(existing?.id) }
    val allAlerts by RateAlerts.flow(context).collectAsState()
    val pairAlerts = if (pairList) allAlerts.orEmpty().filter { it.base == base && it.target == target } else emptyList()
    val existing = if (pairList) pairAlerts.firstOrNull { it.id == editingId } else existing
    val formKey = existing?.id ?: -1L
    var type by rememberSaveable(formKey) { mutableStateOf(existing?.type ?: RateAlert.ABOVE) }
    val dec = RateAlerts.decimalsFor(currentRate ?: existing?.value ?: 1.0)
    fun fmtFor(t: Int, v: Double) = if (t == RateAlert.PCT) plain(v, 1) else plain(v, dec)
    var text by rememberSaveable(formKey) {
        mutableStateOf(fmtFor(type, existing?.value ?: defaultValue(type, currentRate)))
    }
    var once by rememberSaveable(formKey) { mutableStateOf(existing?.once ?: true) }
    // v2.42: mehrdeutige Eingaben („1.085“) passend zum aktuellen Kurs lesen
    val parsed = parseNumInfo(text, if (type == RateAlert.PCT) null else currentRate)
    val value = parsed?.first

    fun toast(key: S) = Toast.makeText(context, tr(key), Toast.LENGTH_LONG).show()
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) toast(S.ALERT_NO_PERMISSION)
    }

    fun save() {
        val v = value ?: return
        val alert = RateAlert(
            id = existing?.id ?: System.currentTimeMillis(),
            base = base, target = target, type = type, value = v, once = once, enabled = true,
            createdRate = currentRate ?: existing?.createdRate ?: 0.0,
            samples = existing?.takeIf { it.type == type }?.samples ?: emptyList(),
        )
        if (!RateAlerts.put(context, alert)) {
            toast(S.ALERT_MAX)
            return
        }
        onDismiss()
        if (!RateAlerts.canNotify(context) && Build.VERSION.SDK_INT >= 33) {
            permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        } else {
            Toast.makeText(context, tr(S.ALERT_SAVED), Toast.LENGTH_SHORT).show()
        }
    }

    // v2.50: ganz offen und scrollbar. Vorher wurde der Inhalt beim Öffnen der Tastatur zusammengedrückt:
    // das Eingabefeld war nur wenige Pixel hoch (Zahl unsichtbar) und der Schalter lag über den −/+-Knöpfen.
    // Im scrollbaren Inhalt rückt das Feld beim Fokussieren automatisch über die Tastatur.
    val sheetScroll = androidx.compose.foundation.rememberScrollState()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = AppColors.RowActive,
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(sheetScroll)
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp)
        ) {
            Text(
                tr(if (pairList) S.ALERTS else S.ALERT) + " " + base + " → " + target,
                color = AppColors.OnRow, fontSize = 18.sp, fontWeight = FontWeight.Bold
            )
            if (currentRate != null) {
                Text(
                    "1 $base = " + Fmt.number(currentRate, dec, fixed = true) + " $target",
                    color = AppColors.TextGray, fontSize = 13.sp
                )
            }
            // v2.51: oben immer die Eingabe (neuer Alarm bzw. Bearbeiten), die vorhandenen Alarme stehen unten
            if (pairAlerts.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    tr(if (existing != null) S.ALERT_EDIT else S.ALERT_NEW),
                    color = AppColors.GreenLight, fontSize = 14.sp, fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
            } else {
                Spacer(Modifier.height(14.dp))
            }
            // Art des Alarms
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AppColors.RowDark)
                    .padding(3.dp)
            ) {
                listOf(RateAlert.ABOVE to S.ALERT_ABOVE, RateAlert.BELOW to S.ALERT_BELOW, RateAlert.PCT to S.ALERT_PCT)
                    .forEach { (t, label) ->
                        val sel = t == type
                        Box(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (sel) AppColors.GreenLight else Color.Transparent)
                                .clickable {
                                    if (t != type) {
                                        type = t
                                        text = fmtFor(t, existing?.takeIf { it.type == t }?.value ?: defaultValue(t, currentRate))
                                    }
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                tr(label), fontSize = 13.sp, maxLines = 2, lineHeight = 15.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                color = if (sel) AppColors.OnAccent else AppColors.OnRow,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
            }
            Spacer(Modifier.height(12.dp))
            // Wert mit −/+
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(20) },
                    label = {
                        Text(
                            if (type == RateAlert.PCT) tr(S.ALERT_PCT_LABEL)
                            else tr(S.ALERT_TARGET).replace("{b}", base).replace("{t}", target)
                        )
                    },
                    suffix = { if (type == RateAlert.PCT) Text("%") },
                    singleLine = true,
                    isError = value == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AppColors.GreenLight,
                        focusedLabelColor = AppColors.GreenLight,
                        cursorColor = AppColors.GreenLight,
                        focusedTextColor = AppColors.OnRow,
                        unfocusedTextColor = AppColors.OnRow,
                    ),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                fun step(dir: Int) {
                    val v = value ?: defaultValue(type, currentRate)
                    val nv = if (type == RateAlert.PCT) (v + 0.5 * dir).coerceAtLeast(0.5)
                    else (v + (currentRate ?: v) * 0.005 * dir).coerceAtLeast(0.0)
                    if (nv > 0) text = fmtFor(type, nv)
                }
                StepBox(Icons.Filled.Remove, tr(S.ALERT_STEP_DOWN)) { step(-1) }
                Spacer(Modifier.width(6.dp))
                StepBox(Icons.Filled.Add, tr(S.ALERT_STEP_UP)) { step(1) }
            }
            Spacer(Modifier.height(8.dp))
            val hint = if (type == RateAlert.PCT) tr(S.ALERT_PCT_HINT)
            else {
                val diff = if (currentRate != null && value != null) (value / currentRate - 1) * 100 else null
                tr(S.ALERT_DIFF_HINT)
                    .replace("{now}", currentRate?.let { Fmt.number(it, dec, fixed = true) } ?: "—")
                    .replace("{pct}", diff?.let { (if (it >= 0) "+" else "−") + Fmt.number(abs(it), 2) + " %" } ?: "—")
            }
            Text(hint, color = AppColors.TextGray, fontSize = 12.5.sp, lineHeight = 17.sp)
            // v2.42: wie wurde eine mehrdeutige Eingabe gelesen?
            if (parsed != null && parsed.second && value != null) {
                Text(
                    tr(S.ALERT_PARSED).replace("%s", Fmt.number(value, dec, fixed = true)),
                    color = AppColors.TextGray, fontSize = 12.5.sp, lineHeight = 17.sp
                )
            }
            // v2.42: Warnung, wenn der Zielkurs schon erreicht ist oder sehr weit weg liegt
            if (type != RateAlert.PCT && value != null && currentRate != null && currentRate > 0) {
                val now = Fmt.number(currentRate, dec, fixed = true)
                val warn = when {
                    type == RateAlert.ABOVE && currentRate >= value -> tr(S.ALERT_ALREADY).replace("%s", now)
                    type == RateAlert.BELOW && currentRate <= value -> tr(S.ALERT_ALREADY).replace("%s", now)
                    abs(value / currentRate - 1) > 0.5 ->
                        tr(S.ALERT_FAR).replace("%s", Fmt.number(abs(value / currentRate - 1) * 100, 0))
                    else -> null
                }
                if (warn != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "⚠ $warn",
                        color = Color(0xFFF6C070), fontSize = 13.sp, lineHeight = 18.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF2B200B))
                            .border(1.dp, Color(0xFF6B4A1A), RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            // Wie oft kommen neue Kurse? (Fiat einmal pro Werktag, Krypto live)
            val crypto = Currencies.isCrypto(base) || Currencies.isCrypto(target)
            Text(
                tr(if (crypto) S.ALERT_INFO_CRYPTO else S.ALERT_INFO_FIAT),
                color = AppColors.TextGray, fontSize = 12.5.sp, lineHeight = 17.sp
            )
            // v2.54: Krypto-Alarme ohne „Nur einmal“ melden jedes neue Erreichen
            if (crypto && !once) {
                Text(
                    tr(S.ALERT_REPEAT_CRYPTO),
                    color = AppColors.TextGray, fontSize = 12.5.sp, lineHeight = 17.sp
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { once = !once }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(tr(S.ALERT_ONCE), color = AppColors.OnRow, fontSize = 15.sp, modifier = Modifier.weight(1f))
                Switch(checked = once, onCheckedChange = { once = it })
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { save() },
                enabled = value != null,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.GreenLight, contentColor = AppColors.OnAccent)
            ) {
                Text(tr(if (existing != null) S.ALERT_SAVE_CHANGE else S.ALERT_ADD_NEW), fontWeight = FontWeight.Bold)
            }
            if (existing != null) {
                TextButton(
                    onClick = {
                        RateAlerts.remove(context, existing.id)
                        if (pairList) editingId = null else onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(tr(S.ALERT_DELETE), color = AppColors.Down)
                }
                if (pairList) {
                    TextButton(onClick = { editingId = null }, modifier = Modifier.fillMaxWidth()) {
                        Text(tr(S.ALERT_NEW_INSTEAD), color = AppColors.GreenLight)
                    }
                }
            }
            // v2.51: vorhandene Alarme des Paares unter „Nur einmal melden“ und dem Knopf; antippen = oben bearbeiten
            if (pairAlerts.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                androidx.compose.material3.HorizontalDivider(color = AppColors.RowDark)
                Spacer(Modifier.height(12.dp))
                Text(
                    tr(S.ALERT_EXISTING) + " (" + pairAlerts.size + ")",
                    color = AppColors.TextGray, fontSize = 13.sp
                )
                pairAlerts.forEach { a ->
                    val sel = a.id == existing?.id
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) AppColors.GreenDark else Color.Transparent)
                            .clickable {
                                editingId = if (sel) null else a.id
                                // oben steht die Eingabe: dorthin scrollen
                                scope.launch { sheetScroll.animateScrollTo(0) }
                            }
                            .padding(start = 8.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                RateAlerts.condition(a),
                                color = if (a.enabled) AppColors.OnRow else AppColors.TextGray,
                                fontSize = 14.sp, fontWeight = FontWeight.SemiBold
                            )
                            Text(alertStatus(a), color = AppColors.TextGray, fontSize = 12.sp)
                        }
                        Switch(checked = a.enabled, onCheckedChange = { RateAlerts.setEnabled(context, a.id, it) })
                        IconButton(onClick = {
                            if (a.id == editingId) editingId = null
                            RateAlerts.remove(context, a.id)
                        }) {
                            Icon(Icons.Filled.Delete, tr(S.ALERT_DELETE), tint = AppColors.TextGray)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepBox(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(AppColors.RowDark)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, label, tint = AppColors.OnRow)
    }
}

/** Zustand eines Alarms als kurzer Text (aktiv, aus, ausgelöst …) */
fun alertStatus(a: RateAlert): String = when {
    !a.enabled && a.firedAt > 0 -> tr(S.ALERT_FIRED).replace(
        "%s", Instant.ofEpochMilli(a.firedAt).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd.MM., HH:mm"))
    )
    !a.enabled -> tr(S.ALERT_OFF)
    a.waiting -> tr(S.ALERT_WAITING)
    a.once -> tr(S.ALERT_ACTIVE_ONCE)
    RateAlerts.isCryptoPair(a) -> tr(S.ALERT_ACTIVE_EACH)
    else -> tr(S.ALERT_ACTIVE_REPEAT)
}

/** Glocke mit Anzahl (gelb, wenn aktiv), im Chart und in der Karte „Kursalarme“ */
@Composable
fun BellBadge(active: Boolean, count: Int, idleTint: Color) {
    Box {
        Icon(
            if (active) Icons.Filled.Notifications else Icons.Outlined.NotificationsNone,
            tr(S.ALERT),
            tint = if (active) AlertYellow else idleTint
        )
        // v2.49: Anzahl der aktiven Alarme des Paares
        if (count > 0) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 7.dp, y = (-5).dp)
                    .size(15.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(AlertYellow),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (count > 9) "9+" else count.toString(),
                    color = Color.Black, fontSize = 9.sp, fontWeight = FontWeight.Bold, lineHeight = 9.sp
                )
            }
        }
    }
}

/** Glocke oben im Chart: gefüllt gelb, wenn für das Paar ein Alarm aktiv ist */
@Composable
fun AlertBell(active: Boolean, count: Int = 0, onClick: () -> Unit) {
    // v2.50: eigene 48-dp-Tippfläche statt IconButton (der schneidet rund ab, die Anzahl oben rechts war abgeschnitten)
    Box(
        Modifier
            .size(48.dp)
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        // v2.57: ohne aktive Alarme folgt die Glocke der Akzentfarbe (wie in der Karte Kursalarme)
        BellBadge(active, count, AppColors.readableOn(AppColors.GreenLight, AppColors.Bg))
    }
}

/** v2.42: gelber Hinweis „Benachrichtigungen sind aus“ mit Knopf „Erlauben“ */
@Composable
private fun NotifyOffBox(onAllow: () -> Unit) {
    val orange = Color(0xFFF2A33A)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF2B200B))
            .border(1.dp, Color(0xFF6B4A1A), RoundedCornerShape(10.dp))
            .padding(12.dp)
    ) {
        Text("⚠ " + tr(S.ALERT_NOTIFY_OFF), color = Color(0xFFF6C070), fontSize = 13.sp, lineHeight = 18.sp)
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(orange)
                .clickable(onClick = onAllow)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(tr(S.ALERT_ALLOW), color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** Android-Einstellungen „Benachrichtigungen“ dieser App öffnen */
private fun openNotificationSettings(context: android.content.Context) {
    val i = android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(i) }.onFailure {
        runCatching {
            context.startActivity(
                android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:" + context.packageName))
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}

/** Karte „Kursalarme“ in den Einstellungen: Liste, an/aus, löschen, bearbeiten, neu anlegen */
@Composable
fun AlertsCard(myCodes: List<String>, rate: (String, String) -> Double?) {
    val context = LocalContext.current
    val alerts by RateAlerts.flow(context).collectAsState()
    val list = alerts.orEmpty()
    var open by rememberSaveable { mutableStateOf(false) }
    var edit by remember { mutableStateOf<RateAlert?>(null) }
    var pickPair by remember { mutableStateOf(false) }
    var newPair by remember { mutableStateOf<Pair<String, String>?>(null) }
    val timeFmt = DateTimeFormatter.ofPattern("dd.MM., HH:mm")
    // v2.42: Benachrichtigungen aus? Beim Zurückkehren aus den Android-Einstellungen neu prüfen
    var deliverable by remember { mutableStateOf(RateAlerts.canDeliver(context)) }
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        deliverable = RateAlerts.canDeliver(context)
        onPauseOrDispose { }
    }
    val showNotifyOff = !deliverable && list.any { it.enabled }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(AppColors.CardBg)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = tr(S.ALERTS)) { open = !open }
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // v2.54: dieselbe Glocke wie im Chart (gelb mit Zähler der aktiven Alarme),
            // ohne aktive Alarme leer in der Akzentfarbe der Kartentitel
            val active = list.count { it.enabled }
            BellBadge(active = active > 0, count = active, idleTint = AppColors.CardTitle)
            Spacer(Modifier.width(12.dp))
            Text(tr(S.ALERTS), color = AppColors.CardTitle, fontSize = 17.sp)
            Spacer(Modifier.weight(1f))
            Icon(if (open) Icons.Filled.ArrowDropUp else Icons.Filled.ArrowDropDown, null, tint = AppColors.TextGray)
        }
        androidx.compose.animation.AnimatedVisibility(
            visible = open,
            enter = androidx.compose.animation.expandVertically(expandFrom = Alignment.Top) + androidx.compose.animation.fadeIn(),
            exit = androidx.compose.animation.shrinkVertically(shrinkTowards = Alignment.Top) + androidx.compose.animation.fadeOut()
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
            ) {
                if (showNotifyOff) {
                    NotifyOffBox { openNotificationSettings(context) }
                    Spacer(Modifier.height(10.dp))
                }
                if (list.isEmpty()) {
                    Text(tr(S.ALERT_EMPTY), color = AppColors.TextGray, fontSize = 13.5.sp, lineHeight = 19.sp)
                }
                list.forEach { a ->
                    val status = alertStatus(a)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { edit = a }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                RateAlerts.describe(a),
                                color = if (a.enabled) AppColors.OnRow else AppColors.TextGray,
                                fontSize = 14.sp, fontWeight = FontWeight.SemiBold
                            )
                            Text(status, color = AppColors.TextGray, fontSize = 12.sp)
                        }
                        Switch(checked = a.enabled, onCheckedChange = { RateAlerts.setEnabled(context, a.id, it) })
                        IconButton(onClick = { RateAlerts.remove(context, a.id) }) {
                            Icon(Icons.Filled.Delete, tr(S.ALERT_DELETE), tint = AppColors.TextGray)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { pickPair = true },
                    enabled = list.size < RateAlerts.MAX,
                    border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.GreenLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(tr(S.ALERT_ADD), color = AppColors.GreenLight, maxLines = 1)
                }
                Spacer(Modifier.height(10.dp))
                Text(tr(S.ALERT_CARD_HINT), color = AppColors.TextGray, fontSize = 12.sp, lineHeight = 17.sp)
            }
        }
    }

    if (pickPair) {
        PairSheet(
            base = myCodes.getOrElse(0) { "EUR" },
            target = myCodes.getOrElse(1) { "USD" },
            myCodes = myCodes,
            onDismiss = { pickPair = false },
            onApply = { b, t -> pickPair = false; newPair = b to t }
        )
    }
    newPair?.let { (b, t) ->
        AlertSheet(b, t, rate(b, t), existing = null, onDismiss = { newPair = null })
    }
    edit?.let { a ->
        AlertSheet(a.base, a.target, rate(a.base, a.target), existing = a, onDismiss = { edit = null })
    }
}
