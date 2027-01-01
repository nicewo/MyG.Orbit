package com.mygtech.orbit

import org.junit.Assert.*
import org.junit.Test

class DinleyiciTest {
    private fun m(url: String) = """{"k":"akis","url":"$url","tur":"hls","ana":true,"c":"ab12"}"""

    private fun y(url: String, ad: String = "Türkçe", dil: String = "tr") =
        """{"k":"yazi","url":"$url","ad":"$ad","dil":"$dil","c":"ab12","y":false}"""

    @Test fun altyazi() {
        assertEquals(Altyazi("https://x/a.vtt", "Türkçe", "tr", "ab12"), Dinleyici.yaziCoz(y("https://x/a.vtt")))
        listOf("blob:https://x/1", "javascript:alert(1)", "data:text/vtt,a", "https://x/" + "a".repeat(3991)).forEach { assertNull(it, Dinleyici.yaziCoz(y(it))) }
        val uzun = Dinleyici.yaziCoz(y("https://x/a", "a".repeat(61), "d".repeat(13)))!!
        assertEquals(60, uzun.ad.length)
        assertEquals("", uzun.dil)
    }

    @Test fun altyaziSiniri() {
        val l = Altyazilar()
        repeat(25) { l.ekle(Altyazi("https://x/$it", "", "", "ab12")) }
        assertEquals(20, l.al("ab12").size)
        assertTrue(l.al("baska").isEmpty())
        assertTrue(l.al(null).isEmpty())
    }

    @Test fun parcaliAltyazi() {
        val l = Altyazilar()
        l.ekle(Altyazi("https://x/iz", "", "tr", "ab12"))
        repeat(8) { l.ekle(Altyazi("https://x/$it", "", "", "ab12", true)) }
        assertEquals(9, l.al("ab12").size)
        repeat(3) { l.ekle(Altyazi("https://x/p$it", "", "", "ab12", true)) }
        assertEquals(listOf("https://x/iz"), l.al("ab12").map { it.url })
    }

    @Test fun gecerliMesaj() {
        assertEquals(Video("https://x/akis", emptyMap(), "hls", true, "ab12"), Dinleyici.coz(m("https://x/akis")))
        assertEquals(Video("http://x/v", emptyMap()), Dinleyici.coz("""{"k":"akis","url":"http://x/v","tur":null,"ana":false}"""))
    }

    @Test fun bozukJson() {
        listOf(null, "", "{bozuk", "[1]", "5", """{"k":"baska","url":"https://x"}""", """{"k":"akis"}""", """{"k":"akis","url":5}""").forEach { assertNull(it, Dinleyici.coz(it)) }
    }

    @Test fun httpDisiRed() {
        listOf("javascript:alert(1)", "blob:https://x/1", "data:text/plain,a", "file:///a", "/goreli").forEach { assertNull(it, Dinleyici.coz(m(it))) }
    }

    @Test fun uzunUrl() {
        assertNotNull(Dinleyici.coz(m("https://x/" + "a".repeat(3990))))
        assertNull(Dinleyici.coz(m("https://x/" + "a".repeat(3991))))
    }

    private fun d(src: String, sure: String = "60", drm: Boolean = false) =
        """{"k":"durum","c":"ab12","t":12.5,"sure":$sure,"oynuyor":true,"src":"$src","drm":$drm}"""

    @Test fun esleme() {
        val liste = listOf(Video("https://x/genel", emptyMap()), Video("https://x/cerceve", emptyMap(), cerceve = "ab12"))
        fun esle(src: String, l: List<Video> = liste) = Dinleyici.esle(Dinleyici.durumCoz(d(src))!!, l)?.url
        assertEquals("https://x/v.mp4", esle("https://x/v.mp4"))
        assertEquals("https://x/cerceve", esle("blob:https://x/1"))
        assertEquals("https://x/genel", esle("blob:https://x/1", liste.take(1)))
        assertNull(esle("blob:https://x/1", emptyList()))
    }

    @Test fun drmVeCanli() {
        assertTrue(Dinleyici.durumCoz(d("blob:a", drm = true))!!.drm)
        assertEquals(Durum("ab12", 12.5, -1.0, true, "blob:a", false), Dinleyici.durumCoz(d("blob:a", "-1")))
    }

    @Test fun bozukDurum() {
        listOf(null, "{bozuk", m("https://x"), d("a", "null"), d("a", "\"60\""), d("a").replace("12.5", "-3"),
            d("a").replace("\"c\":\"ab12\",", ""), d("a").replace("true", "1"), d("a".repeat(4001))).forEach { assertNull(it, Dinleyici.durumCoz(it)) }
        assertEquals("ab12", Dinleyici.yokCoz("""{"k":"yok","c":"ab12"}"""))
        assertNull(Dinleyici.yokCoz(d("a")))
    }

    @Test fun basliklar() {
        val b = Basliklar(2)
        b.koy("a", mapOf("Referer" to "r", "Accept" to "*")); b.koy("b", mapOf("Origin" to "o"))
        assertEquals(mapOf("Referer" to "r"), b.al("a"))
        b.koy("c", mapOf("Referer" to "r2"))
        assertTrue(b.al("a").isEmpty()); assertEquals(mapOf("Origin" to "o"), b.al("b"))
    }
}
