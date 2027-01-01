package com.mygtech.orbit

import android.annotation.SuppressLint
import android.webkit.WebView
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import org.json.JSONObject

/** Sayfa içindeki dinle.js'in bildirdiği akışlar. Mesajlar güvenilmezdir: sayfa istediğini yollayabilir. */
object Dinleyici {
    private const val URL_EN_COK = 4000

    /** {k:"akis",url,tur,ana,c} → Video; geçersizse null. */
    fun coz(mesaj: String?): Video? {
        if (mesaj == null || mesaj.length > 2 * URL_EN_COK) return null
        val j = runCatching { JSONObject(mesaj) }.getOrNull() ?: return null
        if (j.opt("k") != "akis") return null
        val url = j.opt("url") as? String ?: return null
        if (url.length > URL_EN_COK || !(url.startsWith("http://", true) || url.startsWith("https://", true))) return null
        val tur = (j.opt("tur") as? String)?.takeIf { it == "hls" || it == "dash" }
        val cerceve = (j.opt("c") as? String)?.takeIf { it.isNotEmpty() && it.length <= 32 }
        return Video(url, emptyMap(), tur, j.opt("ana") == true, cerceve)
    }

    /** İlk sayfa yüklenmeden çağrılmalı. WebView desteklemiyorsa bir şey yapmaz; istek adresinden yakalama sürer. */
    @SuppressLint("RequiresFeature")
    fun bagla(web: WebView, gelen: (Video) -> Unit) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER) || !WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) return
        val betik = web.context.assets.open("dinle.js").bufferedReader().use { it.readText() }
        // Metin olmayan mesajda data hata fırlatır
        WebViewCompat.addWebMessageListener(web, "orbitKopru", setOf("*")) { _, m, _, _, _ -> coz(runCatching { m.data }.getOrNull())?.let(gelen) }
        WebViewCompat.addDocumentStartJavaScript(web, betik, setOf("*"))
    }
}

/** Son isteklerin Referer/Origin başlıkları; yakalanan akışa eklenir. İş parçacığı güvenli. */
class Basliklar(private val enCok: Int = 200) {
    private val kayit = object : LinkedHashMap<String, Map<String, String>>() {
        override fun removeEldestEntry(e: MutableMap.MutableEntry<String, Map<String, String>>) = size > enCok
    }

    @Synchronized fun koy(url: String, istek: Map<String, String>): Map<String, String> {
        val h = istek.filterKeys { it.equals("Referer", true) || it.equals("Origin", true) }
        if (h.isNotEmpty()) { kayit.remove(url); kayit[url] = h }
        return h
    }

    @Synchronized fun al(url: String): Map<String, String> = kayit[url].orEmpty()
}
