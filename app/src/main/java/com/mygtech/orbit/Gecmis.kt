package com.mygtech.orbit

import org.json.JSONArray
import org.json.JSONObject

class Site(val url: String, val ad: String)
/** Yarım kalan video. Akış adresi kısa ömürlü olduğu için videonun sayfası saklanır. */
class Izlenen(val sayfa: String, val ad: String, val resim: String, val konum: Long, val sure: Long) { val oran get() = if (sure > 0) konum.toFloat() / sure else 0f }

/** Son gezilen sayfalar ve yarım kalan videolar; yalnız bu televizyonda durur. */
class Gecmis(private val oku: (String) -> String?, private val yaz: (String, String) -> Unit) {
    private fun liste(ad: String) = runCatching { JSONArray(oku(ad) ?: "[]") }.getOrDefault(JSONArray()).let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) } }
    private fun kaydet(ad: String, l: List<JSONObject>) = yaz(ad, JSONArray().also { a -> l.forEach(a::put) }.toString())

    fun siteler() = liste("siteler").map { Site(it.optString("u"), it.optString("a")) }.filter { it.url.startsWith("http") }
    fun ziyaret(url: String, ad: String) {
        if (!url.startsWith("http")) return
        kaydet("siteler", (listOf(JSONObject().put("u", url).put("a", ad.ifBlank { url })) + liste("siteler").filter { it.optString("u") != url }).take(30))
    }

    fun izlenenler() = liste("videolar").map { Izlenen(it.optString("s"), it.optString("a"), it.optString("r"), it.optLong("k"), it.optLong("t")) }.filter { it.sayfa.startsWith("http") && it.sure > 0 }
    /** 30 saniyeden kısa izleme yazılmaz, sonuna gelinen video listeden çıkar. */
    fun izlendi(v: Izlenen) {
        if (!v.sayfa.startsWith("http") || v.sure <= 0) return
        val kalan = liste("videolar").filter { it.optString("s") != v.sayfa }
        if (v.konum < 30_000) return
        if (v.oran >= 0.95f) { kaydet("videolar", kalan); return }
        kaydet("videolar", (listOf(JSONObject().put("s", v.sayfa).put("a", v.ad).put("r", v.resim).put("k", v.konum).put("t", v.sure)) + kalan).take(20))
    }
    /** Aynı sayfada başka video da olabilir: süresi tutmuyorsa baştan başlar. */
    fun konum(sayfa: String, sure: Long) = izlenenler().firstOrNull { it.sayfa == sayfa && kotlin.math.abs(it.sure - sure) < 5_000 }?.konum ?: 0L

    fun siteSil(url: String) = kaydet("siteler", liste("siteler").filter { it.optString("u") != url })
    fun videoSil(sayfa: String) = kaydet("videolar", liste("videolar").filter { it.optString("s") != sayfa })
    fun temizle() { yaz("siteler", "[]"); yaz("videolar", "[]") }
}
