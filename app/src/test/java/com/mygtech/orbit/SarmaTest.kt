package com.mygtech.orbit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SarmaTest {
    private val sure = 3_600_000L
    private var hedef = -1L
    private var toplam = 0L
    private var sariyor = false
    private val s = Sarma().apply { dinleyici = { h, t, sr -> hedef = h; toplam = t; sariyor = sr } }

    private fun tek(yon: Int, simdi: Long, konum: Long, uzunluk: Long = sure) {
        s.bas(yon, false, simdi, konum, uzunluk, true); s.birak(simdi)
    }

    @Test fun sureBicimi() {
        assertEquals("1:02:09", sureYaz(3_729_000))
        assertEquals("4:05", sureYaz(245_999))
        assertEquals("0:00", sureYaz(-5_000))
        assertEquals("1:00:00", sureYaz(3_600_000))
    }

    @Test fun bitisSaatiHesabi() {
        val utc = java.util.TimeZone.getTimeZone("UTC")
        val an = 22 * 3_600_000L // 22:00
        assertEquals("23:40", bitisSaati(an, 0, 6_000_000, utc))
        assertEquals("00:10", bitisSaati(an, 600_000, 8_400_000, utc)) // gece yarısını aşar
        assertEquals("22:00", bitisSaati(an, 10_000, 5_000, utc))
        assertEquals("01:00", saatYaz(an, java.util.TimeZone.getTimeZone("GMT+03:00")))
    }

    @Test fun tekBasis() {
        tek(1, 0, 100_000)
        assertEquals(10_000L, toplam); assertEquals(true, sariyor)
        assertEquals(110_000L, s.uygula(350))
        assertEquals(false, sariyor)
        assertNull(s.uygula(1_000))
    }

    @Test fun cokBasisHedeftenDevamEderVeBirKezAtlar() {
        tek(1, 0, 100_000)
        assertNull(s.uygula(349))
        tek(1, 300, 100_300)
        assertNull(s.uygula(350))
        tek(1, 600, 100_600)
        assertEquals(30_000L, toplam)
        assertEquals(130_000L, s.uygula(950))
    }

    @Test fun geriSarma() {
        tek(-1, 0, 100_000); tek(-1, 100, 100_000)
        assertEquals(-20_000L, toplam)
        assertEquals(80_000L, s.uygula(450))
    }

    @Test fun basiliTutunceAdimBuyur() {
        s.bas(1, false, 0, 0, sure, true)
        s.bas(1, true, 500, 0, sure, true); assertEquals(20_000L, hedef)
        s.bas(1, true, 550, 0, sure, true); assertEquals(20_000L, hedef) // sık tekrar sayılmaz
        s.bas(1, true, 1_000, 0, sure, true); assertEquals(40_000L, hedef)
        s.bas(1, true, 3_000, 0, sure, true); assertEquals(100_000L, hedef)
        assertNull(s.uygula(5_000)) // tuş hâlâ basılı
        s.birak(5_000)
        assertNull(s.uygula(5_349))
        assertEquals(100_000L, s.uygula(5_350))
    }

    @Test fun sinirlar() {
        tek(-1, 0, 4_000)
        assertEquals(0L, s.uygula(350))
        tek(1, 1_000, 55_000, 60_000)
        assertEquals(58_000L, s.uygula(1_350))
    }

    @Test fun canliVeSarilamayan() {
        s.bas(1, false, 0, 5_000, sure, false)
        s.bas(1, false, 0, 5_000, -1, true)
        assertEquals(-1L, hedef)
        assertNull(s.uygula(1_000))
    }
}
