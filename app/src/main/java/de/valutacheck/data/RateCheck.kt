package de.valutacheck.data

import kotlin.math.abs

/**
 * v2.42: Plausibilitätsprüfung neuer Kurse.
 *
 * Weicht ein neuer Kurs stark vom letzten gespeicherten ab (Währungen mehr als 20 %, Krypto mehr als 40 %),
 * wird er nur übernommen, wenn eine zweite Quelle ihn auf 5 % genau bestätigt. Sonst bleibt der alte Kurs
 * und die Währung gilt als „ungeprüft“. Bleibt die Abweichung länger als 24 Stunden bestehen (z. B. echte
 * Abwertung, die nur eine Quelle kennt), wird der neue Kurs trotzdem übernommen.
 *
 * Alle Kurse in „Einheiten je 1 EUR“.
 */
object RateCheck {
    const val FIAT_LIMIT = 0.20
    const val CRYPTO_LIMIT = 0.40
    const val AGREE = 0.05
    const val ACCEPT_AFTER = 24 * 60 * 60 * 1000L

    /** Ungeprüfte Währung: seit wann ([since], ms) und Stand des behaltenen Kurses ([date], z. B. „2026-12-10“) */
    data class Pending(val since: Long, val date: String)

    data class Result(val rates: Map<String, Double>, val pending: Map<String, Pending>)

    private fun deviation(a: Double, b: Double): Double = abs(a / b - 1.0)

    /** Währungen, deren neuer Kurs auffällig vom alten abweicht */
    fun suspicious(
        new: Map<String, Double>,
        old: Map<String, Double>?,
        isCrypto: (String) -> Boolean,
    ): Set<String> {
        if (old == null) return emptySet()
        return new.filter { (code, n) ->
            val o = old[code]
            o != null && o > 0 && n > 0 && o.isFinite() && n.isFinite() &&
                deviation(n, o) > (if (isCrypto(code)) CRYPTO_LIMIT else FIAT_LIMIT)
        }.keys
    }

    /**
     * [second] = Kurse einer zweiten Quelle (nur für auffällige Währungen nötig), [pending] = bisher ungeprüfte.
     * [oldDate] = Stand der alten Kurse.
     */
    fun resolve(
        new: Map<String, Double>,
        old: Map<String, Double>?,
        oldDate: String,
        suspicious: Set<String>,
        second: Map<String, Double>,
        pending: Map<String, Pending>,
        now: Long,
    ): Result {
        if (suspicious.isEmpty() || old == null) return Result(new, emptyMap())
        val rates = new.toMutableMap()
        val stillPending = HashMap<String, Pending>()
        for (code in suspicious) {
            val n = new[code] ?: continue
            val o = old[code] ?: continue
            val s = second[code]
            val confirmed = s != null && s > 0 && deviation(n, s) <= AGREE
            val p = pending[code]
            val longEnough = p != null && now - p.since >= ACCEPT_AFTER
            if (confirmed || longEnough) continue
            rates[code] = o
            stillPending[code] = p ?: Pending(now, oldDate)
        }
        return Result(rates, stillPending)
    }
}
