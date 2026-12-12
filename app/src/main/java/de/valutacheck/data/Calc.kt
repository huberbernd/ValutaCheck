package de.valutacheck.data

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** Einfacher Rechner mit Punkt-vor-Strich. Operatoren: + − × ÷ */
object Expr {
    const val PLUS = '+'
    const val MINUS = '−'
    const val TIMES = '×'
    const val DIV = '÷'

    fun isOp(c: Char) = c == PLUS || c == MINUS || c == TIMES || c == DIV

    fun hasOps(s: String) = s.any { isOp(it) }

    fun evaluate(input: String): Double? {
        if (input.isEmpty()) return 0.0
        val nums = ArrayList<Double>()
        val ops = ArrayList<Char>()
        val sb = StringBuilder()
        for (ch in input) {
            if (isOp(ch)) {
                nums.add(sb.toString().toDoubleOrNull() ?: return null)
                sb.clear()
                ops.add(ch)
            } else {
                sb.append(ch)
            }
        }
        if (sb.isNotEmpty()) {
            nums.add(sb.toString().toDoubleOrNull() ?: return null)
        } else if (ops.isNotEmpty()) {
            ops.removeAt(ops.lastIndex) // Operator am Ende ignorieren
        }
        if (nums.isEmpty()) return 0.0

        val n2 = ArrayList<Double>()
        val o2 = ArrayList<Char>()
        n2.add(nums[0])
        for (i in ops.indices) {
            val b = nums[i + 1]
            when (ops[i]) {
                TIMES -> n2[n2.lastIndex] = n2[n2.lastIndex] * b
                DIV -> {
                    if (b == 0.0) return null
                    n2[n2.lastIndex] = n2[n2.lastIndex] / b
                }
                else -> {
                    n2.add(b)
                    o2.add(ops[i])
                }
            }
        }
        var r = n2[0]
        for (i in o2.indices) r = if (o2[i] == PLUS) r + n2[i + 1] else r - n2[i + 1]
        return if (r.isFinite()) r else null
    }
}

object Fmt {
    private var cachedLocale: Locale? = null
    private var cachedSymbols: DecimalFormatSymbols = DecimalFormatSymbols(Locale.US)

    /**
     * Zahlenzeichen passend zur App-Sprache (de: 1.234,56 · ru: 1 234,56 · en: 1,234.56).
     * Immer lateinische Ziffern; Sprachen mit eigenen Ziffern nutzen das englische Format.
     */
    val symbols: DecimalFormatSymbols
        get() {
            val loc = de.valutacheck.ui.I18n.numberLocale
            if (loc != cachedLocale) {
                var sy = DecimalFormatSymbols.getInstance(loc)
                if (sy.zeroDigit != '0') sy = DecimalFormatSymbols(Locale.ENGLISH)
                cachedSymbols = sy
                cachedLocale = loc
            }
            return cachedSymbols
        }

    /** Dezimaltrennzeichen für Anzeige und Tastenfeld */
    val decimalSep: Char get() = symbols.decimalSeparator
    private val groupSep: Char get() = symbols.groupingSeparator

    /**
     * Nachkommastellen für die Anzeige: grundsätzlich genau die Einstellung.
     * Nur wenn der Wert mit dieser Einstellung als 0 erschiene (z. B. 0,0000123 BTC bei 4 Stellen),
     * werden so viele Stellen gezeigt, dass 3 gültige Ziffern sichtbar sind.
     * (Vorher bekamen alle Werte unter 1 mindestens 4 gültige Ziffern – die Einstellung wirkte
     * dadurch z. B. bei BTC oder GBP nicht.)
     */
    fun effectiveDecimals(v: Double, decimals: Int): Int {
        val a = kotlin.math.abs(v)
        if (a == 0.0 || a >= 1.0 || !a.isFinite()) return decimals
        // Bei 0 Nachkommastellen bekommen alle Werte unter 1 gültige Ziffern
        // (sonst würde 0,4 als „0,4“, 0,6 aber als „1“ erscheinen)
        if (decimals > 0) {
            val rounded = BigDecimal(a).setScale(decimals, RoundingMode.HALF_UP)
            if (rounded.signum() != 0) return decimals
        }
        val lead = kotlin.math.ceil(-kotlin.math.log10(a)).toInt()
        return maxOf(decimals, (lead + 2).coerceAtMost(12))
    }

    /**
     * 23136.85781 -> "23.136,8578" (de) bzw. "23,136.8578" (en).
     * [fixed] = immer genau die eingestellten Nachkommastellen zeigen (1,0830 statt 1,083).
     */
    fun number(v: Double, decimals: Int, fixed: Boolean = false, wholeNoComma: Boolean = false): String {
        val df = DecimalFormat("#,##0", symbols)
        val max = effectiveDecimals(v, decimals)
        df.maximumFractionDigits = max
        // [wholeNoComma]: gerundet nur Nullen hinter dem Komma -> "3" statt "3,00"
        val whole = wholeNoComma && v.isFinite() &&
            BigDecimal(v).setScale(max, RoundingMode.HALF_UP).stripTrailingZeros().scale() <= 0
        df.minimumFractionDigits = if (fixed && !whole) minOf(decimals, max) else 0
        df.roundingMode = RoundingMode.HALF_UP
        return df.format(v)
    }

    /** Rohwert für die Eingabezeile, ohne Tausendertrennzeichen */
    fun plain(v: Double, decimals: Int): String {
        if (!v.isFinite()) return "0"
        val s = BigDecimal(v).setScale(effectiveDecimals(v, decimals), RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
        return if (s == "-0") "0" else s
    }

    /**
     * Blasse Platzhalter-Nullen hinter der Eingabe, damit die aktive Zeile so viele Nachkommastellen
     * zeigt wie die Einstellung: "100" -> ",000", "100.5" -> "00" (bei 3 Stellen).
     * Nur für eine einzelne Zahl (nicht im Rechnermodus mit Operatoren), sonst "".
     */
    fun inputPlaceholder(expr: String, decimals: Int, wholeNoComma: Boolean = false): String {
        if (decimals <= 0 || expr.isEmpty() || Expr.hasOps(expr)) return ""
        val dot = expr.indexOf('.')
        // Ganze Zahl ("1", "100") ohne Komma lassen, wenn so eingestellt
        if (dot < 0 && wholeNoComma) return ""
        return if (dot < 0) decimalSep + "0".repeat(decimals)
        else "0".repeat((decimals - (expr.length - dot - 1)).coerceAtLeast(0))
    }

    /** Eingabe "12345.5+300" -> "12.345,5 + 300" (de) – intern bleibt immer der Punkt */
    fun input(expr: String): String {
        val out = StringBuilder()
        val tok = StringBuilder()
        fun flush() {
            if (tok.isNotEmpty()) {
                out.append(group(tok.toString()))
                tok.clear()
            }
        }
        for (c in expr) {
            if (Expr.isOp(c)) {
                flush()
                out.append(' ').append(c).append(' ')
            } else {
                tok.append(c)
            }
        }
        flush()
        return out.toString().trimEnd()
    }

    private fun group(t: String): String {
        val neg = t.startsWith("-")
        val body = t.removePrefix("-")
        val dot = body.indexOf('.')
        val intPart = if (dot >= 0) body.substring(0, dot) else body
        val frac = if (dot >= 0) decimalSep + body.substring(dot + 1) else ""
        val grouped = intPart.reversed().chunked(3).joinToString(groupSep.toString()).reversed()
        return (if (neg) "-" else "") + grouped + frac
    }
}
