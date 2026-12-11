package de.valutacheck.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Zustand der Update-Karte beim Installieren direkt aus der App */
sealed interface InstallState {
    data object Idle : InstallState
    /** [total] = -1, solange die Größe unbekannt ist */
    data class Loading(val version: String, val done: Long, val total: Long) : InstallState
    data class Ready(val version: String, val file: File) : InstallState
    data class Failed(val version: String) : InstallState
}

/**
 * v2.21 (nur GitHub-Version): lädt die APK des neuesten Releases selbst herunter
 * (cache/updates/, kein Downloads-Ordner) und öffnet dann das Installationsfenster von Android.
 * Android verlangt immer einen Tipp auf „Aktualisieren“ und beim ersten Mal die Erlaubnis
 * „Unbekannte Apps installieren“. Ein automatischer Neustart nach dem Update ist nicht möglich.
 */
object UpdateInstaller {
    private const val PREFS = "update_check"
    private const val KEY_PENDING = "pending_install"   // Datei, die nach der Erlaubnis installiert wird

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    private val _state = MutableStateFlow<InstallState>(InstallState.Idle)
    val state: StateFlow<InstallState> = _state

    /** Nur echte APK-Adressen werden in der App geladen, sonst öffnet die Karte wie bisher den Browser */
    fun isApkUrl(url: String): Boolean = url.substringBefore('?').endsWith(".apk", ignoreCase = true)

    private fun clean(v: String) = v.trim().trimStart('v', 'V').replace(Regex("[^0-9A-Za-z._-]"), "")
    private fun dir(ctx: Context) = File(ctx.cacheDir, "updates")
    private fun fileFor(ctx: Context, version: String) = File(dir(ctx), "ValutaCheck-" + clean(version) + ".apk")
    private fun tempFor(ctx: Context, version: String) = File(dir(ctx), "laedt-" + clean(version) + ".apk")

    /**
     * Beim Anzeigen der Karte: fertig geladene Datei wiedererkennen, Reste löschen
     * (alte Versionen nach erfolgreichem Update, abgebrochene Downloads).
     */
    fun refresh(ctx: Context, info: UpdateInfo?, currentVersion: String) {
        if (_state.value is InstallState.Loading) return
        val keep = info?.let { fileFor(ctx, it.version) }
        dir(ctx).listFiles()?.forEach { f ->
            val v = f.name.removePrefix("ValutaCheck-").removePrefix("laedt-").removeSuffix(".apk")
            val stale = f.name.startsWith("laedt-") || !UpdateCheck.isNewer(v, currentVersion) ||
                (keep != null && f != keep)
            if (stale) f.delete()
        }
        _state.value = when {
            info != null && keep != null && keep.isFile && keep.length() > 0 -> InstallState.Ready(info.version, keep)
            info != null && (_state.value as? InstallState.Failed)?.version == info.version -> _state.value
            else -> InstallState.Idle
        }
    }

    /** Download starten; danach öffnet sich das Installationsfenster von selbst */
    fun start(ctx: Context, info: UpdateInfo, currentCode: Long, allowHint: String) {
        if (job?.isActive == true) return
        val app = ctx.applicationContext
        job = scope.launch {
            val target = fileFor(app, info.version)
            val temp = tempFor(app, info.version)
            _state.value = InstallState.Loading(info.version, 0, -1)
            try {
                dir(app).mkdirs()
                download(info.url, temp, info.version)
                // Prüfen: wirklich ValutaCheck und neuer als die installierte Version
                @Suppress("DEPRECATION")
                val pi = app.packageManager.getPackageArchiveInfo(temp.path, 0)
                    ?: throw IOException("keine gültige APK")
                val code = if (Build.VERSION.SDK_INT >= 28) pi.longVersionCode else @Suppress("DEPRECATION") pi.versionCode.toLong()
                if (pi.packageName != app.packageName || code <= currentCode) throw IOException("falsche APK")
                target.delete()
                if (!temp.renameTo(target)) throw IOException("umbenennen")
                _state.value = InstallState.Ready(info.version, target)
                withContext(Dispatchers.Main) { install(app, allowHint) }
            } catch (e: CancellationException) {
                temp.delete()
                _state.value = InstallState.Idle
                throw e
            } catch (e: Exception) {
                temp.delete()
                _state.value = InstallState.Failed(info.version)
            }
        }
    }

    /** Laufenden Download abbrechen (Karte während des Ladens angetippt) */
    fun cancel() {
        job?.cancel()
    }

    private suspend fun download(url: String, out: File, version: String) {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.instanceFollowRedirects = true   // GitHub leitet auf seinen Dateiserver weiter (https -> https)
            c.connectTimeout = 15_000
            c.readTimeout = 30_000
            c.setRequestProperty("User-Agent", "ValutaCheck-Android")
            if (c.responseCode !in 200..299) throw IOException("HTTP " + c.responseCode)
            val total = c.contentLengthLong
            // v2.32: Größenlimit für die APK (angekündigt und tatsächlich geladen)
            if (total > Net.MAX_APK_BYTES) throw IOException("APK zu groß")
            var done = 0L
            var lastShown = 0L
            c.inputStream.use { input ->
                FileOutputStream(out).use { output ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        kotlin.coroutines.coroutineContext.ensureActive()
                        val n = input.read(buf)
                        if (n < 0) break
                        output.write(buf, 0, n)
                        done += n
                        if (done > Net.MAX_APK_BYTES || (total > 0 && done > total)) throw IOException("APK zu groß")
                        val now = System.currentTimeMillis()
                        if (now - lastShown >= 120) {
                            lastShown = now
                            _state.value = InstallState.Loading(version, done, total)
                        }
                    }
                }
            }
            if (total > 0 && done != total) throw IOException("unvollständig")
            _state.value = InstallState.Loading(version, done, if (total > 0) total else done)
        } finally {
            c.disconnect()
        }
    }

    /**
     * Installationsfenster öffnen. Fehlt noch die Erlaubnis „Unbekannte Apps installieren“,
     * öffnet sich zuerst die Android-Seite dafür; nach der Rückkehr geht es in [onResume] weiter.
     */
    fun install(ctx: Context, allowHint: String) {
        val s = _state.value as? InstallState.Ready ?: return
        if (!s.file.isFile) {
            _state.value = InstallState.Idle
            return
        }
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!ctx.packageManager.canRequestPackageInstalls()) {
            // gemerkt in den Einstellungen: Android beendet die App manchmal beim Erteilen der Erlaubnis
            prefs.edit().putString(KEY_PENDING, s.file.path).apply()
            runCatching {
                android.widget.Toast.makeText(ctx, allowHint, android.widget.Toast.LENGTH_LONG).show()
                ctx.startActivity(
                    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.packageName))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
            return
        }
        prefs.edit().remove(KEY_PENDING).apply()
        openInstaller(ctx, s.file)
    }

    /** App wieder im Vordergrund: wurde gerade die Erlaubnis erteilt, sofort installieren */
    fun onResume(ctx: Context) {
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val path = prefs.getString(KEY_PENDING, null) ?: return
        if (!ctx.packageManager.canRequestPackageInstalls()) return
        prefs.edit().remove(KEY_PENDING).apply()
        val f = File(path)
        if (f.isFile) openInstaller(ctx, f)
    }

    private fun openInstaller(ctx: Context, file: File) {
        runCatching {
            val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file)
            ctx.startActivity(
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, "application/vnd.android.package-archive")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
