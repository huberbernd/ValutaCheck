package de.waehrungsrechner.data

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap

/**
 * Dauerhafter Speicher für historische Kurse: je Datum und Währung „Einheiten je 1 EUR“.
 * Vergangene Kurse ändern sich nicht – einmal geladen, nie wieder laden.
 * Daraus lässt sich jedes Währungspaar berechnen (target / base).
 */
class HistoryStore private constructor(private val file: File) {

    /** Datum (yyyy-MM-dd) -> Währung -> Einheiten je 1 EUR */
    private val data = ConcurrentHashMap<String, ConcurrentHashMap<String, Double>>()

    /** Erstes Datum mit Kursdaten je Kryptowährung */
    private val firstDates = ConcurrentHashMap<String, LocalDate>()

    @Volatile private var dirty = false

    init {
        load()
    }

    fun get(date: LocalDate, code: String): Double? = data[date.toString()]?.get(code)

    /** Kurse eines Tages speichern – der heutige Tag wird nicht dauerhaft gespeichert (ändert sich noch) */
    fun put(date: LocalDate, values: Map<String, Double>) {
        if (!date.isBefore(LocalDate.now())) return
        val m = data.getOrPut(date.toString()) { ConcurrentHashMap() }
        for ((k, v) in values) {
            if (k in Currencies.codes && v > 0 && v.isFinite()) m[k] = v
        }
        dirty = true
    }

    fun firstDate(code: String): LocalDate? = firstDates[code]

    fun setFirstDate(code: String, date: LocalDate) {
        firstDates[code] = date
        dirty = true
    }

    /** Änderungen auf den Speicher schreiben (sicher über eine temporäre Datei) */
    @Synchronized
    fun save() {
        if (!dirty) return
        dirty = false
        // Obergrenze: älteste Tage verwerfen (werden bei Bedarf neu geladen), damit die Datei nicht endlos wächst
        if (data.size > MAX_DAYS) {
            data.keys.sorted().take(data.size - MAX_DAYS).forEach { data.remove(it) }
        }
        try {
            val root = JSONObject()
            val days = JSONObject()
            for ((d, m) in data) {
                val o = JSONObject()
                for ((k, v) in m) o.put(k, v)
                days.put(d, o)
            }
            root.put("v", 1)
            root.put("days", days)
            val first = JSONObject()
            for ((k, v) in firstDates) first.put(k, v.toString())
            root.put("first", first)
            val tmp = File(file.parentFile, file.name + ".tmp")
            tmp.writeText(root.toString())
            if (!tmp.renameTo(file)) {
                file.delete()
                tmp.renameTo(file)
            }
        } catch (_: Exception) {
            dirty = true
        }
    }

    private fun load() {
        try {
            if (!file.exists()) return
            val root = JSONObject(file.readText())
            val days = root.optJSONObject("days") ?: JSONObject()
            val dk = days.keys()
            while (dk.hasNext()) {
                val d = dk.next()
                val o = days.getJSONObject(d)
                val m = ConcurrentHashMap<String, Double>()
                val ck = o.keys()
                while (ck.hasNext()) {
                    val c = ck.next()
                    m[c] = o.getDouble(c)
                }
                data[d] = m
            }
            val first = root.optJSONObject("first")
            if (first != null) {
                val fk = first.keys()
                while (fk.hasNext()) {
                    val c = fk.next()
                    runCatching { firstDates[c] = LocalDate.parse(first.getString(c)) }
                }
            }
        } catch (_: Exception) {
            // beschädigte Datei: neu beginnen
            data.clear()
            firstDates.clear()
        }
    }

    companion object {
        /** Höchstens so viele Tage speichern (ca. 1–3 MB) */
        private const val MAX_DAYS = 1500

        @Volatile private var instance: HistoryStore? = null

        fun get(ctx: Context): HistoryStore =
            instance ?: synchronized(this) {
                instance ?: HistoryStore(File(ctx.applicationContext.filesDir, "history_v1.json"))
                    .also { instance = it }
            }
    }
}
