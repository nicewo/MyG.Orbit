package com.mygtech.orbit

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.Executors

/** Site simgeleri ve video kapakları: bellekte ve önbellek klasöründe tutulur. */
object Resimler {
    private val isci = Executors.newFixedThreadPool(3); private val ana by lazy { Handler(Looper.getMainLooper()) }
    private val bellek by lazy { android.util.LruCache<String, Bitmap>(40) }; private val yok = HashSet<String>()
    private fun dosya(c: Context, k: String) = File(c.cacheDir, "r-" + MessageDigest.getInstance("SHA-1").digest(k.toByteArray()).joinToString("") { "%02x".format(it) })

    fun getir(c: Context, url: String, en: Int, sonuc: (Bitmap) -> Unit) {
        if (!url.startsWith("http")) return
        bellek.get(url)?.let { sonuc(it); return }; if (url in yok) return
        isci.execute {
            val f = dosya(c, url)
            val b = runCatching { if (!f.exists()) indir(url)?.let(f::writeBytes); coz(f, en) }.getOrNull()
            ana.post { if (b != null) { bellek.put(url, b); sonuc(b) } else yok += url }
        }
    }
    private fun indir(url: String): ByteArray? {
        val h = URL(url).openConnection() as HttpURLConnection; h.connectTimeout = 6000; h.readTimeout = 8000; h.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
        try { if (h.responseCode != 200 || h.contentType?.startsWith("image") != true) return null
            val cikti = java.io.ByteArrayOutputStream(); val t = ByteArray(16384); h.inputStream.use { g -> while (true) { val n = g.read(t); if (n < 0) break; cikti.write(t, 0, n); if (cikti.size() > 4_000_000) return null } }; return cikti.toByteArray() } finally { h.disconnect() }
    }
    private fun coz(f: File, en: Int): Bitmap? {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeFile(f.path, o); if (o.outWidth <= 0) { f.delete(); return null }
        return BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = (o.outWidth / en).coerceAtLeast(1).let { Integer.highestOneBit(it) } })
    }

    private fun kare(c: Context, sayfa: String) = dosya(c, "kare:$sayfa")
    fun kareYaz(c: Context, sayfa: String, b: Bitmap) = isci.execute { runCatching { kare(c, sayfa).outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 82, it) } } }
    /** Videodan alınan son kare; yoksa sayfanın kapak resmi. */
    fun kapak(c: Context, v: Izlenen, sonuc: (Bitmap) -> Unit) { val f = kare(c, v.sayfa)
        if (f.exists()) isci.execute { BitmapFactory.decodeFile(f.path)?.let { b -> ana.post { sonuc(b) } } } else getir(c, v.resim, 400, sonuc) }

    /** Sitenin kendi büyük simgesi; yoksa gezerken gelen küçük simge kullanılır. */
    fun simge(c: Context, alan: String, sonuc: (Bitmap) -> Unit) {
        val f = File(c.filesDir, "simge-$alan.png"); if (f.exists()) BitmapFactory.decodeFile(f.path)?.let(sonuc)
        if (!denendi.add(alan)) return
        isci.execute {
            // Önce sayfanın bildirdiği en büyük simge, sonra bilinen adresler
            val adaylar = (runCatching { sayfaSimgeleri("https://$alan/") }.getOrDefault(emptyList()) + listOf("https://$alan/apple-touch-icon.png", "https://$alan/favicon.ico")).distinct()
            for (u in adaylar) { val b = runCatching { val d = dosya(c, u); if (!d.exists()) indir(u)?.let(d::writeBytes); coz(d, 180) }.getOrNull()
                if (b != null && b.width >= 24) { simgeYaz(f, b); ana.post { sonuc(b) }; break } }
        }
    }
    private val denendi = HashSet<String>()
    private fun simgeYaz(f: File, b: Bitmap) { runCatching { f.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } } }
    private fun sayfaSimgeleri(adres: String): List<String> {
        val h = URL(adres).openConnection() as HttpURLConnection; h.connectTimeout = 6000; h.readTimeout = 8000; h.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
        val s = try { val t = ByteArray(200_000); var n = 0; h.inputStream.use { g -> while (n < t.size) { val k = g.read(t, n, t.size - n); if (k < 0) break; n += k } }; String(t, 0, n) } finally { h.disconnect() }
        return simgeBul(s).map { URL(h.url, it).toString() }.filter { it.startsWith("https") }
    }
    private val baglanti = Regex("<link\\b[^>]*>", RegexOption.IGNORE_CASE)
    private fun nitelik(s: String, ad: String) = Regex("\\b$ad\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s>]+))", RegexOption.IGNORE_CASE).find(s)?.groupValues?.drop(1)?.firstOrNull { it.isNotEmpty() }.orEmpty()
    /** Sayfa başındaki simge bağlantıları, büyükten küçüğe; svg çözülemediği için atlanır. */
    fun simgeBul(html: String): List<String> = baglanti.findAll(html).map { it.value }.filter { "icon" in nitelik(it, "rel").lowercase() && "mask" !in nitelik(it, "rel") }
        .map { (nitelik(it, "sizes").substringBefore('x').toIntOrNull() ?: if ("apple" in nitelik(it, "rel").lowercase()) 150 else 20) to nitelik(it, "href").replace("&amp;", "&") }
        .filter { it.second.isNotEmpty() && !it.second.startsWith("data:") && ".svg" !in it.second }.sortedByDescending { if (it.first > 300) 100 else it.first }.map { it.second }.toList()
    fun simgeKaydet(c: Context, alan: String, b: Bitmap) { if (b.width < 24 || alan.any { !it.isLetterOrDigit() && it != '.' && it != '-' }) return
        val f = File(c.filesDir, "simge-$alan.png"); isci.execute { if (!f.exists()) simgeYaz(f, b) } }
    fun temizle(c: Context) { bellek.evictAll(); denendi.clear(); yok.clear(); isci.execute { c.cacheDir.listFiles { f -> f.name.startsWith("r-") }?.forEach { it.delete() }; c.filesDir.listFiles { f -> f.name.startsWith("simge-") }?.forEach { it.delete() } } }
}
