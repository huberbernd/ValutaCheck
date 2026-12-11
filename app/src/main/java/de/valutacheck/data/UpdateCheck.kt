package de.valutacheck.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Neuere Version auf GitHub: Datum (yyyy-MM-dd) und Adresse zum Herunterladen */
data class UpdateInfo(val version: String, val date: String, val url: String)

/**
 * Update-Hinweis (nur GitHub-Version): fragt höchstens einmal am Tag das neueste
 * GitHub-Release ab. Keine Daten außer der normalen Web-Anfrage werden gesendet.
 * Ohne Internet oder ohne eingetragenes Repository passiert nichts.
 */
object UpdateCheck {
    private const val PREFS = "update_check"
    private const val DAY_MS = 24L * 60 * 60 * 1000

    private val _info = MutableStateFlow<UpdateInfo?>(null)
    val info: StateFlow<UpdateInfo?> = _info

    /** true, solange gerade nachgesehen wird (Karte zeigt dann einen Ladekreis) */
    private val _checking = MutableStateFlow(false)
    val checking: StateFlow<Boolean> = _checking

    /** true, wenn [tag] (z. B. "v2.10") neuer ist als [current] (z. B. "2.09") */
    fun isNewer(tag: String, current: String): Boolean {
        fun parts(v: String) = v.trim().trimStart('v', 'V').split('.', '-', '_')
            .map { p -> p.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }
        val a = parts(tag)
        val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    /** [repo] im Format "besitzer/name", [current] = eigene versionName */
    suspend fun check(context: Context, repo: String, current: String, force: Boolean = false) {
        if (repo.isBlank()) return
        if (_checking.value) return
        _checking.value = true
        try {
            checkInner(context, repo, current, force)
        } finally {
            _checking.value = false
        }
    }

    private suspend fun checkInner(context: Context, repo: String, current: String, force: Boolean) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        // zuletzt gefundenes Ergebnis sofort zeigen (auch offline)
        fun fromCache(): UpdateInfo? {
            val v = prefs.getString("version", null) ?: return null
            if (!isNewer(v, current)) return null
            return UpdateInfo(v, prefs.getString("date", "") ?: "", prefs.getString("url", "") ?: "")
        }
        _info.value = fromCache()

        val now = System.currentTimeMillis()
        // sonst höchstens einmal am Tag; Antippen der Karte („force“) sieht sofort nach
        if (!force && now - prefs.getLong("last", 0L) in 0 until DAY_MS) return

        val fetched = withContext(Dispatchers.IO) {
            runCatching {
                val c = URL("https://api.github.com/repos/$repo/releases/latest").openConnection() as HttpURLConnection
                try {
                    c.connectTimeout = 10_000
                    c.readTimeout = 10_000
                    c.setRequestProperty("Accept", "application/vnd.github+json")
                    c.setRequestProperty("User-Agent", "ValutaCheck-Android")
                    if (c.responseCode != 200) return@runCatching null
                    if (c.contentLengthLong > Net.MAX_TEXT_BYTES) return@runCatching null
                    val j = JSONObject(Net.readText(c.inputStream))
                    val tag = j.optString("tag_name")
                    if (tag.isEmpty()) return@runCatching null
                    // direkt die APK, sonst die Release-Seite
                    val assets = j.optJSONArray("assets")
                    var apk = ""
                    if (assets != null) for (i in 0 until assets.length()) {
                        val a = assets.getJSONObject(i)
                        if (a.optString("name").endsWith(".apk", ignoreCase = true)) {
                            apk = a.optString("browser_download_url"); break
                        }
                    }
                    UpdateInfo(
                        version = tag,
                        date = j.optString("published_at").take(10),
                        url = apk.ifEmpty { j.optString("html_url") }
                    )
                } finally {
                    c.disconnect()
                }
            }.getOrNull()
        } ?: return   // Fehler/offline: morgen bzw. beim nächsten Start erneut versuchen

        prefs.edit()
            .putLong("last", now)
            .putString("version", fetched.version)
            .putString("date", fetched.date)
            .putString("url", fetched.url)
            .apply()
        _info.value = fromCache()
    }
}
