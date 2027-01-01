package com.mygtech.orbit

import org.junit.Assert.*
import org.junit.Test
import java.io.File

class EngelGecmisTest {
    private val engel = Engel(sequenceOf("# not", "b.com", "ads.site.net"))
    @Test fun altAlan() {
        assertTrue(engel.reklamMi("b.com")); assertTrue(engel.reklamMi("x.a.B.com")); assertTrue(engel.reklamMi("ads.site.net"))
        assertFalse(engel.reklamMi("notb.com")); assertFalse(engel.reklamMi("site.net")); assertFalse(engel.reklamMi("com")); assertFalse(engel.reklamMi(null))
    }
    @Test fun kokAlan() {
        assertEquals("trt.net.tr", Engel.kokAlan("www.trt.net.tr")); assertEquals("archive.org", Engel.kokAlan("ia800.us.archive.org")); assertEquals("google.com.tr", Engel.kokAlan("google.com.tr"))
    }
    @Test fun gercekListeIcerigiBozmaz() {
        val e = Engel(File("src/main/assets/engel.txt").readLines().asSequence())
        for (a in listOf("www.google.com", "www.trtizle.com", "archive.org", "tr.wikipedia.org", "www.youtube.com", "rr1.googlevideo.com", "fonts.googleapis.com", "cdn.jsdelivr.net", "www.facebook.com", "yandex.com.tr")) assertFalse(a, e.reklamMi(a))
        assertTrue(e.reklamMi("securepubads.g.doubleclick.net"))
    }
    @Test fun simgeler() = assertEquals(listOf("/b.png", "/a.png", "/f.ico"), Resimler.simgeBul("<link rel='icon' href=/f.ico><LINK href=\"/a.png\" rel=\"apple-touch-icon\"><link rel=\"icon\" sizes=\"192x192\" href=\"/b.png\"><link rel=icon href=x.svg><link rel=stylesheet href=s.css>"))
    private val kutu = HashMap<String, String>()
    private val g = Gecmis({ kutu[it] }, { k, v -> kutu[k] = v })
    private fun v(s: String, k: Long, t: Long = 600_000) = Izlenen("https://s/$s", s, "", k, t)
    @Test fun videoKurallari() {
        g.izlendi(v("a", 20_000)); assertEquals(0, g.izlenenler().size)
        g.izlendi(v("a", 100_000)); g.izlendi(v("b", 200_000)); g.izlendi(v("a", 300_000)); assertEquals(listOf("a", "b"), g.izlenenler().map { it.ad })
        assertEquals(300_000, g.konum("https://s/a", 601_000)); assertEquals(0, g.konum("https://s/a", 900_000))
        g.izlendi(v("a", 590_000)); assertEquals(listOf("b"), g.izlenenler().map { it.ad })
        g.izlendi(v("canli", 100_000, 0)); assertEquals(1, g.izlenenler().size)
        repeat(40) { g.izlendi(v("n$it", 60_000)); g.ziyaret("https://x/$it", "") }; assertEquals(20, g.izlenenler().size); assertEquals(30, g.siteler().size)
        g.ziyaret("about:blank", "x"); assertEquals("https://x/39", g.siteler()[0].url); g.temizle(); assertTrue(g.siteler().isEmpty())
    }
    @Test fun bozukKayit() { kutu["siteler"] = "{bozuk"; kutu["videolar"] = "[1,{\"s\":5}]"; assertTrue(g.siteler().isEmpty()); assertTrue(g.izlenenler().isEmpty()) }
}
