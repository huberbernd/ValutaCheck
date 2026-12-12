package de.valutacheck.data

import de.valutacheck.ui.I18n
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/** Tests für Rechner, Zahlenformat und Datumsangaben (laufen in GitHub Actions mit) */
class CalcTest {

    @Before
    fun setUp() {
        I18n.lang = "de"
    }

    private fun eval(s: String) = Expr.evaluate(
        s.replace('+', Expr.PLUS).replace('-', Expr.MINUS).replace('*', Expr.TIMES).replace('/', Expr.DIV)
    )

    @Test
    fun punktVorStrich() {
        assertEquals(14.0, eval("2+3*4")!!, 1e-9)
        assertEquals(1.0, eval("10/4-1.5")!!, 1e-9)
        assertEquals(7.0, eval("10-6/2")!!, 1e-9)
    }

    @Test
    fun sonderfaelle() {
        assertNull(eval("5/0"))
        assertEquals(5.0, eval("5+")!!, 1e-9)        // Operator am Ende wird ignoriert
        assertEquals(0.0, Expr.evaluate("")!!, 1e-9)
        assertNull(Expr.evaluate("1..2"))
    }

    @Test
    fun zahlenformatDeutsch() {
        assertEquals("1.234,5", Fmt.number(1234.5, 2))
        assertEquals("1.234,50", Fmt.number(1234.5, 2, fixed = true))
        assertEquals("12.345,5 + 300", Fmt.input("12345.5" + Expr.PLUS + "300"))
    }

    @Test
    fun nachkommastellen() {
        assertEquals(4, Fmt.effectiveDecimals(1.5, 4))
        assertEquals(4, Fmt.effectiveDecimals(0.25, 4))
        // würde bei 4 Stellen als 0 erscheinen -> 3 gültige Ziffern
        assertEquals("0.0000123", Fmt.plain(0.0000123, 4))
        // 0 Nachkommastellen: Werte unter 1 einheitlich mit gültigen Ziffern
        assertEquals("0.4", Fmt.plain(0.4, 0))
        assertEquals("0.6", Fmt.plain(0.6, 0))
        assertEquals("3", Fmt.plain(2.5, 0))
    }

    @Test
    fun datumVereinheitlichen() {
        assertEquals("2026-12-08", normalizeDate("2026-12-08T00:00:00"))
        assertEquals("2026-12-08", normalizeDate("08.12.2026"))
        assertEquals("2026-12-08", normalizeDate("12/08/2026"))      // TCMB: Monat zuerst
        assertEquals("2026-12-08", normalizeDate("08 Dec 2026 #238")) // ČNB
        assertEquals("2026-12-08", normalizeDate("Tue, 08 Dec 2026 10:00:00 +0000"))
        assertEquals("unbekannt", normalizeDate("unbekannt"))
    }

    @Test
    fun platzhalterNachkommastellen() {
        assertEquals(",000", Fmt.inputPlaceholder("100", 3))
        assertEquals("00", Fmt.inputPlaceholder("100.5", 3))
        assertEquals("000", Fmt.inputPlaceholder("100.", 3))
        assertEquals("", Fmt.inputPlaceholder("100.1234", 3))
        assertEquals("", Fmt.inputPlaceholder("100", 0))
        assertEquals("", Fmt.inputPlaceholder("100" + Expr.PLUS + "5", 3))
        assertEquals("", Fmt.inputPlaceholder("100", 3, wholeNoComma = true))
        assertEquals("00", Fmt.inputPlaceholder("100.5", 3, wholeNoComma = true))
        assertEquals("3", Fmt.number(2.999999, 2, fixed = true, wholeNoComma = true))
        assertEquals("3,10", Fmt.number(3.1, 2, fixed = true, wholeNoComma = true).replace(".", ","))
    }

    @Test
    fun updateVersionVergleich() {
        assertEquals(true, UpdateCheck.isNewer("v2.10", "2.09"))
        assertEquals(true, UpdateCheck.isNewer("2.09.1", "2.09"))
        assertEquals(false, UpdateCheck.isNewer("v2.09", "2.09"))
        assertEquals(false, UpdateCheck.isNewer("v2.08", "2.09"))
        assertEquals(true, UpdateCheck.isNewer("v3.0", "2.99"))
    }
}
