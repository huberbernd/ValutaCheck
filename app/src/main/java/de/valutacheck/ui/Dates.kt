package de.valutacheck.ui

import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * v2.76: Datum im Format der gewählten Sprache (bei „Systemsprache“ mit dem Land des Geräts),
 * z. B. 30.11.2026 (de), 11/30/2026 (en-US), 30/11/2026 (en-GB), 2026/11/30 (ja).
 * Die Uhrzeit bleibt überall HH:mm.
 */
object Dates {
    private val patterns = ConcurrentHashMap<String, String>()
    private val formatters = ConcurrentHashMap<String, DateTimeFormatter>()

    private fun locale(): Locale = I18n.numberLocale

    private fun fallback(skeleton: String): String = when (skeleton) {
        "ddMM" -> "dd.MM."
        "MMyy" -> "MM.yy"
        "yyyy" -> "yyyy"
        else -> "dd.MM.yyyy"
    }

    /** Muster für ein Skelett, z. B. „ddMMyyyy“ → „dd.MM.yyyy“ bzw. „MM/dd/yyyy“ */
    fun pattern(skeleton: String): String {
        val l = locale()
        return patterns.getOrPut(l.toLanguageTag() + "|" + skeleton) {
            runCatching { android.text.format.DateFormat.getBestDateTimePattern(l, skeleton) }
                .getOrNull()?.takeIf { it.isNotBlank() } ?: fallback(skeleton)
        }
    }

    fun formatter(skeleton: String): DateTimeFormatter {
        val l = locale()
        return formatters.getOrPut(l.toLanguageTag() + "|" + skeleton) {
            runCatching { DateTimeFormatter.ofPattern(pattern(skeleton), l) }
                .getOrElse { DateTimeFormatter.ofPattern(fallback(skeleton), l) }
        }
    }

    /** Volles Datum, z. B. 30.11.2026 */
    val date: DateTimeFormatter get() = formatter("ddMMyyyy")

    /** Tag und Monat, z. B. 30.11. */
    val dayMonth: DateTimeFormatter get() = formatter("ddMM")

    /** Monat und Jahr (Chart-Achse), z. B. 11.26 */
    val monthYear: DateTimeFormatter get() = formatter("MMyy")

    /** Datum und Uhrzeit einer Zeitangabe in Millisekunden, z. B. „30.11.2026 14:05“ */
    fun dateTime(ms: Long, sep: String = " "): String {
        val z = java.time.Instant.ofEpochMilli(ms).atZone(java.time.ZoneId.systemDefault())
        return z.format(date) + sep + z.format(TIME)
    }

    /** Tag, Monat und Uhrzeit, z. B. „30.11. 14:05“ */
    fun dayMonthTime(ms: Long, sep: String = " "): String {
        val z = java.time.Instant.ofEpochMilli(ms).atZone(java.time.ZoneId.systemDefault())
        return z.format(dayMonth) + sep + z.format(TIME)
    }

    /** Tag, Monat, Komma, Uhrzeit für ZonedDateTime/LocalDateTime, z. B. „30.11., 14:05“ */
    val dayMonthCommaTime: DateTimeFormatter
        get() = java.time.format.DateTimeFormatterBuilder().append(dayMonth).appendLiteral(", ").append(TIME).toFormatter(locale())

    val TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)

    /** Reihenfolge von Tag, Monat, Jahr im vollen Datum, z. B. "dmy" oder "mdy" oder "ymd" */
    fun order(): String {
        val p = pattern("ddMMyyyy")
        return listOf('d' to p.indexOf('d'), 'm' to p.indexOf('M'), 'y' to p.indexOf('y'))
            .filter { it.second >= 0 }
            .sortedBy { it.second }
            .joinToString("") { it.first.toString() }
            .takeIf { it.length == 3 } ?: "dmy"
    }

    /**
     * Eingabehinweis im Format der Sprache, aus den übersetzten Buchstaben von DATE_FORMAT
     * (z. B. „TT.MM.JJJJ“ → „TT.MM.JJJJ“ bzw. für en-US „MM/DD/YYYY“).
     */
    fun inputHint(): String {
        val raw = tr(S.DATE_FORMAT)
        val parts = raw.split('.').filter { it.isNotBlank() }
        if (parts.size != 3) return raw
        val (dd, mm, yy) = parts
        val p = pattern("ddMMyyyy").replace("‏", "").replace("‎", "")
        val sb = StringBuilder()
        var i = 0
        while (i < p.length) {
            val c = p[i]
            var j = i
            while (j < p.length && p[j] == c) j++
            when (c) {
                'd' -> sb.append(dd)
                'M', 'L' -> sb.append(mm)
                'y' -> sb.append(yy)
                '\'' -> {}
                else -> sb.append(p, i, j)
            }
            i = j
        }
        return sb.toString()
    }
}
