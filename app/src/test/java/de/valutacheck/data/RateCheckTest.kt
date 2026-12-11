package de.valutacheck.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RateCheckTest {
    private val crypto = setOf("BTC")
    private fun isCrypto(c: String) = c in crypto
    private val old = mapOf("USD" to 1.08, "TRY" to 37.0, "BTC" to 0.000023)

    @Test
    fun normalChangesAreNotSuspicious() {
        val new = mapOf("USD" to 1.09, "TRY" to 38.5, "BTC" to 0.000027)
        assertTrue(RateCheck.suspicious(new, old, ::isCrypto).isEmpty())
    }

    @Test
    fun bigJumpWithoutConfirmationKeepsOldRate() {
        val new = mapOf("USD" to 1.09, "TRY" to 370.0, "BTC" to 0.000023)
        val sus = RateCheck.suspicious(new, old, ::isCrypto)
        assertEquals(setOf("TRY"), sus)
        val r = RateCheck.resolve(new, old, "2026-12-10", sus, emptyMap(), emptyMap(), 1_000L)
        assertEquals(37.0, r.rates["TRY"]!!, 1e-9)
        assertEquals("2026-12-10", r.pending["TRY"]!!.date)
        assertEquals(1.09, r.rates["USD"]!!, 1e-9)
    }

    @Test
    fun secondSourceConfirmsJump() {
        val new = mapOf("TRY" to 50.0)
        val sus = RateCheck.suspicious(new, old, ::isCrypto)
        val r = RateCheck.resolve(new, old, "d", sus, mapOf("TRY" to 49.0), emptyMap(), 1_000L)
        assertEquals(50.0, r.rates["TRY"]!!, 1e-9)
        assertTrue(r.pending.isEmpty())
    }

    @Test
    fun cryptoHasWiderLimit() {
        val new = mapOf("BTC" to 0.000030) // +30 %
        assertTrue(RateCheck.suspicious(new, old, ::isCrypto).isEmpty())
    }

    @Test
    fun acceptedAfter24Hours() {
        val new = mapOf("TRY" to 50.0)
        val sus = RateCheck.suspicious(new, old, ::isCrypto)
        val pending = mapOf("TRY" to RateCheck.Pending(0L, "d"))
        val r = RateCheck.resolve(new, old, "d", sus, emptyMap(), pending, RateCheck.ACCEPT_AFTER + 1)
        assertEquals(50.0, r.rates["TRY"]!!, 1e-9)
        assertTrue(r.pending.isEmpty())
    }

    @Test
    fun keepsFirstSeenTime() {
        val new = mapOf("TRY" to 50.0)
        val sus = RateCheck.suspicious(new, old, ::isCrypto)
        val pending = mapOf("TRY" to RateCheck.Pending(500L, "x"))
        val r = RateCheck.resolve(new, old, "d", sus, emptyMap(), pending, 1_000L)
        assertEquals(500L, r.pending["TRY"]!!.since)
    }
}
