package com.mygtech.orbit

/** Sayfada yakalanan video. tur: "hls", "dash" ya da null. */
data class Video(val url: String, val baslik: Map<String, String>, val tur: String? = null, val ana: Boolean = false, val cerceve: String? = null)

/** Açık adresin videoları; sayfa yenilenmeden adres değişince eskiler o adresin arşivine gider. Saat (ms) dışarıdan verilir. */
class VideoListesi {
    private data class Kayit(val v: Video, val an: Long)

    private val liste = mutableListOf<Kayit>() // eskiden yeniye
    private val arsiv = LinkedHashMap<String, List<Kayit>>()
    private var adres: String? = null

    val sayi get() = liste.size

    /** Yeni bir url eklendiyse true. */
    fun ekle(v: Video, an: Long): Boolean {
        val i = liste.indexOfFirst { it.v.url == v.url }
        val eski = if (i >= 0) liste.removeAt(i).v else null
        liste.add(Kayit(if (eski == null) v else Video(v.url, eski.baslik + v.baslik, v.tur ?: eski.tur, v.ana || eski.ana, v.cerceve ?: eski.cerceve), an))
        if (liste.size > EN_COK) liste.removeAt(0)
        return eski == null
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
        (donen + kalan).forEach { ekle(it.v, it.an) }
    }

    fun temizle() { liste.clear(); arsiv.clear(); adres = null }

    /** Önce ana video, sonra akış listeleri (HLS/DASH), sonra dosyalar; eşitlikte en yeni önde. */
    fun sirali(): List<Video> = liste.asReversed().map { it.v }.sortedBy { if (it.ana) 0 else if (it.tur != null || AKIS.containsMatchIn(it.url)) 1 else 2 }

    private companion object {
        const val EN_COK = 12
        const val EN_COK_ADRES = 10
        const val TAZE_MS = 3000L
        val AKIS = Regex("\\.(m3u8|mpd)(\\?|#|$|/)", RegexOption.IGNORE_CASE)
    }
}
