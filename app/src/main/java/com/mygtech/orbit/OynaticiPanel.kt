package com.mygtech.orbit

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.KeyEvent
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import java.util.Locale

/** Bir ses, altyazı ya da görüntü izi. */
data class Iz(val grup: Int, val sira: Int, val dil: String?, val ad: String?, val yukseklik: Int = 0)
data class Secenek(val yazi: String, val secili: Boolean, val sec: () -> Unit = {})
data class Baslik(val ad: String, val secenekler: List<Secenek>) {
    val deger get() = secenekler.firstOrNull { it.secili }?.yazi.orEmpty()
}

private val TR = Locale.forLanguageTag("tr")

/** Dil kodunun Türkçesi; bilinmiyorsa izin kendi adı, o da yoksa "Ses 1". */
fun dilAdi(dil: String?, ad: String?, tur: String, no: Int): String {
    val kod = dil?.takeUnless { it.isEmpty() || it == "und" }
    val l = kod?.let { Locale.forLanguageTag(it) }
    val cevrik = l?.getDisplayLanguage(TR).orEmpty()
    return if (cevrik.isNotEmpty() && !cevrik.equals(l?.language, true)) cevrik.replaceFirstChar { it.titlecase(TR) }
    else ad?.takeIf { it.isNotBlank() } ?: "$tur $no"
}

/** İz satırlarının yazıları; aynı adlılar iz adı ya da sıra numarasıyla ayrılır. */
fun izAdlari(izler: List<Iz>, tur: String): List<String> {
    val adlar = izler.mapIndexed { i, z -> dilAdi(z.dil, z.ad, tur, i + 1) }
    return adlar.mapIndexed { i, a ->
        if (adlar.count { it == a } < 2) a
        else izler[i].ad?.takeIf { it.isNotBlank() && it != a }?.let { "$a ($it)" } ?: "$a ${adlar.take(i + 1).count { it == a }}"
    }
}

/** Büyükten küçüğe, her yükseklik bir kez. */
fun yukseklikler(izler: List<Iz>): List<Int> = izler.map { it.yukseklik }.filter { it > 0 }.distinct().sortedDescending()

/** Tek seçenekli ya da boş başlık gösterilmez. */
fun gorunenler(b: List<Baslik>) = b.filter { it.secenekler.size > 1 }

/** Oynatıcının izlerinden Altyazı, Ses, Kalite ve Hız başlıkları. */
fun izBasliklari(p: Player): List<Baslik> {
    val gruplar = p.currentTracks.groups
    val ayar = p.trackSelectionParameters
    fun izler(tur: Int) = gruplar.flatMapIndexed { g, grup: Tracks.Group ->
        if (grup.type != tur) emptyList() else (0 until grup.length).filter { grup.isTrackSupported(it) }.map {
            val f = grup.getTrackFormat(it)
            Iz(g, it, f.language, f.label, f.height)
        }
    }
    fun secili(z: Iz) = gruplar[z.grup].let { ayar.overrides[it.mediaTrackGroup]?.trackIndices?.contains(z.sira) ?: it.isTrackSelected(z.sira) }
    fun sec(tur: Int, grup: Int, siralar: List<Int>) {
        p.trackSelectionParameters = p.trackSelectionParameters.buildUpon().setTrackTypeDisabled(tur, false)
            .setOverrideForType(TrackSelectionOverride(gruplar[grup].mediaTrackGroup, siralar)).build()
    }
    fun satirlar(tur: Int, ad: String, liste: List<Iz>, acik: Boolean) =
        izAdlari(liste, ad).mapIndexed { i, yazi -> liste[i].let { z -> Secenek(yazi, acik && secili(z)) { sec(tur, z.grup, listOf(z.sira)) } } }

    val yazi = izler(C.TRACK_TYPE_TEXT)
    val yaziAcik = C.TRACK_TYPE_TEXT !in ayar.disabledTrackTypes
    val yaziSatir = satirlar(C.TRACK_TYPE_TEXT, "Altyazı", yazi, yaziAcik)
    val kapali = Secenek("Kapalı", yaziSatir.none { it.secili }) {
        p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
            .clearOverridesOfType(C.TRACK_TYPE_TEXT).setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).build()
    }

    val video = izler(C.TRACK_TYPE_VIDEO)
    val elle = ayar.overrides.values.firstOrNull { it.type == C.TRACK_TYPE_VIDEO }
    val elleYukseklik = elle?.let { it.trackIndices.firstOrNull()?.let { i -> it.mediaTrackGroup.getFormat(i).height } }
    val boylar = yukseklikler(video)
    val kalite = if (boylar.size < 2) emptyList() else listOf(Secenek("Otomatik", elle == null) {
        p.trackSelectionParameters = p.trackSelectionParameters.buildUpon().clearOverridesOfType(C.TRACK_TYPE_VIDEO).build()
    }) + boylar.map { y ->
        Secenek("${y}p", y == elleYukseklik) {
            val grup = video.first { it.yukseklik == y }.grup
            sec(C.TRACK_TYPE_VIDEO, grup, video.filter { it.grup == grup && it.yukseklik == y }.map { it.sira })
        }
    }

    val hiz = listOf(0.75f to "0,75", 1f to "1", 1.25f to "1,25", 1.5f to "1,5", 2f to "2")
        .map { (h, ad) -> Secenek(ad, p.playbackParameters.speed == h) { p.setPlaybackSpeed(h) } }

    return listOf(
        Baslik("Altyazı", if (yazi.isEmpty()) emptyList() else listOf(kapali) + yaziSatir),
        Baslik("Ses", satirlar(C.TRACK_TYPE_AUDIO, "Ses", izler(C.TRACK_TYPE_AUDIO), true)),
        Baslik("Kalite", kalite),
        Baslik("Hız", hiz),
    )
}

/** Sağdan kayan ayar listesi. Odak kullanmaz; tuşlar [tus] ile verilir. */
class OynaticiPanel(c: Context) : ScrollView(c) {
    var kaynak: () -> List<Baslik> = { emptyList() }
    var acik = false; private set
    private var ust: String? = null // açık alt liste
    private var sira = 0
    private val liste = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(27), dp(24), dp(27)) }

    init {
        addView(liste)
        setBackgroundColor(0xF2101216.toInt())
        isClickable = true; isFocusable = false; descendantFocusability = FOCUS_BLOCK_DESCENDANTS
        visibility = GONE
    }

    fun ac() {
        if (acik) return
        acik = true; ust = null; sira = 0
        ciz()
        animate().cancel(); visibility = VISIBLE; translationX = dp(360).toFloat()
        animate().translationX(0f).setDuration(200).withEndAction(null).start()
    }
    fun kapat() {
        if (!acik) return
        acik = false
        animate().cancel(); animate().translationX(dp(360).toFloat()).setDuration(200).withEndAction { visibility = GONE }.start()
    }
    /** Alt listeden başlıklara, başlıklardan dışarı. */
    fun geri() {
        val eski = ust ?: return kapat()
        ust = null; sira = gorunenler(kaynak()).indexOfFirst { it.ad == eski }.coerceAtLeast(0)
        ciz()
    }
    fun tazele() { if (acik) ciz() }

    /** Panelin kullandığı tuşsa true. */
    fun tus(e: KeyEvent): Boolean {
        val bas = e.action == KeyEvent.ACTION_DOWN
        val ilk = bas && e.repeatCount == 0
        when (e.keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> if (bas) { sira--; ciz() }
            KeyEvent.KEYCODE_DPAD_DOWN -> if (bas) { sira++; ciz() }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> if (ilk) sec()
            KeyEvent.KEYCODE_DPAD_LEFT -> if (ilk) geri()
            KeyEvent.KEYCODE_DPAD_RIGHT -> Unit
            KeyEvent.KEYCODE_MENU -> if (ilk) kapat()
            else -> return false
        }
        return true
    }

    private fun sec() {
        val b = gorunenler(kaynak())
        val alt = b.firstOrNull { it.ad == ust }
        if (alt == null) {
            val secilen = b.getOrNull(sira) ?: return
            ust = secilen.ad; sira = secilen.secenekler.indexOfFirst { it.secili }.coerceAtLeast(0)
        } else alt.secenekler.getOrNull(sira)?.sec?.invoke()
        ciz()
    }

    private fun ciz() {
        val b = gorunenler(kaynak())
        val alt = b.firstOrNull { it.ad == ust }
        if (alt == null) ust = null
        val adet = alt?.secenekler?.size ?: b.size
        sira = sira.coerceIn(0, (adet - 1).coerceAtLeast(0))
        liste.removeAllViews()
        liste.addView(yazi(alt?.ad ?: "Ayarlar", 22f, Color.WHITE).apply { setPadding(dp(16), 0, dp(16), dp(12)) })
        for (i in 0 until adet) {
            val satir = LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL; setPadding(dp(16), dp(12), dp(16), dp(12))
                if (i == sira) setBackgroundColor(0x33FFFFFF)
                setOnClickListener { sira = i; sec() }
            }
            if (alt == null) {
                satir.addView(yazi(b[i].ad, 18f, Color.WHITE), LinearLayout.LayoutParams(0, -2, 1f))
                satir.addView(yazi(b[i].deger, 16f, 0xAAFFFFFF.toInt()))
            } else {
                val s = alt.secenekler[i]
                satir.addView(yazi(if (s.secili) "●" else "", 14f, TURUNCU), LinearLayout.LayoutParams(dp(24), -2))
                satir.addView(yazi(s.yazi, 18f, Color.WHITE), LinearLayout.LayoutParams(0, -2, 1f))
            }
            liste.addView(satir)
        }
        post { liste.getChildAt(sira + 1)?.let { scrollTo(0, it.top - (height - it.height) / 2) } }
    }

    private fun yazi(metin: String, sp: Float, renk: Int) = TextView(context).apply { text = metin; textSize = sp; setTextColor(renk); typeface = ORTA }
}
