package com.mygtech.orbit

import org.junit.Assert.assertEquals
import org.junit.Test

class GoruntuTest {
    private fun boy(g: Int, y: Int, s: Goruntu, oran: Float = 1f) = goruntuBoyu(g, y, oran, 1920, 1080, s)

    @Test fun genisFilm() {
        assertEquals(1920 to 800, boy(1920, 800, Goruntu.SIGDIR))
        assertEquals(2592 to 1080, boy(1920, 800, Goruntu.YAKINLASTIR))
        assertEquals(2554 to 1064, boy(1920, 800, Goruntu.SINEMA))
        assertEquals(1920 to 1080, boy(1920, 800, Goruntu.UZAT))
        assertEquals(1920 to 800, boy(1920, 800, Goruntu.ORIJINAL))
        assertEquals(1920 to 1080, boy(1920, 800, Goruntu.ORAN_16_9))
        assertEquals(1440 to 1080, boy(1920, 800, Goruntu.ORAN_4_3))
    }

    @Test fun tamEkranVeKucukler() {
        assertEquals(1920 to 1080, boy(1920, 1080, Goruntu.SIGDIR))
        assertEquals(1920 to 1080, boy(1920, 1080, Goruntu.ORIJINAL))
        assertEquals(1920 to 1080, boy(1280, 720, Goruntu.SIGDIR))
        assertEquals(1280 to 720, boy(1280, 720, Goruntu.ORIJINAL))
        assertEquals(1440 to 1080, boy(640, 480, Goruntu.SIGDIR))
        assertEquals(1920 to 1440, boy(640, 480, Goruntu.YAKINLASTIR))
        assertEquals(640 to 480, boy(640, 480, Goruntu.ORIJINAL))
    }

    @Test fun kareOlmayanPikselVeEkrandanBuyuk() {
        assertEquals(1920 to 1080, boy(720, 576, Goruntu.SIGDIR, 64f / 45f))
        assertEquals(1024 to 576, boy(720, 576, Goruntu.ORIJINAL, 64f / 45f))
        assertEquals(1920 to 1080, boy(3840, 2160, Goruntu.ORIJINAL))
        assertEquals(1920 to 1080, boy(0, 0, Goruntu.SIGDIR))
    }

    @Test fun kayit() {
        assertEquals(Goruntu.SIGDIR, goruntuOku(null))
        assertEquals(Goruntu.SIGDIR, goruntuOku(0))
        assertEquals(Goruntu.UZAT, goruntuOku(1))
        assertEquals(Goruntu.YAKINLASTIR, goruntuOku(2))
        assertEquals(Goruntu.SINEMA, goruntuOku("SINEMA"))
        assertEquals(Goruntu.SIGDIR, goruntuOku("yok"))
        assertEquals(Goruntu.SIGDIR, Goruntu.ORAN_4_3.sonraki())
    }
}
