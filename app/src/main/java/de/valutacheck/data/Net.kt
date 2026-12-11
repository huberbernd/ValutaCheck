package de.valutacheck.data

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

/**
 * v2.32: Netzwerk-Antworten nur bis zu einer Höchstgröße lesen.
 * Ein fehlerhafter oder manipulierter Server kann so den Speicher nicht füllen.
 */
object Net {
    /** Höchstgröße einer Text-Antwort (Kurse, Kursverläufe, Kryptopreise, Update-Prüfung) */
    const val MAX_TEXT_BYTES = 5L * 1024 * 1024

    /** Höchstgröße der Update-APK (heute ca. 3 MB) */
    const val MAX_APK_BYTES = 60L * 1024 * 1024

    /** Liest [input] als UTF-8-Text; wirft IOException, sobald mehr als [max] Bytes ankommen */
    fun readText(input: InputStream, max: Long = MAX_TEXT_BYTES): String {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        var total = 0L
        input.use { s ->
            while (true) {
                val n = s.read(buf)
                if (n < 0) break
                total += n
                if (total > max) throw IOException("Antwort zu groß (> $max Bytes)")
                out.write(buf, 0, n)
            }
        }
        return out.toString("UTF-8")
    }
}
