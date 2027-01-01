package com.mygtech.orbit

import org.junit.Assert.*
import org.junit.Test

class VideoListesiTest {
    private val l = VideoListesi()
    private fun v(u: String, ana: Boolean = false, tur: String? = null) = Video(u, emptyMap(), tur, ana)
    private fun urller() = l.sirali().map { it.url }

    @Test fun tekrarUrl() {
        assertTrue(l.ekle(Video("a.mp4", mapOf("Referer" to "r"), "hls", true, "c"), 0))
        l.ekle(v("b.mp4", ana = true), 1)
        assertFalse(l.ekle(v("a.mp4"), 2))
        assertEquals(2, l.sayi)
        assertEquals(Video("a.mp4", mapOf("Referer" to "r"), "hls", true, "c"), l.sirali()[0])
    }

    @Test fun ucSaniyeKurali() {
        l.adresDegisti("https://x/1", 0)
        l.ekle(v("eski.mp4"), 1000); l.ekle(v("yeni.mp4"), 2000)
        l.adresDegisti("https://x/2", 5000)
        assertEquals(listOf("yeni.mp4"), urller())
    }

    @Test fun arsivdenDonus() {
        l.adresDegisti("https://x/1", 0); l.ekle(v("bir.mp4"), 0)
        l.adresDegisti("https://x/2", 10000); assertEquals(0, l.sayi)
        l.ekle(v("iki.mp4"), 10000)
        l.adresDegisti("https://x/1", 20000)
        assertEquals(listOf("bir.mp4"), urller())
        l.temizle(); l.adresDegisti("https://x/2", 30000); assertEquals(0, l.sayi)
    }

    @Test fun diyezDegisimi() {
        l.adresDegisti("https://x/1", 0); l.ekle(v("a.mp4"), 0)
        l.adresDegisti("https://x/1#yorum", 10000)
        assertEquals(listOf("a.mp4"), urller())
    }

    @Test fun siralama() {
        l.ekle(v("https://x/dosya1.mp4"), 0); l.ekle(v("https://x/a.m3u8?t=1"), 1); l.ekle(v("https://x/akis", tur = "dash"), 2)
        l.ekle(v("https://x/ana.mp4", ana = true), 3); l.ekle(v("https://x/dosya2.mp4"), 4)
        assertEquals(listOf("ana.mp4", "akis", "a.m3u8?t=1", "dosya2.mp4", "dosya1.mp4"), urller().map { it.removePrefix("https://x/") })
    }

    @Test fun onIkiSiniri() {
        for (i in 1..12) l.ekle(v("$i.mp4"), i.toLong())
        l.ekle(v("1.mp4"), 13); l.ekle(v("13.mp4"), 14)
        assertEquals(12, l.sayi)
        assertTrue("1.mp4" in urller()); assertFalse("2.mp4" in urller())
    }
}
