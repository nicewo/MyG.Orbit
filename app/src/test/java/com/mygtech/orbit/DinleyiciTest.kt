package com.mygtech.orbit

import org.junit.Assert.*
import org.junit.Test

class DinleyiciTest {
    private fun m(url: String) = """{"k":"akis","url":"$url","tur":"hls","ana":true,"c":"ab12"}"""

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

    @Test fun basliklar() {
        val b = Basliklar(2)
        b.koy("a", mapOf("Referer" to "r", "Accept" to "*")); b.koy("b", mapOf("Origin" to "o"))
        assertEquals(mapOf("Referer" to "r"), b.al("a"))
        b.koy("c", mapOf("Referer" to "r2"))
        assertTrue(b.al("a").isEmpty()); assertEquals(mapOf("Origin" to "o"), b.al("b"))
    }
}
