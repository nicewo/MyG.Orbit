package com.mygtech.orbit

import org.junit.Assert.assertEquals
import org.junit.Test

class PanelTest {
    @Test fun dilKoduTurkceYazilir() {
        assertEquals("Türkçe", dilAdi("tr", "Turkish", "Ses", 1))
        assertEquals("İngilizce", dilAdi("en", null, "Ses", 1))
    }

    @Test fun bilinmeyenDildeIzAdiYoksaSira() {
        assertEquals("Yorum", dilAdi("qaa", "Yorum", "Ses", 1))
        assertEquals("Ses 1", dilAdi(null, null, "Ses", 1))
        assertEquals("Altyazı 2", dilAdi("und", "", "Altyazı", 2))
    }

    @Test fun adsizVeAyniAdliIzler() {
        val izler = listOf(Iz(0, 0, null, null), Iz(1, 0, "tr", null), Iz(2, 0, "tr", null))
        assertEquals(listOf("Ses 1", "Türkçe 1", "Türkçe 2"), izAdlari(izler, "Ses"))
    }

    @Test fun ayniYukseklikTekSatir() {
        val izler = listOf(720, 1080, 720, -1).mapIndexed { i, y -> Iz(0, i, null, null, y) }
        assertEquals(listOf(1080, 720), yukseklikler(izler))
    }

    @Test fun tekSecenekliVeBosBaslikGizlenir() {
        val b = listOf(Baslik("Boş", emptyList()), Baslik("Tek", listOf(Secenek("a", true))),
            Baslik("İki", listOf(Secenek("a", false), Secenek("b", true))))
        assertEquals(listOf("İki"), gorunenler(b).map { it.ad })
        assertEquals("b", gorunenler(b)[0].deger)
    }
}
