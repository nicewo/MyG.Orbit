package com.mygtech.orbit

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Görüntü boyutu seçenekleri; sıra, Yukarı tuşunun dolaşma sırasıdır. Kayıt [name] ile tutulur. */
enum class Goruntu(val ad: String) {
    SIGDIR("Sığdır"), YAKINLASTIR("Yakınlaştır"), SINEMA("Sinema"), UZAT("Uzat"), ORIJINAL("Orijinal"), ORAN_16_9("16:9"), ORAN_4_3("4:3");

    fun sonraki() = values()[(ordinal + 1) % values().size]
}

/** Kayıtlı değer: seçenek adı ya da eski 0/1/2 (Sığdır/Doldur/Kırp). Tanınmayan değer Sığdır olur. */
fun goruntuOku(kayit: Any?): Goruntu = when (kayit) {
    1 -> Goruntu.UZAT
    2 -> Goruntu.YAKINLASTIR
    else -> Goruntu.values().firstOrNull { it.name == kayit } ?: Goruntu.SIGDIR
}

/** Görüntü yüzeyinin genişlik/yüksekliği (ekran pikseli). Video boyu bilinmiyorsa ekran boyu döner. */
fun goruntuBoyu(videoG: Int, videoY: Int, pikselOrani: Float, ekranG: Int, ekranY: Int, secim: Goruntu): Pair<Int, Int> {
    if (videoG <= 0 || videoY <= 0 || secim == Goruntu.UZAT) return ekranG to ekranY
    val g = videoG * if (pikselOrani > 0) pikselOrani else 1f
    val y = videoY.toFloat()
    fun olcekle(en: Float, boy: Float, kat: Float) = (en * kat).roundToInt() to (boy * kat).roundToInt()
    fun sigdir(en: Float, boy: Float) = olcekle(en, boy, min(ekranG / en, ekranY / boy))
    return when (secim) {
        Goruntu.YAKINLASTIR -> olcekle(g, y, max(ekranG / g, ekranY / y))
        Goruntu.SINEMA -> olcekle(g, y, min(ekranG / g, ekranY / y) * 1.33f)
        Goruntu.ORIJINAL -> if (g <= ekranG && y <= ekranY) olcekle(g, y, 1f) else sigdir(g, y)
        Goruntu.ORAN_16_9 -> sigdir(16f, 9f)
        Goruntu.ORAN_4_3 -> sigdir(4f, 3f)
        else -> sigdir(g, y)
    }
}
