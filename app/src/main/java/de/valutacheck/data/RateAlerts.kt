package de.valutacheck.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import de.valutacheck.MainActivity
import de.valutacheck.R

import de.valutacheck.ui.I18n
import de.valutacheck.ui.S
import de.valutacheck.ui.tr
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import kotlin.concurrent.thread
import kotlin.math.abs

/**
 * v2.38: Kursalarm. Bedingung für das Paar „1 [base] = x [target]“.
 * [type]: [ABOVE] steigt über / [BELOW] fällt unter [value], [PCT] = Änderung um mindestens [value] % in 24 Std.
 */
data class RateAlert(
    val id: Long,
    val base: String,
    val target: String,
    val type: Int,
    val value: Double,
    val once: Boolean = true,
    val enabled: Boolean = true,
    /** Kurs beim Anlegen (Vergleichswert für ± %, solange es noch keine 24 Std. alten Werte gibt) */
    val createdRate: Double = 0.0,
    /** Zeitpunkt der letzten Meldung (0 = nie) */
    val firedAt: Long = 0L,
    /** „Erneut in 1 Tag“: bis dahin keine Meldung */
    val snoozeUntil: Long = 0L,
    /** Kursproben der letzten gut 24 Std. (Zeit, Kurs) für die ± %-Bedingung */
    val samples: List<Pair<Long, Double>> = emptyList(),
    /** v2.42: Bedingung erfüllt, aber Benachrichtigungen sind aus – Alarm bleibt aktiv und meldet, sobald es geht */
    val waiting: Boolean = false,
    /** v2.54 (Krypto, „Nur einmal“ aus): erst wieder melden, wenn die Bedingung zwischendurch nicht erfüllt war */
    val armed: Boolean = true,
) {
    companion object {
        const val ABOVE = 0
        const val BELOW = 1
        const val PCT = 2
    }
}

object RateAlerts {
    const val MAX = 20
    private const val PREFS = "rate_alerts"
    private const val KEY = "list"
    private const val CHANNEL = "rate_alerts"
    private const val JOB_ID = 3801
    /** Prüfabstand im Hintergrund (Android erlaubt mindestens 15 Min.; 30 Min. schont Akku und CoinGecko) */
    private const val INTERVAL = 30 * 60 * 1000L
    private const val DAY = 24 * 60 * 60 * 1000L
    const val ACTION_SNOOZE = "de.valutacheck.alert.SNOOZE"
    const val EXTRA_ID = "alert_id"

    private val _alerts = MutableStateFlow<List<RateAlert>?>(null)

    /** Für die Oberfläche: alle Alarme (beim ersten Aufruf aus dem Speicher geladen) */
    fun flow(ctx: Context): StateFlow<List<RateAlert>?> {
        if (_alerts.value == null) _alerts.value = load(ctx)
        return _alerts
    }

    @Synchronized
    fun load(ctx: Context): List<RateAlert> = try {
        val arr = JSONArray(prefs(ctx).getString(KEY, "[]") ?: "[]")
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val s = o.optJSONArray("s") ?: JSONArray()
            RateAlert(
                id = o.getLong("id"),
                base = o.getString("b"),
                target = o.getString("t"),
                type = o.getInt("type"),
                value = o.getDouble("v"),
                once = o.optBoolean("once", true),
                enabled = o.optBoolean("on", true),
                createdRate = o.optDouble("cr", 0.0),
                firedAt = o.optLong("fired", 0L),
                snoozeUntil = o.optLong("snooze", 0L),
                samples = (0 until s.length()).map { j -> s.getJSONArray(j).let { it.getLong(0) to it.getDouble(1) } },
                waiting = o.optBoolean("wait", false),
                armed = o.optBoolean("armed", true),
            )
        }
    } catch (_: Exception) {
        emptyList()
    }

    @Synchronized
    private fun store(ctx: Context, list: List<RateAlert>) {
        val arr = JSONArray()
        list.forEach { a ->
            val s = JSONArray()
            a.samples.forEach { (t, r) -> s.put(JSONArray().put(t).put(r)) }
            arr.put(
                JSONObject()
                    .put("id", a.id).put("b", a.base).put("t", a.target).put("type", a.type).put("v", a.value)
                    .put("once", a.once).put("on", a.enabled).put("cr", a.createdRate)
                    .put("fired", a.firedAt).put("snooze", a.snoozeUntil).put("s", s).put("wait", a.waiting).put("armed", a.armed)
            )
        }
        prefs(ctx).edit().putString(KEY, arr.toString()).apply()
        _alerts.value = list
        schedule(ctx, list)
    }

    private fun prefs(ctx: Context) = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Neu anlegen oder (gleiche id) ersetzen. false = Höchstzahl erreicht */
    @Synchronized
    fun put(ctx: Context, alert: RateAlert): Boolean {
        val list = load(ctx)
        val i = list.indexOfFirst { it.id == alert.id }
        if (i < 0 && list.size >= MAX) return false
        store(ctx, if (i < 0) list + alert else list.toMutableList().also { it[i] = alert })
        return true
    }

    @Synchronized
    fun remove(ctx: Context, id: Long) = store(ctx, load(ctx).filter { it.id != id })

    @Synchronized
    fun setEnabled(ctx: Context, id: Long, on: Boolean) =
        store(ctx, load(ctx).map {
            if (it.id == id) it.copy(enabled = on, snoozeUntil = 0L, firedAt = if (on) 0L else it.firedAt, waiting = false, armed = true) else it
        })

    // ---------- Prüfen ----------

    /**
     * Nach jedem Laden der Kurse (App, Widget oder Hintergrund-Prüfung) aufgerufen.
     * [rates] = Einheiten je 1 EUR, wie im [RateSnapshot]. [unchecked] = Währungen mit ungeprüftem Kurs (v2.42):
     * Paare damit lösen nicht aus.
     */
    @Synchronized
    fun check(ctx: Context, rates: Map<String, Double>, unchecked: Set<String> = emptySet()) {
        val app = ctx.applicationContext
        val list = load(app)
        if (list.none { it.enabled }) return
        // v2.42: Nur als ausgelöst zählen, wenn die Meldung auch gezeigt werden kann
        val deliverable = canDeliver(app)
        val now = System.currentTimeMillis()
        val today = LocalDate.now().toEpochDay()
        val fired = mutableListOf<Pair<RateAlert, Double>>()
        val updated = list.map { a ->
            if (!a.enabled) return@map a
            if (a.base in unchecked || a.target in unchecked) return@map a
            val b = rates[a.base] ?: return@map a
            val t = rates[a.target] ?: return@map a
            if (b <= 0 || t <= 0) return@map a
            val rate = t / b
            // Proben nur für ± %: höchstens alle 20 Min. eine, nichts älter als 26 Std.
            val samples = if (a.type == RateAlert.PCT) {
                val kept = a.samples.filter { now - it.first in 0..(26 * 60 * 60 * 1000L) }
                if (kept.isEmpty() || now - kept.last().first >= 20 * 60 * 1000L) kept + (now to rate) else kept
            } else a.samples
            val met = when (a.type) {
                RateAlert.ABOVE -> rate >= a.value
                RateAlert.BELOW -> rate <= a.value
                else -> pctChange(a.copy(samples = samples), rate, now)?.let { abs(it) >= a.value } ?: false
            }
            val firedToday = a.firedAt > 0 &&
                java.time.Instant.ofEpochMilli(a.firedAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay() == today
            // v2.54: Krypto ändert sich fast live -> bei wiederholten Alarmen jedes neue Erreichen melden
            // (nach einer Meldung erst wieder, wenn die Bedingung zwischendurch nicht erfüllt war).
            // Währungen (Notenbank, einmal pro Werktag) weiter höchstens einmal am Tag.
            val crypto = isCryptoPair(a)
            val repeatOk = when {
                a.once -> true
                crypto -> a.armed
                else -> !firedToday
            }
            val canFire = met && now >= a.snoozeUntil && repeatOk
            if (canFire && deliverable) {
                fired += a to rate
                a.copy(samples = samples, firedAt = now, enabled = !a.once, snoozeUntil = 0L, waiting = false, armed = false)
            } else a.copy(samples = samples, waiting = canFire, armed = if (!met) true else a.armed)
        }
        if (updated != list) store(app, updated)
        if (fired.isNotEmpty()) {
            loadLanguage(app)
            fired.forEach { (a, rate) -> notify(app, a, rate, pctChange(a, rate, now)) }
        }
    }

    fun isCryptoPair(a: RateAlert): Boolean = Currencies.isCrypto(a.base) || Currencies.isCrypto(a.target)

    /** Änderung in % gegenüber dem Kurs vor etwa 24 Std. (sonst gegenüber dem Kurs beim Anlegen) */
    fun pctChange(a: RateAlert, rate: Double, now: Long = System.currentTimeMillis()): Double? {
        val ref = a.samples.filter { now - it.first >= 20 * 60 * 60 * 1000L }.maxByOrNull { it.first }?.second
            ?: a.createdRate.takeIf { it > 0 }
            ?: return null
        return (rate / ref - 1) * 100
    }

    /** Im Hintergrund ist die App-Sprache noch nicht gesetzt */
    private fun loadLanguage(ctx: Context) {
        I18n.lang = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE).getString("language", "system") ?: "system"
    }

    // ---------- Texte ----------

    fun decimalsFor(v: Double): Int = when {
        v >= 1000 -> 2
        v >= 1 -> 4
        else -> 6
    }

    /** v2.49: nur die Bedingung, ohne Paar (Liste im Glocken-Fenster) */
    fun condition(a: RateAlert): String = when (a.type) {
        RateAlert.ABOVE -> tr(S.ALERT_ABOVE) + " " + Fmt.number(a.value, decimalsFor(a.value))
        RateAlert.BELOW -> tr(S.ALERT_BELOW) + " " + Fmt.number(a.value, decimalsFor(a.value))
        else -> "± " + Fmt.number(a.value, 1) + " % " + tr(S.ALERT_IN_24H)
    }

    fun describe(a: RateAlert): String = a.base + " → " + a.target + " · " + condition(a)

    // ---------- Benachrichtigung ----------

    fun canNotify(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /**
     * v2.42: Kann eine Alarm-Meldung wirklich erscheinen? Erlaubnis (ab Android 13), Benachrichtigungen der App
     * und der Kanal „Kursalarme“ dürfen nicht ausgeschaltet sein.
     */
    fun canDeliver(ctx: Context): Boolean {
        if (!canNotify(ctx)) return false
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return false
        if (!nm.areNotificationsEnabled()) return false
        val ch = nm.getNotificationChannel(CHANNEL)
        return ch == null || ch.importance != NotificationManager.IMPORTANCE_NONE
    }

    /**
     * v2.75: Name des Kanals „Kursalarme“ in den Android-Einstellungen folgt der App-Sprache.
     * Android übernimmt einen neuen Namen, wenn der Kanal mit gleicher ID erneut angelegt wird.
     */
    fun refreshChannelName(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        val ch = nm.getNotificationChannel(CHANNEL) ?: return
        val name = tr(S.ALERTS)
        if (ch.name?.toString() != name) {
            runCatching { nm.createNotificationChannel(NotificationChannel(CHANNEL, name, ch.importance)) }
        }
    }

    private fun notify(ctx: Context, a: RateAlert, rate: Double, pct: Double?) {
        if (!canNotify(ctx)) return
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(NotificationChannel(CHANNEL, tr(S.ALERTS), NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(
            ctx, a.id.toInt(),
            Intent(ctx, MainActivity::class.java)
                .setAction("de.valutacheck.alert.OPEN." + a.id)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(MainActivity.EXTRA_SHORTCUT, "chart:" + a.base + ":" + a.target),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val snooze = PendingIntent.getBroadcast(
            ctx, a.id.toInt(),
            Intent(ctx, AlertActionReceiver::class.java).setAction(ACTION_SNOOZE).putExtra(EXTRA_ID, a.id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        var body = "1 " + a.base + " = " + Fmt.number(rate, decimalsFor(rate)) + " " + a.target
        if (pct != null) {
            body += " (" + (if (pct >= 0) "+" else "−") + Fmt.number(abs(pct), 2) + " %" +
                (if (a.type == RateAlert.PCT) " " + tr(S.ALERT_IN_24H) else "") + ")"
        }
        val n = android.app.Notification.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_notif_alert)
            .setContentTitle(describe(a))
            .setContentText(body)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(android.app.Notification.CATEGORY_RECOMMENDATION)
            .addAction(android.app.Notification.Action.Builder(null as android.graphics.drawable.Icon?, tr(S.ALERT_OPEN_CHART), open).build())
            .addAction(android.app.Notification.Action.Builder(null as android.graphics.drawable.Icon?, tr(if (isCryptoPair(a)) S.ALERT_SNOOZE_HOUR else S.ALERT_SNOOZE), snooze).build())
            .build()
        runCatching { nm.notify(a.id.toInt(), n) }
    }

    /**
     * „Erneut in 1 Tag“ (Krypto v2.54: „Erneut in 1 Std.“): Alarm bleibt bzw. wird wieder aktiv,
     * meldet sich aber frühestens nach der Pause – dann auch, wenn die Bedingung noch erfüllt ist.
     */
    @Synchronized
    fun snooze(ctx: Context, id: Long) {
        store(ctx, load(ctx).map {
            if (it.id == id) it.copy(
                enabled = true, armed = true,
                snoozeUntil = System.currentTimeMillis() + if (isCryptoPair(it)) 60 * 60 * 1000L else DAY
            ) else it
        })
        ctx.getSystemService(NotificationManager::class.java)?.cancel(id.toInt())
    }

    // ---------- Hintergrund-Prüfung (JobScheduler: wartet auf Netz, beachtet Doze, übersteht Neustarts) ----------

    fun schedule(ctx: Context, list: List<RateAlert> = load(ctx)) {
        val js = ctx.getSystemService(JobScheduler::class.java) ?: return
        if (list.none { it.enabled }) {
            js.cancel(JOB_ID)
            return
        }
        if (js.getPendingJob(JOB_ID) != null) return
        val job = JobInfo.Builder(JOB_ID, ComponentName(ctx, AlertJobService::class.java))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPeriodic(INTERVAL)
            .setPersisted(true)
            .build()
        runCatching { js.schedule(job) }
    }

    /** Kurse laden (prüft dabei die Alarme, siehe [RatesRepository.fetch]) */
    internal fun runCheck(ctx: Context) {
        val prefs = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)
        val source = RateSources.normalize(prefs.getString("source", RateSources.MARKET))
        runBlocking {
            withTimeoutOrNull(60_000L) {
                runCatching { RatesRepository(ctx, fast = true).fetch(source) }
            }
        }
    }
}

class AlertJobService : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        thread(name = "rate-alerts") {
            try {
                RateAlerts.runCheck(applicationContext)
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean = true
}

/** Aktion „Erneut in 1 Tag“ in der Benachrichtigung */
class AlertActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == RateAlerts.ACTION_SNOOZE) {
            RateAlerts.snooze(context, intent.getLongExtra(RateAlerts.EXTRA_ID, -1L))
        }
    }
}
