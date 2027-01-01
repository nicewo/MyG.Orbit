package com.mygtech.orbit

import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.SystemClock
import android.text.TextPaint
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.media3.common.Player
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

/** 4:05 ya da 1:02:09 */
fun sureYaz(ms: Long): String {
    val s = ms.coerceAtLeast(0) / 1000
    return if (s >= 3600) String.format(Locale.ROOT, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)
    else String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60)
}

/** Günün saati, 23:40 biçiminde. */
fun saatYaz(an: Long, dilim: TimeZone): String {
    val dk = (an + dilim.getOffset(an)) / 60_000 % 1440
    return String.format(Locale.ROOT, "%02d:%02d", dk / 60, dk % 60)
}

/** Kalan süre kesintisiz izlenirse videonun biteceği saat. */
fun bitisSaati(simdi: Long, konum: Long, sure: Long, dilim: TimeZone): String = saatYaz(simdi + (sure - konum).coerceAtLeast(0), dilim)

/** PlayerView üstündeki katman: bilgi paneli, oynat/duraklat parlaması, sarma halkası, yükleniyor halkası. */
class OynaticiArayuz(c: Context, ad: String) : FrameLayout(c) {
    var oynatici: Player? = null
    /** Fare tıklaması: çubuktaysa oran (0..1), boş yerdeyse null. */
    var tiklandi: ((Float?) -> Unit)? = null
    var acik = false; private set
    private var oynuyor = false
    private var sariyor = false
    /** Bilgi arayüzü açılıp kapandıkça çağrılır (altyazı yer değiştirir). */
    var acikDegisti: ((Boolean) -> Unit)? = null
    /** Sağdaki ayar paneli. */
    val ayar = OynaticiPanel(c)
    private var yutulan = 0

    private val panel = Panel(c, ad)
    private val oynatSimge = SimgeCizim(Simge.OYNAT, dp(40))
    private val duraklatSimge = SimgeCizim(Simge.DURAKLAT, dp(40))
    private val orta = ImageView(c).apply { scaleType = ImageView.ScaleType.CENTER; background = daire(0x99000000.toInt()); visibility = GONE }
    private val halka = TextView(c).apply { textSize = 22f; typeface = ORTA; setTextColor(Color.WHITE); gravity = Gravity.CENTER; background = daire(0x99000000.toInt()).apply { setStroke(dp(3), TURUNCU) }; visibility = GONE }
    private val etiket = TextView(c).apply { textSize = 22f; typeface = ORTA; setTextColor(Color.WHITE); setPadding(dp(20), dp(10), dp(20), dp(10)); background = GradientDrawable().apply { cornerRadius = dp(8).toFloat(); setColor(0x99000000.toInt()) }; visibility = GONE }
    private val etiketSil = Runnable { etiket.visibility = GONE }
    private val donen = Donen(c).apply { visibility = GONE }
    private val gizle = Runnable { if (oynuyor && !sariyor) kapat() }
    private val donenGoster = Runnable { donen.visibility = VISIBLE }
    private val halkaSil = Runnable { halka.animate().alpha(0f).setDuration(200).withEndAction { halka.visibility = GONE }.start() }

    init {
        addView(panel, LayoutParams(-1, -1))
        addView(donen, LayoutParams(dp(56), dp(56), Gravity.CENTER))
        addView(orta, LayoutParams(dp(88), dp(88), Gravity.CENTER))
        addView(halka, LayoutParams(dp(112), dp(112), Gravity.CENTER_VERTICAL))
        addView(etiket, LayoutParams(-2, -2, Gravity.CENTER))
        panel.visibility = INVISIBLE; panel.alpha = 0f
        addView(ayar, LayoutParams(dp(360), -1, Gravity.RIGHT))
    }
    fun ayarAc() { kapat(); ayar.ac() }
    /** Panel açıkken yön, OK ve MENU önce panele gider; paneli kapatan tuşun bırakılışı da yutulur. */
    fun tus(e: KeyEvent): Boolean {
        if (yutulan == e.keyCode && !(e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0)) {
            if (e.action == KeyEvent.ACTION_UP) yutulan = 0
            if (!ayar.acik) return true
        }
        if (!ayar.acik || !ayar.tus(e)) return false
        if (e.action == KeyEvent.ACTION_DOWN) yutulan = e.keyCode
        return true
    }
    private fun daire(renk: Int) = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(renk) }

    /** Paneli gösterir; oynuyorsa 3 sn sonra gizlenir. */
    fun ac() {
        removeCallbacks(gizle)
        if (ayar.acik) return
        if (!acik) { acik = true; acikDegisti?.invoke(true); panel.visibility = VISIBLE; panel.animate().alpha(1f).setDuration(200).withEndAction(null).start(); panel.tazele() }
        if (oynuyor && !sariyor) postDelayed(gizle, 3_000)
    }
    fun kapat() {
        removeCallbacks(gizle)
        if (!acik) return
        acik = false
        acikDegisti?.invoke(false)
        panel.animate().alpha(0f).setDuration(200).withEndAction { panel.visibility = INVISIBLE; panel.dur() }.start()
    }
    fun oynatma(o: Boolean) { oynuyor = o; if (acik || !o) ac() }
    fun tazele() { if (acik) panel.tazele() }

    /** Kullanıcı oynattı/duraklattı: ortadaki simge büyüyüp söner. */
    fun parla(oynar: Boolean) {
        orta.setImageDrawable(if (oynar) oynatSimge else duraklatSimge)
        orta.animate().cancel(); orta.visibility = VISIBLE; orta.alpha = 1f; orta.scaleX = 0.8f; orta.scaleY = 0.8f
        orta.animate().alpha(0f).scaleX(1.4f).scaleY(1.4f).setDuration(500).withEndAction { orta.visibility = GONE }.start()
    }

    /** Ortada 1,2 sn duran kısa yazı. */
    fun bildir(metin: String) {
        removeCallbacks(etiketSil)
        etiket.text = metin; etiket.visibility = VISIBLE
        postDelayed(etiketSil, 1_200)
    }

    /** [Sarma.dinleyici] karşılığı. */
    fun sarma(hedef: Long, toplam: Long, suruyor: Boolean) {
        sariyor = suruyor
        panel.hedef = hedef
        removeCallbacks(halkaSil)
        if (suruyor) {
            val geri = toplam < 0
            halka.text = "${if (geri) "−" else "+"}${abs(toplam) / 1000} sn"
            val yer = halka.layoutParams as LayoutParams
            val yan = Gravity.CENTER_VERTICAL or if (geri) Gravity.LEFT else Gravity.RIGHT
            if (yer.gravity != yan) { yer.gravity = yan; yer.leftMargin = dp(96); yer.rightMargin = dp(96); halka.layoutParams = yer }
            halka.animate().cancel(); halka.visibility = VISIBLE; halka.alpha = 1f
            ac(); panel.tazele()
        } else {
            postDelayed(halkaSil, 400)
            if (acik) ac() // gizlenme sayacı yeniden başlar
        }
    }

    fun yukleniyor(evet: Boolean) {
        removeCallbacks(donenGoster)
        if (!evet) donen.visibility = GONE else if (donen.visibility != VISIBLE) postDelayed(donenGoster, 500)
    }

    fun durdur() { removeCallbacks(gizle); removeCallbacks(halkaSil); halka.visibility = GONE; removeCallbacks(etiketSil); etiket.visibility = GONE;yukleniyor(false); panel.dur(); ayar.kapat(); ayar.kaynak = { emptyList() }; oynatici = null }

    override fun onHoverEvent(e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_HOVER_MOVE) ac()
        return true
    }
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_UP) {
            if (ayar.acik) { ayar.kapat(); return true }
            val oran = if (acik) panel.cubukOrani(e.x, e.y) else null
            ac(); tiklandi?.invoke(oran)
        }
        return true
    }

    private inner class Donen(c: Context) : View(c) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = dp(3).toFloat(); strokeCap = Paint.Cap.ROUND; color = Color.WHITE }
        private val r = RectF()
        override fun onDraw(k: Canvas) {
            val b = p.strokeWidth
            r.set(b, b, width - b, height - b)
            k.drawArc(r, (SystemClock.uptimeMillis() % 1_000) * 0.36f, 100f, false, p)
            postInvalidateOnAnimation()
        }
    }

    /** Ad, saat, süreler ve çubuk. Çizimde nesne üretilmez; yazılar saniye değişince yenilenir. */
    private inner class Panel(c: Context, private val ad: String) : View(c) {
        var hedef = 0L
        private val kenarX = dp(48).toFloat()
        private val kenarY = dp(27).toFloat()
        private val baslikBoya = yazi(24f, Color.WHITE, Paint.Align.LEFT)
        private val saatBoya = yazi(22f, Color.WHITE, Paint.Align.RIGHT)
        private val bitisBoya = yazi(16f, 0xCCFFFFFF.toInt(), Paint.Align.RIGHT)
        private val gecenBoya = yazi(18f, Color.WHITE, Paint.Align.LEFT)
        private val kalanBoya = yazi(18f, Color.WHITE, Paint.Align.RIGHT)
        private val balonBoya = yazi(18f, 0xFF0B1224.toInt(), Paint.Align.CENTER)
        private val ipucuBoya = yazi(13f, 0x80FFFFFF.toInt(), Paint.Align.CENTER)
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val ustBoya = Paint()
        private val altBoya = Paint()
        private val r = RectF()
        private var baslik = ""
        private var saat = ""
        private var bitis = ""
        private var gecen = ""
        private var kalan = ""
        private var sonAnahtar = ""
        private var konum = 0L
        private var tampon = 0L
        private var sure = 0L
        private var canli = false
        private var solX = 0f
        private var sagX = 0f
        private var cubukY = 0f
        private val yenile = Runnable { tazele() }

        private fun yazi(sp: Float, renk: Int, hiza: Paint.Align) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, resources.displayMetrics); color = renk; textAlign = hiza; typeface = ORTA; fontFeatureSettings = "tnum"
        }

        override fun hasOverlappingRendering() = false

        override fun onSizeChanged(w: Int, h: Int, ew: Int, eh: Int) {
            ustBoya.shader = LinearGradient(0f, 0f, 0f, dp(140).toFloat(), 0xDD000000.toInt(), 0, Shader.TileMode.CLAMP)
            altBoya.shader = LinearGradient(0f, h - dp(170).toFloat(), 0f, h.toFloat(), 0, 0xEE000000.toInt(), Shader.TileMode.CLAMP)
            val yer = w - 2 * kenarX - bitisBoya.measureText("Bitiş 00:00") - dp(32)
            baslik = TextUtils.ellipsize(ad, baslikBoya, yer.coerceAtLeast(0f), TextUtils.TruncateAt.END).toString()
            solX = kenarX + gecenBoya.measureText("0:00:00") + dp(16)
            sagX = w - kenarX - kalanBoya.measureText("-0:00:00") - dp(16)
            cubukY = h - kenarY - dp(12)
        }

        /** Oynatıcıdan değerleri alır; görünür olduğu sürece kendini yineler. */
        fun tazele() {
            removeCallbacks(yenile)
            val o = oynatici
            if (o != null) {
                canli = o.isCurrentMediaItemLive
                sure = o.duration.coerceAtLeast(0)
                konum = if (sariyor) hedef else o.currentPosition
                tampon = o.bufferedPosition
                val simdi = System.currentTimeMillis()
                val anahtar = "${konum / 1000}/${sure / 1000}/${simdi / 60_000}/$canli"
                if (anahtar != sonAnahtar) {
                    sonAnahtar = anahtar
                    val dilim = TimeZone.getDefault()
                    saat = saatYaz(simdi, dilim)
                    bitis = if (canli || sure == 0L) "" else "Bitiş " + bitisSaati(simdi, konum, sure, dilim)
                    gecen = sureYaz(konum)
                    kalan = if (sure == 0L) "" else "-" + sureYaz(sure - konum)
                }
                invalidate()
            }
            if (acik) postDelayed(yenile, 250)
        }
        fun dur() { removeCallbacks(yenile) }

        fun cubukOrani(x: Float, y: Float): Float? =
            if (canli || sagX <= solX || abs(y - cubukY) > dp(20) || x < solX - dp(8) || x > sagX + dp(8)) null
            else ((x - solX) / (sagX - solX)).coerceIn(0f, 1f)

        private fun x(ms: Long) = if (sure > 0) solX + (sagX - solX) * (ms.toFloat() / sure).coerceIn(0f, 1f) else solX

        private fun serit(k: Canvas, son: Float, yari: Float, renk: Int) {
            p.color = renk; r.set(solX, cubukY - yari, son, cubukY + yari); k.drawRoundRect(r, yari, yari, p)
        }

        override fun onDraw(k: Canvas) {
            val w = width.toFloat()
            k.drawRect(0f, 0f, w, dp(140).toFloat(), ustBoya)
            k.drawRect(0f, height - dp(170).toFloat(), w, height.toFloat(), altBoya)
            val ust = kenarY - saatBoya.ascent()
            k.drawText(baslik, kenarX, ust, baslikBoya)
            k.drawText(saat, w - kenarX, ust, saatBoya)
            k.drawText(bitis, w - kenarX, ust + dp(24), bitisBoya)
            k.drawText("▲ Görüntü   ▼ Ayarlar", w / 2, height - dp(10).toFloat(), ipucuBoya)
            val taban = cubukY - (gecenBoya.ascent() + gecenBoya.descent()) / 2
            if (canli) {
                p.color = TURUNCU; k.drawCircle(kenarX + dp(6), cubukY, dp(6).toFloat(), p)
                k.drawText("CANLI", kenarX + dp(20), taban, gecenBoya)
                return
            }
            k.drawText(gecen, kenarX, taban, gecenBoya)
            k.drawText(kalan, w - kenarX, taban, kalanBoya)
            val yari = dp(if (sariyor) 10 else 6) / 2f
            val uc = x(konum)
            serit(k, sagX, yari, 0x33FFFFFF)
            serit(k, x(tampon), yari, 0x66FFFFFF)
            serit(k, uc, yari, TURUNCU)
            p.color = Color.WHITE; k.drawCircle(uc, cubukY, dp(if (sariyor) 11 else 8).toFloat(), p)
            if (sariyor) {
                val en = balonBoya.measureText(gecen) / 2 + dp(12)
                val m = uc.coerceIn(kenarX + en, (w - kenarX - en).coerceAtLeast(kenarX + en))
                val alt = cubukY - dp(20)
                r.set(m - en, alt - dp(34), m + en, alt); p.color = Color.WHITE; k.drawRoundRect(r, dp(8).toFloat(), dp(8).toFloat(), p)
                k.drawText(gecen, m, alt - dp(17) - (balonBoya.ascent() + balonBoya.descent()) / 2, balonBoya)
            }
        }
    }
}
