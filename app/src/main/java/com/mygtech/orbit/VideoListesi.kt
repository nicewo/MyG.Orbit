package com.mygtech.orbit

/** Sayfada yakalanan video. tur: "hls", "dash" ya da null. */
data class Video(val url: String, val baslik: Map<String, String>, val tur: String? = null, val ana: Boolean = false, val cerceve: String? = null)

/** Açık adresin videoları; sayfa yenilenmeden adres değişince eskiler o adresin arşivine gider. Saat (ms) dışarıdan verilir. */
class VideoListesi {
    private data class Kayit(val v: Video, val an: Long, val eski: Boolean = false)

    private val liste = mutableListOf<Kayit>() // eskiden yeniye
    private val arsiv = LinkedHashMap<String, List<Kayit>>()
    private var adres: String? = null

    val sayi get() = liste.size

    /** Yeni bir url eklendiyse true. */
    fun ekle(v: Video, an: Long): Boolean = koy(Kayit(v, an))

    private fun koy(k: Kayit): Boolean {
        val v = k.v
        val i = liste.indexOfFirst { it.v.url == v.url }
        val onceki = if (i >= 0) liste.removeAt(i).v else null
        liste.add(if (onceki == null) k else k.copy(v = Video(v.url, onceki.baslik + v.baslik, v.tur ?: onceki.tur, v.ana || onceki.ana, v.cerceve ?: onceki.cerceve)))
        if (liste.size > EN_COK) liste.removeAt(0)
        return onceki == null
    }

    /** Çerçevede yeni video yüklendi: 3 saniyeden eski kayıtları silinmez ama sıranın sonuna düşer. */
    fun yeniVideo(cerceve: String, an: Long) {
        liste.replaceAll { if (it.v.cerceve == cerceve && an - it.an > TAZE_MS) it.copy(eski = true) else it }
    }

    fun adresDegisti(yeni: String, an: Long) {
        val a = yeni.substringBefore('#')
        val onceki = adres
        if (a == onceki) return
        adres = a
        if (onceki == null) return
        val (kalan, giden) = liste.partition { an - it.an <= TAZE_MS }
        arsiv.remove(onceki)
        if (giden.isNotEmpty()) arsiv[onceki] = giden
        val donen = arsiv.remove(a).orEmpty()
        while (arsiv.size > EN_COK_ADRES) arsiv.remove(arsiv.keys.first())
        liste.clear()
        (donen + kalan).forEach { koy(it) }
    }

    fun temizle() { liste.clear(); arsiv.clear(); adres = null }

    /** Önce ana video, sonra akış listeleri (HLS/DASH), sonra dosyalar; eşitlikte en yeni önde. Eskiler hepsinin arkasında. */
    fun sirali(): List<Video> = liste.asReversed()
        .sortedWith(compareBy<Kayit>({ it.eski }, { if (it.v.ana) 0 else if (it.v.tur != null || AKIS.containsMatchIn(it.v.url)) 1 else 2 }))
        .map { it.v }

    private companion object {
        const val EN_COK = 12
        const val EN_COK_ADRES = 10
        const val TAZE_MS = 3000L
        val AKIS = Regex("\\.(m3u8|mpd)(\\?|#|$|/)", RegexOption.IGNORE_CASE)
    }
}
