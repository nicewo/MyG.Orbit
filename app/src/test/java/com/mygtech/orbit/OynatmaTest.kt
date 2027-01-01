package com.mygtech.orbit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OynatmaTest {
    private val hls = "application/x-mpegURL"
    private val dash = "application/dash+xml"

    @Test fun turSecimi() {
        assertEquals(hls, medyaTuru("hls", "https://x/akis"))
        assertEquals(dash, medyaTuru("dash", "https://x/a.m3u8"))
        assertEquals(hls, medyaTuru(null, "https://x/a.M3U8?t=1"))
        assertEquals(dash, medyaTuru(null, "https://x/a.mpd"))
        assertNull(medyaTuru(null, "https://x/akis"))
    }

    @Test fun konumOnceligi() {
        assertNull(atlama(5_000, 20_000, 30_000, false, 60_000))
        assertEquals(Atlama(20_000, false), atlama(0, 20_000, 30_000, false, 60_000))
        assertEquals(Atlama(0, false), atlama(0, 0, 30_000, false, 60_000))
        assertEquals(Atlama(27_000, true), atlama(0, -1, 30_000, false, 60_000))
        assertNull(atlama(0, -1, 0, false, 60_000))
    }

    @Test fun bastanAcilanVideoGecmisiEzmez() {
        val saat = 3_600_000L; val gecmis = 45 * 60_000L
        assertEquals(Atlama(gecmis - 3000, true), atlama(0, 5_000, gecmis, false, saat))
        assertEquals(Atlama(600_000, false), atlama(0, 600_000, gecmis, false, saat))
        assertEquals(Atlama(5_000, false), atlama(0, 5_000, 0, false, saat))
        assertNull(atlama(0, 5_000, gecmis, true, saat))
    }

    @Test fun canliYayin() {
        assertNull(atlama(0, 20_000, 30_000, true, 60_000))
    }

    @Test fun sureAsimi() {
        assertNull(atlama(0, 60_000, 30_000, false, 60_000))
        assertNull(atlama(0, 90_000, 30_000, false, 60_000))
    }
}
