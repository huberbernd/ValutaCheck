package de.valutacheck.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.os.SystemClock
import android.widget.RemoteViews
import de.valutacheck.MainActivity
import de.valutacheck.R
import de.valutacheck.data.Currencies
import de.valutacheck.data.Expr
import de.valutacheck.data.Fmt
import de.valutacheck.data.RateSources
import de.valutacheck.data.RatesRepository
import de.valutacheck.ui.CRYPTO_SYMBOLS
import de.valutacheck.ui.DEFAULT_ACCENT
import de.valutacheck.ui.DEFAULT_SELECTED
import de.valutacheck.ui.I18n
import de.valutacheck.ui.S
import de.valutacheck.ui.ThemeOptions
import de.valutacheck.ui.AppColors
import de.valutacheck.ui.tr
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.concurrent.thread

/** Gemeinsame Basis aller ValutaCheck-Widgets */
abstract class BaseWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) =
        Widgets.onProviderUpdate(context)

    override fun onAppWidgetOptionsChanged(
        context: Context, manager: AppWidgetManager, id: Int, options: android.os.Bundle
    ) = Widgets.render(context)

    override fun onEnabled(context: Context) = Widgets.schedule(context)
    override fun onDisabled(context: Context) = Widgets.cancelIfUnused(context)
}

/** „Liste“ (2x2): 2–5 Währungen je nach Höhe, großer Aktualisieren-Button (Klassenname bleibt für bestehende Widgets) */
class Widget3 : BaseWidget()

/** „Schnellrechner“: Liste mit den vier Schnellwahl-Buttons */
class Widget2 : BaseWidget()

/** „Kompakt“ 2x1: ein Währungspaar */
class WidgetCompact : BaseWidget()

/** Empfängt den 5-Minuten-Wecker, den Aktualisieren-Button und die Schnellwahl-Buttons */
class WidgetRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Widgets.ACTION_REFRESH -> Widgets.refresh(context.applicationContext, goAsync())
            Widgets.ACTION_QUICK -> {
                val v = intent.getStringExtra(Widgets.EXTRA_VALUE) ?: return
                context.getSharedPreferences("settings", Context.MODE_PRIVATE)
                    .edit().putString("input", v).apply()
                Widgets.render(context.applicationContext)
            }
        }
    }
}

object Widgets {
    const val ACTION_REFRESH = "de.valutacheck.widget.REFRESH"
    const val ACTION_QUICK = "de.valutacheck.widget.QUICK"
    const val EXTRA_VALUE = "value"
    /** 30 Minuten: Devisenkurse ändern sich nur täglich, Kryptokurse reichen halbstündlich (schont CoinGecko und Akku) */
    private const val INTERVAL = 30 * 60 * 1000L
    /** Spätestens nach dieser Zeit wird der Broadcast beendet (Android erlaubt im Hintergrund nicht beliebig lange) */
    private const val MAX_REFRESH_MS = 25_000L
    private const val MIN_SPIN_MS = 1_000L
    @Volatile private var running = false

    private fun ids(ctx: Context, cls: Class<*>): IntArray =
        AppWidgetManager.getInstance(ctx).getAppWidgetIds(ComponentName(ctx, cls))

    private val providers = listOf(Widget3::class.java, Widget2::class.java, WidgetCompact::class.java)

    private fun anyWidgets(ctx: Context) = providers.any { ids(ctx, it).isNotEmpty() }

    private fun quickIntent(ctx: Context, index: Int, value: String): PendingIntent = PendingIntent.getBroadcast(
        ctx, 10 + index,
        Intent(ctx, WidgetRefreshReceiver::class.java).setAction(ACTION_QUICK).putExtra(EXTRA_VALUE, value),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    /** Anzahl Zeilen aus der aktuellen Widget-Höhe (dp) */
    private fun rowsFor(manager: AppWidgetManager, id: Int, reserved: Int, min: Int, max: Int): Int {
        val o = manager.getAppWidgetOptions(id)
        val h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
            .takeIf { it > 0 } ?: o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
        if (h <= 0) return min
        return ((h - reserved) / 30).coerceIn(min, max)
    }

    private fun refreshIntent(ctx: Context): PendingIntent = PendingIntent.getBroadcast(
        ctx, 0,
        Intent(ctx, WidgetRefreshReceiver::class.java).setAction(ACTION_REFRESH),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun openAppIntent(ctx: Context): PendingIntent = PendingIntent.getActivity(
        ctx, 1,
        Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    /** Alle 30 Minuten aktualisieren (nur wenn das Gerät wach ist – schont den Akku) */
    fun schedule(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        am.setRepeating(
            AlarmManager.ELAPSED_REALTIME,
            SystemClock.elapsedRealtime() + INTERVAL,
            INTERVAL,
            refreshIntent(ctx)
        )
    }

    fun cancelIfUnused(ctx: Context) {
        if (!anyWidgets(ctx)) ctx.getSystemService(AlarmManager::class.java)?.cancel(refreshIntent(ctx))
    }

    fun onProviderUpdate(ctx: Context) {
        schedule(ctx)
        render(ctx)
        refresh(ctx.applicationContext, null)
    }

    /** Kurse laden, speichern und alle Widgets neu zeichnen */
    fun refresh(ctx: Context, pending: BroadcastReceiver.PendingResult?) {
        if (running || !anyWidgets(ctx)) {
            pending?.finish()
            return
        }
        running = true
        render(ctx, loading = true)
        // Den Broadcast genau einmal beenden: wenn das Laden fertig ist oder spätestens nach MAX_REFRESH_MS.
        // (Blockierende Netzwerkaufrufe lassen sich nicht zuverlässig abbrechen, daher eine feste Obergrenze.)
        val finished = java.util.concurrent.atomic.AtomicBoolean(false)
        val startedAt = android.os.SystemClock.uptimeMillis()
        fun finishOnce() {
            if (finished.compareAndSet(false, true)) {
                // v2.28: der Pfeil dreht sich mindestens MIN_SPIN_MS, damit das Tippen sichtbar ist
                val wait = (MIN_SPIN_MS - (android.os.SystemClock.uptimeMillis() - startedAt)).coerceAtLeast(0L)
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                    running = false
                    render(ctx)
                    pending?.finish()
                }, wait)
            }
        }
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ finishOnce() }, MAX_REFRESH_MS)
        thread(name = "widget-refresh") {
            try {
                val prefs = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)
                val source = RateSources.normalize(prefs.getString("source", RateSources.MARKET))
                runBlocking {
                    withTimeoutOrNull(MAX_REFRESH_MS - 2_000) {
                        runCatching { RatesRepository(ctx, fast = true).fetch(source) }
                    }
                }
            } finally {
                finishOnce()
            }
        }
    }

    /** v2.28: beim Laden statt des Pfeils den drehenden Pfeil (ProgressBar) zeigen */
    private fun spinner(v: RemoteViews, loading: Boolean, accent: Int) {
        v.setViewVisibility(R.id.refresh, if (loading) android.view.View.INVISIBLE else android.view.View.VISIBLE)
        v.setViewVisibility(R.id.refresh_spin, if (loading) android.view.View.VISIBLE else android.view.View.GONE)
        if (loading && android.os.Build.VERSION.SDK_INT >= 31) {
            v.setColorStateList(R.id.refresh_spin, "setIndeterminateTintList", android.content.res.ColorStateList.valueOf(accent))
        }
    }

    /** Widgets mit den gespeicherten Kursen zeichnen (ohne Netzwerk) */
    fun render(ctx: Context, loading: Boolean = false) {
        try {
            val manager = AppWidgetManager.getInstance(ctx)
            val idsList = ids(ctx, Widget3::class.java)
            val idsCalc = ids(ctx, Widget2::class.java)
            val idsCompact = ids(ctx, WidgetCompact::class.java)
            if (idsList.isEmpty() && idsCalc.isEmpty() && idsCompact.isEmpty()) return

            val prefs = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)
            val lang = prefs.getString("language", "system") ?: "system"
            if (I18n.lang != lang) I18n.lang = lang
            // v2.43: leere Liste bleibt leer (das Widget zeigt dann nur „+ Währung hinzufügen“)
            val selected = (prefs.getString("selected", null) ?: DEFAULT_SELECTED.joinToString(","))
                .split(",").filter { it.length in 2..5 }.distinct()
            val active = prefs.getInt("active", 1).coerceIn(0, maxOf(selected.lastIndex, 0))
            val input = prefs.getString("input", null) ?: "100"
            val amount = Expr.evaluate(input) ?: 100.0
            val decimals = prefs.getInt("decimals", 4)
            val wholeNoComma = prefs.getBoolean("wholeNoComma", true)
            // Bank-/Wechselgebühr wie in der App: nur von umgerechneten Beträgen abziehen
            val fee = if (!de.valutacheck.ui.feeOnFromPrefs(prefs)) 0f
                else prefs.getFloat("feePercent", de.valutacheck.ui.DEFAULT_FEE).coerceIn(0f, 10f)
            val quick = (prefs.getString("quick", null)?.split(";")?.filter { it.isNotBlank() } ?: emptyList())
                .let { if (it.size == 4) it else de.valutacheck.ui.DEFAULT_QUICK }
            val accent = accentColor(prefs)
            val textCol = textColor(prefs)
            val showIcons = prefs.getBoolean("widgetIcons", true)
            val snap = RatesRepository(ctx).loadCached()
            val rates = snap?.rates

            fun convert(value: Double, from: String, to: String): String {
                val f = rates?.get(from) ?: return "—"
                val t = rates[to] ?: return "—"
                val v = value / f * t * (if (from == to) 1.0 else 1.0 - fee / 100.0)
                return Fmt.number(v, decimals, fixed = true, wholeNoComma = wholeNoComma)
            }

            val time = snap?.let { de.valutacheck.ui.Dates.dateTime(it.fetchedAt, " - ") }
            val updated = when {
                loading -> tr(S.REFRESHING)
                time == null -> tr(S.NO_RATES)
                else -> tr(S.UPDATED).replace("%s", time)
            }

            val rowIds = intArrayOf(R.id.row0, R.id.row1, R.id.row2, R.id.row3, R.id.row4, R.id.row5, R.id.row6)
            val iconIds = intArrayOf(R.id.icon0, R.id.icon1, R.id.icon2, R.id.icon3, R.id.icon4, R.id.icon5, R.id.icon6)
            val codeIds = intArrayOf(R.id.code0, R.id.code1, R.id.code2, R.id.code3, R.id.code4, R.id.code5, R.id.code6)
            val valueIds = intArrayOf(R.id.value0, R.id.value1, R.id.value2, R.id.value3, R.id.value4, R.id.value5, R.id.value6)

            fun fillRows(v: RemoteViews, available: Int, wanted: Int) {
                if (selected.isEmpty()) {
                    // v2.43: keine Währung -> erste Zeile „+ Währung hinzufügen“, Tippen öffnet die App
                    for (i in 0 until available) v.setViewVisibility(rowIds[i], if (i == 0) android.view.View.VISIBLE else android.view.View.GONE)
                    v.setImageViewBitmap(iconIds[0], Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888))
                    v.setTextViewText(codeIds[0], "+")
                    v.setTextColor(codeIds[0], accent)
                    v.setTextViewText(valueIds[0], tr(S.ADD_CURRENCY))
                    v.setTextColor(valueIds[0], accent)
                    return
                }
                for (i in 0 until available) {
                    val code = selected.getOrNull(i)
                    if (i >= wanted || code == null) {
                        v.setViewVisibility(rowIds[i], android.view.View.GONE)
                        continue
                    }
                    v.setViewVisibility(rowIds[i], android.view.View.VISIBLE)
                    // v2.55: Icons lassen sich in Theme bearbeiten ausblenden
                    v.setViewVisibility(iconIds[i], if (showIcons) android.view.View.VISIBLE else android.view.View.GONE)
                    if (showIcons) v.setImageViewBitmap(iconIds[i], icon(code))
                    v.setTextViewText(codeIds[i], code)
                    v.setTextColor(codeIds[i], textCol)
                    v.setTextViewText(valueIds[i], convert(amount, selected[active], code))
                    v.setTextColor(valueIds[i], if (i == active) accent else textCol)
                }
            }

            fun footer(v: RemoteViews, short: Boolean = false) {
                v.setTextViewText(
                    R.id.updated,
                    if (short && !loading && snap != null)
                        de.valutacheck.ui.Dates.dayMonthTime(snap.fetchedAt)
                    else updated
                )
                v.setOnClickPendingIntent(R.id.root, openAppIntent(ctx))
                v.setOnClickPendingIntent(R.id.refresh, refreshIntent(ctx))
                v.setInt(R.id.refresh, "setColorFilter", accent)
                spinner(v, loading, accent)
            }

            // Liste: 2–5 Zeilen je nach Höhe
            for (id in idsList) {
                val v = RemoteViews(ctx.packageName, R.layout.widget_list)
                fillRows(v, 7, rowsFor(manager, id, reserved = 56, min = 2, max = 7))
                footer(v, short = true)
                manager.updateAppWidget(id, v)
            }

            // Schnellrechner: Zeilen + 4 Schnellwahl-Buttons
            val qIds = intArrayOf(R.id.q0, R.id.q1, R.id.q2, R.id.q3)
            val qBgIds = intArrayOf(R.id.qbg0, R.id.qbg1, R.id.qbg2, R.id.qbg3)
            val ring = ringBitmap(accent)
            for (id in idsCalc) {
                val v = RemoteViews(ctx.packageName, R.layout.widget_calc)
                fillRows(v, 7, rowsFor(manager, id, reserved = 74, min = 2, max = 7))
                for (i in 0 until 4) {
                    val q = quick[i]
                    val label = Expr.evaluate(q)?.let { Fmt.number(it, decimals) } ?: q
                    v.setTextViewText(qIds[i], label)
                    val activeQ = Expr.evaluate(q) == amount
                    v.setTextColor(qIds[i], if (activeQ) accent else textCol)
                    v.setOnClickPendingIntent(qIds[i], quickIntent(ctx, i, q))
                    v.setImageViewBitmap(qBgIds[i], ring)
                }
                v.setTextViewText(
                    R.id.updated,
                    if (loading) "…" else snap?.let { SimpleDateFormat("HH:mm", Locale.ROOT).format(Date(it.fetchedAt)) } ?: ""
                )
                v.setOnClickPendingIntent(R.id.root, openAppIntent(ctx))
                v.setOnClickPendingIntent(R.id.refresh, refreshIntent(ctx))
                v.setInt(R.id.refresh, "setColorFilter", accent)
                spinner(v, loading, accent)
                manager.updateAppWidget(id, v)
            }

            // Kompakt (2x1/3x1): die obersten 2 Währungen, höher gezogen bis 5, + Aktualisieren
            for (id in idsCompact) {
                val v = RemoteViews(ctx.packageName, R.layout.widget_compact)
                fillRows(v, 7, rowsFor(manager, id, reserved = 12, min = 2, max = 7))
                v.setTextViewText(
                    R.id.updated,
                    if (loading) "…" else snap?.let { SimpleDateFormat("HH:mm", Locale.ROOT).format(Date(it.fetchedAt)) } ?: ""
                )
                v.setOnClickPendingIntent(R.id.root, openAppIntent(ctx))
                v.setOnClickPendingIntent(R.id.refresh, refreshIntent(ctx))
                v.setInt(R.id.refresh, "setColorFilter", accent)
                spinner(v, loading, accent)
                manager.updateAppWidget(id, v)
            }
        } catch (_: Exception) {
            // Widget nie die App abstürzen lassen
        }
    }

    /** v2.53: Widget-Textfarbe (übrige Codes/Beträge, Schnellwahl-Zahlen), nur wenn „Eigene Widget-Farben“ an ist; sonst Weiß */
    private fun textColor(prefs: android.content.SharedPreferences): Int {
        if (ownAccentOn(prefs)) AppColors.parseHex(prefs.getString("widgetText", "") ?: "")?.let { return readable(it) }
        return 0xFFFFFFFF.toInt()
    }

    /** v2.55: Standard-Akzentfarbe der Widgets beim Einschalten/Zurücksetzen (Blau) */
    const val DEFAULT_WIDGET_ACCENT = "#0083BD"

    /** v2.55: „Theme zurücksetzen“ – Widget-Farben und Icons auf Standard */
    fun resetPrefs(prefs: android.content.SharedPreferences) {
        prefs.edit()
            .putBoolean("widgetAccentOn", false)
            .putString("widgetAccent", DEFAULT_WIDGET_ACCENT)
            .putString("widgetText", "#FFFFFF")
            .putBoolean("widgetIcons", true)
            .apply()
    }

    /** v2.53: Schalter „Eigene Widget-Farben“; ohne gespeicherten Schalter gilt: an, falls in v2.52 schon eine Farbe gewählt war */
    fun ownAccentOn(prefs: android.content.SharedPreferences): Boolean =
        if (prefs.contains("widgetAccentOn")) prefs.getBoolean("widgetAccentOn", false)
        else !prefs.getString("widgetAccent", "").isNullOrEmpty()

    private fun accentColor(prefs: android.content.SharedPreferences): Int {
        // v2.52/v2.53: eigene Widget-Akzentfarbe, nur wenn der Schalter an ist
        if (ownAccentOn(prefs)) AppColors.parseHex(prefs.getString("widgetAccent", "") ?: "")?.let { return readable(it) }
        // v2.77: eigene Hex-Akzentfarbe der App nur bei eingeschaltetem Schalter „Eigene Farben (Hex)“
        val hex = if (de.valutacheck.ui.HexSwitch.isOn(prefs)) prefs.getString("hexAccent", "") ?: "" else ""
        AppColors.parseHex(hex)?.let { return it.toArgbInt() }
        val i = prefs.getInt("accent", DEFAULT_ACCENT)
        return ThemeOptions.accents.getOrElse(i) { ThemeOptions.accents[DEFAULT_ACCENT] }.second.toArgbInt()
    }

    private fun androidx.compose.ui.graphics.Color.toArgbInt(): Int = toArgb()

    /**
     * v2.63: Eigene Widget-Farbe nur, wenn sie auf dem dunklen Widget-Hintergrund lesbar ist
     * (Kontrast mindestens 3:1 wie in der App), sonst Weiß. Die gespeicherte Farbe bleibt unverändert.
     */
    private fun readable(c: androidx.compose.ui.graphics.Color): Int =
        AppColors.readableOn(c, androidx.compose.ui.graphics.Color.Black, androidx.compose.ui.graphics.Color.White).toArgbInt()

    /** Runder Schnellwahl-Button: dunkle Fläche mit Ring in der Akzentfarbe */
    private fun ringBitmap(accent: Int): Bitmap {
        val size = 138
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val stroke = 6f
        val r = size / 2f - stroke / 2f
        c.drawCircle(size / 2f, size / 2f, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1C1C1E.toInt() })
        c.drawCircle(size / 2f, size / 2f, r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent; style = Paint.Style.STROKE; strokeWidth = stroke
        })
        return bmp
    }

    /** Flagge (Emoji) bzw. farbiger Krypto-Kreis als Bild */
    private fun icon(code: String): Bitmap {
        val size = 72
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val crypto = Currencies.crypto[code]
        if (crypto == null) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size * 0.8f; textAlign = Paint.Align.CENTER }
            val y = size / 2f - (p.descent() + p.ascent()) / 2f
            c.drawText(Currencies.flagFor(code), size / 2f, y, p)
        } else {
            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = crypto.third.toInt() }
            c.drawCircle(size / 2f, size / 2f, size / 2f, bg)
            val sym = CRYPTO_SYMBOLS[code]
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFFFFFF.toInt()
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
                textSize = if (sym != null) size * 0.58f else size * (if (code.length > 3) 0.24f else 0.3f)
            }
            val y = size / 2f - (p.descent() + p.ascent()) / 2f
            c.drawText(sym ?: code.take(4), size / 2f, y, p)
        }
        return bmp
    }
}
