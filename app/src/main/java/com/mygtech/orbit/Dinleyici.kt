package com.mygtech.orbit

import android.annotation.SuppressLint
import android.webkit.WebView
import androidx.webkit.JavaScriptReplyProxy
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import org.json.JSONObject

/** Bir çerçevedeki videonun anlık durumu; t ve sure saniye, canlıda sure = -1. */
data class Durum(val cerceve: String, val t: Double, val sure: Double, val oynuyor: Boolean, val src: String, val drm: Boolean)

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

    private fun nesne(mesaj: String?): JSONObject? =
        if (mesaj == null || mesaj.length > 2 * URL_EN_COK) null else runCatching { JSONObject(mesaj) }.getOrNull()

    private fun cerceveAdi(j: JSONObject) = (j.opt("c") as? String)?.takeIf { it.isNotEmpty() && it.length <= 32 }

    /** {k:"durum",c,t,sure,oynuyor,src,drm} → Durum; geçersizse null. */
    fun durumCoz(mesaj: String?): Durum? {
        val j = nesne(mesaj)?.takeIf { it.opt("k") == "durum" } ?: return null
        val c = cerceveAdi(j) ?: return null
        val t = (j.opt("t") as? Number)?.toDouble()?.takeIf { it >= 0 && !it.isInfinite() } ?: return null
        val sure = (j.opt("sure") as? Number)?.toDouble()?.takeIf { !it.isNaN() && !it.isInfinite() } ?: return null
        val oynuyor = j.opt("oynuyor") as? Boolean ?: return null
        val src = (j.opt("src") as? String)?.takeIf { it.length <= URL_EN_COK } ?: return null
        val drm = j.opt("drm") as? Boolean ?: return null
        return Durum(c, t, sure, oynuyor, src, drm)
    }

    /** {k:"yok",c} → videosu kalmayan çerçeve; değilse null. */
    fun yokCoz(mesaj: String?): String? = nesne(mesaj)?.takeIf { it.opt("k") == "yok" }?.let(::cerceveAdi)

    /** {k:"yeni",c} → yeni video yüklemeye başlayan çerçeve; değilse null. */
    fun yeniCoz(mesaj: String?): String? = nesne(mesaj)?.takeIf { it.opt("k") == "yeni" }?.let(::cerceveAdi)

    /** Sayfadaki videonun akışı: src http ise o adres; değilse (blob) aynı çerçevenin, o da yoksa listenin ilki. */
    fun esle(d: Durum, sirali: List<Video>): Video? {
        if (d.src.startsWith("http://", true) || d.src.startsWith("https://", true))
            return sirali.firstOrNull { it.url == d.src } ?: Video(d.src, emptyMap())
        return sirali.firstOrNull { it.cerceve == d.cerceve } ?: sirali.firstOrNull()
    }

    /** İlk sayfa yüklenmeden çağrılmalı. WebView desteklemiyorsa bir şey yapmaz; istek adresinden yakalama sürer. */
    @SuppressLint("RequiresFeature")
    fun bagla(web: WebView, gelen: (Video) -> Unit, durum: (Durum, JavaScriptReplyProxy) -> Unit, yok: (String) -> Unit, yeni: (String) -> Unit) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER) || !WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) return
        val betik = web.context.assets.open("dinle.js").bufferedReader().use { it.readText() }
        // Metin olmayan mesajda data hata fırlatır
        WebViewCompat.addWebMessageListener(web, "orbitKopru", setOf("*")) { _, m, _, _, yanit ->
            val s = runCatching { m.data }.getOrNull()
            coz(s)?.let(gelen); durumCoz(s)?.let { durum(it, yanit) }; yokCoz(s)?.let(yok); yeniCoz(s)?.let(yeni)
        }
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
