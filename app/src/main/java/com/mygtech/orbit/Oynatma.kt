package com.mygtech.orbit

/** Başlarken atlanacak yer; [bildir] geçmişten devam edildiğini kullanıcıya söyler. */
data class Atlama(val ms: Long, val bildir: Boolean)

/** MIME önce sayfanın bildirdiği türe ("hls"/"dash"), yoksa uzantıya göre; ikisi de yoksa null. */
fun medyaTuru(tur: String?, url: String): String? = when {
    tur == "hls" -> "application/x-mpegURL"
    tur == "dash" -> "application/dash+xml"
    url.contains(".m3u8", ignoreCase = true) -> "application/x-mpegURL"
    url.contains(".mpd", ignoreCase = true) -> "application/dash+xml"
    else -> null
}

/**
 * Oynatıcı hazır olunca nereye atlanacağı; null: olduğu yerde kalır.
 * Sıra: [konum] (döndürme/arka plan, zaten uygulanmıştır), [bas] (-1: yok), [gecmis].
 * İstisna: [bas] ilk 2 dakikadaysa ve [gecmis] en az 1 dakika ilerideyse (sayfada baştan açılmış) [gecmis] kazanır.
 */
fun atlama(konum: Long, bas: Long, gecmis: Long, canli: Boolean, sure: Long): Atlama? = when {
    konum > 0 || canli || sure <= 0 -> null
    bas >= 0 && !(bas < 120_000 && gecmis >= bas + 60_000) ->if (bas < sure) Atlama(bas, false) else null
    gecmis > 0 -> Atlama((gecmis - 3000).coerceAtLeast(0), true)
    else -> null
}
