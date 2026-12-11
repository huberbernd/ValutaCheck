package de.valutacheck.ui

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import de.valutacheck.R
import de.valutacheck.data.Currencies
import de.valutacheck.data.Fmt
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.abs

/** Eine Linie im Kursvergleich: Währung, Linienfarbe (ARGB) und Verlauf in der Zielwährung */
data class ExportLine(val code: String, val color: Int, val points: List<Pair<LocalDate, Double>>)

/**
 * Ergebnis des Kursvergleichs als Bild (PNG): Kopf mit App-Logo, Titel und Zeitraum,
 * Diagramm, Rangliste und Fußzeile mit Quelle und Datum. Hoch- oder Querformat.
 * Gezeichnet direkt mit android.graphics, damit das Bild unabhängig von der Bildschirmgröße gleich aussieht.
 */
object CompareExport {
    private const val BG = 0xFF000000.toInt()
    private const val CARD = 0xFF101010.toInt()
    private const val GRID = 0xFF2E2F33.toInt()
    private const val GRAY = 0xFF9A9A9E.toInt()
    private const val WHITE = 0xFFFFFFFF.toInt()
    private const val UP = 0xFF7FD36B.toInt()
    private const val DOWN = 0xFFFF6B6B.toInt()
    private const val TRACK = 0xFF26272B.toInt()
    private const val LINE = 0xFF1C1C1C.toInt()

    /** Maßstab: 1 „dp“ im Bild = 3 Pixel (Hochformat 1080 px, Querformat 1920 × 1080 px breit) */
    private const val PX = 3f

    fun render(
        ctx: Context,
        portrait: Boolean,
        target: String,
        periodText: String,
        accent: Int,
        lines: List<ExportLine>,
    ): Bitmap {
        val ranked = lines.filter { it.points.size >= 2 }.map { it to pct(it) }.sortedByDescending { it.second }
        val rowH = 30f * PX
        val w: Int
        val h: Int
        if (portrait) {
            w = (360 * PX).toInt()
            h = ((16 + 28 + 34 + 20 + 16 + 220 + 30 + 10 + 14 + 40) * PX + ranked.size * rowH).toInt()
        } else {
            w = (640 * PX).toInt()
            h = (360 * PX).toInt()
        }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(BG)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val pad = 16 * PX
        val logo = 28 * PX
        val top = 16 * PX

        val title = tr(S.COMPARE_VS).replace("%s", target)
        val subtitle = tr(S.CHANGE_PCT) + " · " + periodText
        val source = tr(S.SOURCE) + ": " + tr(S.MARKET) + " · " + tr(S.NO_WARRANTY)
        val today = LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))

        drawLogo(ctx, c, pad, top, logo)
        text(c, p, "ValutaCheck", pad + logo + 10 * PX, top + logo * 0.7f, 16 * PX, WHITE, bold = true)

        if (portrait) {
            var y = top + logo + 34 * PX
            text(c, p, title, pad, y, 21 * PX, WHITE, bold = true, maxWidth = w - 2 * pad)
            y += 20 * PX
            text(c, p, subtitle, pad, y, 13 * PX, GRAY, maxWidth = w - 2 * pad)
            y += 16 * PX
            val chart = RectF(pad, y, w - pad, y + 220 * PX)
            drawChart(c, p, chart, ranked.map { it.first })
            y = chart.bottom + 30 * PX
            text(c, p, tr(S.RANKING), pad, y, 14 * PX, accent, bold = true)
            y += 10 * PX
            drawRanking(c, p, pad, w - pad, y, rowH, ranked)
            y += ranked.size * rowH + 14 * PX
            p.color = LINE
            c.drawRect(0f, y, w.toFloat(), y + PX, p)
            val fy = h - 16 * PX
            text(c, p, source, pad, fy, 10 * PX, GRAY, maxWidth = w - 2 * pad - 70 * PX)
            textRight(c, p, today, w - pad, fy, 10 * PX, GRAY)
        } else {
            // Kopfzeile: Logo, Name, Titel; Zeitraum rechts
            val nameW = measure(p, "ValutaCheck", 16 * PX, true)
            val tx = pad + logo + 10 * PX + nameW + 16 * PX
            val periodW = measure(p, periodText, 12 * PX, false)
            text(c, p, title, tx, top + logo * 0.7f, 16 * PX, WHITE, bold = true, maxWidth = w - pad - periodW - 16 * PX - tx)
            textRight(c, p, periodText, w - pad, top + logo * 0.7f, 12 * PX, GRAY)
            val chart = RectF(pad, top + logo + 14 * PX, pad + 350 * PX, h - 34 * PX)
            drawChart(c, p, chart, ranked.map { it.first })
            val rx = chart.right + 18 * PX
            var y = chart.top + 18 * PX
            text(c, p, tr(S.RANKING), rx, y, 13 * PX, accent, bold = true)
            y += 10 * PX
            drawRanking(c, p, rx, w - pad, y, rowH, ranked)
            val fy = h - 13 * PX
            text(c, p, tr(S.CHANGE_PCT) + " · " + source, pad, fy, 10 * PX, GRAY, maxWidth = w - 2 * pad - 80 * PX)
            textRight(c, p, today, w - pad, fy, 10 * PX, GRAY)
        }
        return bmp
    }

    /**
     * v2.35: Einzelner Chart als Bild – Währungspaar, Zeitraum, aktueller Kurs mit Veränderung,
     * Verlauf (absolute Kurse) und Hoch/Tief/Schnitt. Gleicher Stil wie der Vergleich.
     */
    fun renderSingle(
        ctx: Context,
        portrait: Boolean,
        base: String,
        target: String,
        periodText: String,
        accent: Int,
        points: List<Pair<LocalDate, Double>>,
        decimals: Int,
    ): Bitmap {
        val w: Int
        val h: Int
        if (portrait) {
            w = (360 * PX).toInt()
            h = ((16 + 28 + 34 + 20 + 40 + 16 + 240 + 40 + 40) * PX).toInt()
        } else {
            w = (640 * PX).toInt()
            h = (360 * PX).toInt()
        }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(BG)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val pad = 16 * PX
        val logo = 28 * PX
        val top = 16 * PX
        val values = points.map { it.second }
        val last = values.lastOrNull() ?: 0.0
        val change = if (values.size >= 2 && values.first() != 0.0) (last / values.first() - 1) * 100 else 0.0
        fun num(v: Double) = Fmt.number(v, decimals, fixed = true)
        val title = "$base → $target"
        val rateStr = num(last) + " " + target
        val pctStr = pctText(change)
        val pctColor = if (change >= 0) UP else DOWN
        val stats = listOf(
            tr(S.HIGH) to num(values.maxOrNull() ?: 0.0),
            tr(S.LOW) to num(values.minOrNull() ?: 0.0),
            tr(S.AVG) to num(if (values.isEmpty()) 0.0 else values.average()),
        )
        val source = tr(S.SOURCE) + ": " + tr(S.MARKET) + " · " + tr(S.NO_WARRANTY)
        val today = LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))

        drawLogo(ctx, c, pad, top, logo)
        text(c, p, "ValutaCheck", pad + logo + 10 * PX, top + logo * 0.7f, 16 * PX, WHITE, bold = true)

        if (portrait) {
            var y = top + logo + 34 * PX
            text(c, p, title, pad, y, 21 * PX, WHITE, bold = true, maxWidth = w - 2 * pad)
            y += 20 * PX
            text(c, p, periodText, pad, y, 13 * PX, GRAY, maxWidth = w - 2 * pad)
            y += 34 * PX
            text(c, p, rateStr, pad, y, 24 * PX, WHITE, bold = true, maxWidth = w - 2 * pad - 80 * PX)
            textRight(c, p, pctStr, w - pad, y, 15 * PX, pctColor, bold = true)
            y += 16 * PX
            val chart = RectF(pad, y, w - pad, y + 240 * PX)
            drawSingleChart(c, p, chart, points, accent, decimals)
            y = chart.bottom + 28 * PX
            drawStats(c, p, pad, w - pad, y, stats)
            y += 14 * PX
            p.color = LINE
            c.drawRect(0f, y, w.toFloat(), y + PX, p)
            val fy = h - 16 * PX
            text(c, p, source, pad, fy, 10 * PX, GRAY, maxWidth = w - 2 * pad - 70 * PX)
            textRight(c, p, today, w - pad, fy, 10 * PX, GRAY)
        } else {
            val nameW = measure(p, "ValutaCheck", 16 * PX, true)
            val tx = pad + logo + 10 * PX + nameW + 16 * PX
            val periodW = measure(p, periodText, 12 * PX, false)
            text(c, p, title, tx, top + logo * 0.7f, 16 * PX, WHITE, bold = true, maxWidth = w - pad - periodW - 16 * PX - tx)
            textRight(c, p, periodText, w - pad, top + logo * 0.7f, 12 * PX, GRAY)
            val chart = RectF(pad, top + logo + 14 * PX, pad + 420 * PX, h - 34 * PX)
            drawSingleChart(c, p, chart, points, accent, decimals)
            val rx = chart.right + 18 * PX
            val rr = w - pad
            var y = chart.top + 30 * PX
            text(c, p, rateStr, rx, y, 20 * PX, WHITE, bold = true, maxWidth = rr - rx)
            y += 24 * PX
            text(c, p, pctStr, rx, y, 15 * PX, pctColor, bold = true)
            y += 34 * PX
            stats.forEach { (label, v) ->
                text(c, p, label, rx, y, 12 * PX, GRAY)
                textRight(c, p, v, rr, y, 13 * PX, WHITE, bold = true)
                y += 26 * PX
            }
            val fy = h - 13 * PX
            text(c, p, source, pad, fy, 10 * PX, GRAY, maxWidth = w - 2 * pad - 80 * PX)
            textRight(c, p, today, w - pad, fy, 10 * PX, GRAY)
        }
        return bmp
    }

    private fun drawStats(c: Canvas, p: Paint, left: Float, right: Float, y: Float, stats: List<Pair<String, String>>) {
        val colW = (right - left) / stats.size
        stats.forEachIndexed { i, (label, v) ->
            val x = left + colW * i
            text(c, p, label, x, y - 16 * PX, 11 * PX, GRAY)
            text(c, p, v, x, y, 14 * PX, WHITE, bold = true, maxWidth = colW - 6 * PX)
        }
    }

    private fun drawSingleChart(
        c: Canvas, p: Paint, r: RectF, points: List<Pair<LocalDate, Double>>, accent: Int, decimals: Int,
    ) {
        p.style = Paint.Style.FILL
        p.color = CARD
        c.drawRoundRect(r, 14 * PX, 14 * PX, p)
        if (points.size < 2) return
        val labelW = points.maxOf { measure(p, Fmt.number(it.second, decimals, fixed = true), 10 * PX, false) }
        val area = RectF(r.left + 10 * PX, r.top + 12 * PX, r.right - labelW - 14 * PX, r.bottom - 28 * PX)
        val x0 = points.first().first.toEpochDay()
        val x1 = points.last().first.toEpochDay().coerceAtLeast(x0 + 1)
        val mn = points.minOf { it.second }
        val mx = points.maxOf { it.second }
        val range = (mx - mn).takeIf { it > 0 } ?: (mx.coerceAtLeast(1e-9) * 0.01)
        val lo = mn - range * 0.08
        val hi = mx + range * 0.08
        fun y(v: Double) = (area.bottom - (v - lo) / (hi - lo) * area.height()).toFloat()
        fun x(d: Long) = (area.left + (d - x0).toDouble() / (x1 - x0) * area.width()).toFloat()

        val step = (hi - lo) / 3
        p.strokeWidth = PX * 0.6f
        for (i in 0..3) {
            val v = lo + step * i
            p.color = GRID
            p.style = Paint.Style.STROKE
            c.drawLine(area.left, y(v), area.right, y(v), p)
            p.style = Paint.Style.FILL
            text(c, p, Fmt.number(v, decimals, fixed = true), area.right + 6 * PX, y(v) + 3.5f * PX, 10 * PX, GRAY)
        }
        val first = LocalDate.ofEpochDay(x0)
        val span = x1 - x0
        val fmt = DateTimeFormatter.ofPattern(
            when {
                span > 3 * 365 -> "yyyy"
                span > 120 -> "MM.yy"
                else -> "dd.MM."
            }
        )
        p.style = Paint.Style.FILL
        for (i in 0..3) {
            val d = first.plusDays(span * i / 3)
            val label = d.format(fmt)
            val tw = measure(p, label, 10 * PX, false)
            val lx = (x(d.toEpochDay()) - tw / 2).coerceIn(area.left, area.right - tw)
            text(c, p, label, lx, r.bottom - 10 * PX, 10 * PX, GRAY)
        }
        // Fläche unter der Linie, leicht in Akzentfarbe
        val path = Path()
        points.forEachIndexed { i, (d, v) ->
            val px = x(d.toEpochDay()); val py = y(v)
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        val fill = Path(path).apply {
            lineTo(x(points.last().first.toEpochDay()), area.bottom)
            lineTo(x(points.first().first.toEpochDay()), area.bottom)
            close()
        }
        p.style = Paint.Style.FILL
        p.color = (accent and 0x00FFFFFF) or 0x22000000
        c.drawPath(fill, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 2.2f * PX
        p.strokeCap = Paint.Cap.ROUND
        p.strokeJoin = Paint.Join.ROUND
        p.color = accent
        c.drawPath(path, p)
        p.style = Paint.Style.FILL
        val (ld, lv) = points.last()
        c.drawCircle(x(ld.toEpochDay()), y(lv), 3.2f * PX, p)
    }

    private fun pct(l: ExportLine): Double = (l.points.last().second / l.points.first().second - 1) * 100

    private fun pctText(v: Double, digits: Int = 1): String {
        val f = java.text.DecimalFormat(if (digits <= 0) "0" else "0." + "0".repeat(digits), Fmt.symbols)
        val s = f.format(abs(v))
        val zero = s.all { it == '0' || !it.isDigit() }
        return (if (zero) "±" else if (v > 0) "+" else "−") + s + " %"
    }

    private fun drawLogo(ctx: Context, c: Canvas, x: Float, y: Float, size: Float) {
        val d = ContextCompat.getDrawable(ctx, R.mipmap.ic_launcher) ?: return
        c.save()
        val clip = Path().apply { addRoundRect(RectF(x, y, x + size, y + size), size * 0.24f, size * 0.24f, Path.Direction.CW) }
        c.clipPath(clip)
        d.setBounds(x.toInt(), y.toInt(), (x + size).toInt(), (y + size).toInt())
        d.draw(c)
        c.restore()
    }

    private fun drawChart(c: Canvas, p: Paint, r: RectF, lines: List<ExportLine>) {
        p.style = Paint.Style.FILL
        p.color = CARD
        c.drawRoundRect(r, 14 * PX, 14 * PX, p)
        if (lines.isEmpty()) return
        val area = RectF(r.left + 10 * PX, r.top + 12 * PX, r.right - 50 * PX, r.bottom - 28 * PX)
        val pctLines = lines.map { l ->
            val f = l.points.first().second
            l to l.points.map { it.first.toEpochDay() to (it.second / f - 1) * 100 }
        }
        val x0 = pctLines.minOf { it.second.first().first }
        val x1 = pctLines.maxOf { it.second.last().first }.coerceAtLeast(x0 + 1)
        val all = pctLines.flatMap { s -> s.second.map { it.second } } + 0.0
        val mn = all.min()
        val mx = all.max()
        val range = (mx - mn).takeIf { it > 0 } ?: 1.0
        val lo = mn - range * 0.08
        val hi = mx + range * 0.08
        fun y(v: Double) = (area.bottom - (v - lo) / (hi - lo) * area.height()).toFloat()
        fun x(d: Long) = (area.left + (d - x0).toDouble() / (x1 - x0) * area.width()).toFloat()

        // Gitter und Y-Achse
        val step = (hi - lo) / 3
        val digits = if (step >= 3) 0 else if (step >= 0.3) 1 else 2
        p.strokeWidth = PX * 0.6f
        for (i in 0..3) {
            val v = lo + step * i
            p.color = GRID
            p.style = Paint.Style.STROKE
            c.drawLine(area.left, y(v), area.right, y(v), p)
            p.style = Paint.Style.FILL
            text(c, p, pctText(v, digits), area.right + 6 * PX, y(v) + 3.5f * PX, 10 * PX, GRAY)
        }
        // 0-%-Linie gestrichelt
        p.style = Paint.Style.STROKE
        p.color = 0x66FFFFFF
        p.strokeWidth = PX * 0.8f
        p.pathEffect = DashPathEffect(floatArrayOf(4 * PX, 4 * PX), 0f)
        c.drawLine(area.left, y(0.0), area.right, y(0.0), p)
        p.pathEffect = null

        // X-Achse
        val first = LocalDate.ofEpochDay(x0)
        val span = x1 - x0
        val fmt = DateTimeFormatter.ofPattern(
            when {
                span > 3 * 365 -> "yyyy"
                span > 120 -> "MM.yy"
                else -> "dd.MM."
            }
        )
        p.style = Paint.Style.FILL
        for (i in 0..3) {
            val d = first.plusDays(span * i / 3)
            val label = d.format(fmt)
            val tw = measure(p, label, 10 * PX, false)
            val lx = (x(d.toEpochDay()) - tw / 2).coerceIn(area.left, area.right - tw)
            text(c, p, label, lx, r.bottom - 10 * PX, 10 * PX, GRAY)
        }

        // Linien
        p.style = Paint.Style.STROKE
        p.strokeWidth = 2.2f * PX
        p.strokeCap = Paint.Cap.ROUND
        p.strokeJoin = Paint.Join.ROUND
        pctLines.forEach { (l, s) ->
            p.color = l.color
            val path = Path()
            s.forEachIndexed { i, (d, v) -> if (i == 0) path.moveTo(x(d), y(v)) else path.lineTo(x(d), y(v)) }
            c.drawPath(path, p)
        }
        p.style = Paint.Style.FILL
        pctLines.forEach { (l, s) ->
            p.color = l.color
            val (d, v) = s.last()
            c.drawCircle(x(d), y(v), 3.2f * PX, p)
        }
    }

    private fun drawRanking(
        c: Canvas, p: Paint, left: Float, right: Float, top: Float, rowH: Float,
        ranked: List<Pair<ExportLine, Double>>,
    ) {
        if (ranked.isEmpty()) return
        val maxAbs = ranked.maxOf { abs(it.second) }.coerceAtLeast(0.1)
        ranked.forEachIndexed { i, (l, v) ->
            val cy = top + rowH * i + rowH / 2
            p.style = Paint.Style.FILL
            p.color = l.color
            c.drawCircle(left + 4.5f * PX, cy, 4.5f * PX, p)
            drawCurrencyIcon(c, p, l.code, left + 16 * PX, cy, 22 * PX)
            text(c, p, l.code, left + 44 * PX, cy + 5 * PX, 14 * PX, WHITE, bold = true)
            val pctStr = pctText(v)
            textRight(c, p, pctStr, right, cy + 5 * PX, 14 * PX, if (v >= 0) UP else DOWN, bold = true)
            // Balken von der Mitte aus
            val bl = left + 92 * PX
            val br = right - 74 * PX
            if (br > bl) {
                val bh = 7 * PX
                p.color = TRACK
                c.drawRoundRect(RectF(bl, cy - bh / 2, br, cy + bh / 2), bh / 2, bh / 2, p)
                val mid = (bl + br) / 2
                val len = (abs(v) / maxAbs * (br - bl) / 2).toFloat().coerceAtLeast(bh)
                p.color = if (v >= 0) UP else DOWN
                val rect = if (v >= 0) RectF(mid, cy - bh / 2, mid + len, cy + bh / 2) else RectF(mid - len, cy - bh / 2, mid, cy + bh / 2)
                c.drawRoundRect(rect, bh / 2, bh / 2, p)
            }
        }
    }

    /** Flagge (Emoji) bzw. farbiger Kreis mit Symbol für Kryptowährungen */
    private fun drawCurrencyIcon(c: Canvas, p: Paint, code: String, x: Float, cy: Float, size: Float) {
        val crypto = Currencies.crypto[code]
        if (crypto == null) {
            p.textSize = size * 0.8f
            p.typeface = Typeface.DEFAULT
            p.color = WHITE
            c.drawText(Currencies.flagFor(code), x, cy + size * 0.3f, p)
        } else {
            p.color = crypto.third.toInt()
            c.drawCircle(x + size / 2, cy, size / 2, p)
            val sym = CRYPTO_SYMBOLS[code] ?: code.take(3)
            p.color = WHITE
            p.typeface = Typeface.DEFAULT_BOLD
            p.textSize = if (CRYPTO_SYMBOLS[code] != null) size * 0.55f else size * 0.3f
            val tw = p.measureText(sym)
            c.drawText(sym, x + size / 2 - tw / 2, cy + p.textSize * 0.36f, p)
        }
    }

    private fun measure(p: Paint, s: String, size: Float, bold: Boolean): Float {
        p.textSize = size
        p.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        return p.measureText(s)
    }

    private fun text(
        c: Canvas, p: Paint, s: String, x: Float, y: Float, size: Float, color: Int,
        bold: Boolean = false, maxWidth: Float = Float.MAX_VALUE,
    ) {
        p.style = Paint.Style.FILL
        p.textSize = size
        p.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        p.color = color
        var t = s
        if (p.measureText(t) > maxWidth) {
            while (t.isNotEmpty() && p.measureText("$t…") > maxWidth) t = t.dropLast(1)
            t = "$t…"
        }
        c.drawText(t, x, y, p)
    }

    private fun textRight(c: Canvas, p: Paint, s: String, right: Float, y: Float, size: Float, color: Int, bold: Boolean = false) {
        val tw = measure(p, s, size, bold)
        text(c, p, s, right - tw, y, size, color, bold)
    }

    private fun fileName(): String =
        "ValutaCheck-Chart-" + java.time.LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".png"

    /** Bild für das Teilen in den Cache schreiben (im Hintergrund aufrufen) */
    fun writeShareFile(ctx: Context, bmp: Bitmap): android.net.Uri {
        val dir = File(ctx.cacheDir, "exports").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }   // alte Exporte aufräumen
        val f = File(dir, fileName())
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", f)
    }

    /** Bild über das Android-Teilen-Menü weitergeben (WhatsApp, Mail, …) */
    fun share(ctx: Context, uri: android.net.Uri) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(send, tr(S.SHARE)))
    }

    /** Bild in die Galerie speichern (Bilder/ValutaCheck). true = gespeichert */
    fun saveToGallery(ctx: Context, bmp: Bitmap): Boolean = runCatching {
        val name = fileName()
        if (Build.VERSION.SDK_INT >= 29) {
            val resolver = ctx.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/ValutaCheck")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IOException("insert")
            resolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                ?: throw IOException("stream")
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } else {
            @Suppress("DEPRECATION")
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "ValutaCheck")
            dir.mkdirs()
            val f = File(dir, name)
            f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            MediaScannerConnection.scanFile(ctx, arrayOf(f.path), arrayOf("image/png"), null)
        }
        true
    }.getOrDefault(false)
}
