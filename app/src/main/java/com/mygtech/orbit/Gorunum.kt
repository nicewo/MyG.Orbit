package com.mygtech.orbit

import android.content.Context
import android.graphics.*
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.TextView
import kotlin.math.*

const val TURUNCU = 0xFFFF7A1A.toInt(); const val MAVI = 0xFF1E90FF.toInt()
fun View.dp(n: Int) = (n * resources.displayMetrics.density).toInt()
val ORTA: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
fun kutu(r: Int, renk: Int, cizgi: Int = 0, kalin: Int = 0) = GradientDrawable().apply { cornerRadius = r.toFloat(); setColor(renk); if (kalin > 0) setStroke(kalin, cizgi) }

enum class Simge { GERI, EV, YENILE, YILDIZ, YILDIZ_DOLU, KALKAN, KALKAN_KAPALI, OYNAT, ARA, DURAKLAT, AYAR }

/** Çizgi simgeler; yazı tipi simgeleri her televizyonda farklı göründüğü için elle çizilir. */
class SimgeCizim(private val tur: Simge, private val boy: Int, private val renk: Int = Color.WHITE) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = renk; style = Paint.Style.STROKE; strokeWidth = 2f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val y = Path()
    override fun getIntrinsicWidth() = boy; override fun getIntrinsicHeight() = boy
    override fun draw(c: Canvas) {
        c.save(); c.translate(bounds.left.toFloat(), bounds.top.toFloat()); c.scale(boy / 24f, boy / 24f); y.reset(); p.style = Paint.Style.STROKE
        when (tur) {
            Simge.GERI -> { y.moveTo(14.5f, 5f); y.lineTo(7.5f, 12f); y.lineTo(14.5f, 19f); c.drawPath(y, p) }
            Simge.EV -> { y.moveTo(4f, 11.5f); y.lineTo(12f, 4.5f); y.lineTo(20f, 11.5f); y.moveTo(6.2f, 10f); y.lineTo(6.2f, 19.5f); y.lineTo(17.8f, 19.5f); y.lineTo(17.8f, 10f); c.drawPath(y, p) }
            Simge.YENILE -> { c.drawArc(5f, 5f, 19f, 19f, -40f, 300f, false, p); y.moveTo(18.2f, 3.6f); y.lineTo(17.6f, 7.6f); y.lineTo(13.6f, 7f); c.drawPath(y, p) }
            Simge.YILDIZ, Simge.YILDIZ_DOLU -> { for (i in 0..9) { val a = -PI / 2 + i * PI / 5; val r = if (i % 2 == 0) 8.6 else 3.9; val u = (12 + r * cos(a)).toFloat(); val v = (12.6 + r * sin(a)).toFloat(); if (i == 0) y.moveTo(u, v) else y.lineTo(u, v) }; y.close()
                if (tur == Simge.YILDIZ_DOLU) { p.color = 0xFFFFC53D.toInt(); p.style = Paint.Style.FILL_AND_STROKE }; c.drawPath(y, p); p.color = renk }
            Simge.KALKAN, Simge.KALKAN_KAPALI -> { y.moveTo(12f, 3.6f); y.lineTo(19f, 6.2f); y.lineTo(19f, 11.5f); y.cubicTo(19f, 16f, 15.8f, 19f, 12f, 20.6f); y.cubicTo(8.2f, 19f, 5f, 16f, 5f, 11.5f); y.lineTo(5f, 6.2f); y.close()
                if (tur == Simge.KALKAN) { p.color = 0xFF5BE0A0.toInt(); c.drawPath(y, p); y.reset(); y.moveTo(8.8f, 12f); y.lineTo(11.2f, 14.4f); y.lineTo(15.4f, 9.6f); c.drawPath(y, p) } else { p.color = 0xFF8894A6.toInt(); c.drawPath(y, p); c.drawLine(4.5f, 20f, 19.5f, 4.5f, p) }; p.color = renk }
            Simge.OYNAT -> { y.moveTo(8f, 5f); y.lineTo(19f, 12f); y.lineTo(8f, 19f); y.close(); p.style = Paint.Style.FILL_AND_STROKE; c.drawPath(y, p) }
            Simge.ARA -> { c.drawCircle(10.5f, 10.5f, 6f, p); c.drawLine(15f, 15f, 19.5f, 19.5f, p) }
            Simge.DURAKLAT -> { p.strokeWidth = 4f; c.drawLine(8.5f, 6f, 8.5f, 18f, p); c.drawLine(15.5f, 6f, 15.5f, 18f, p); p.strokeWidth = 2f }
            Simge.AYAR -> { c.drawCircle(12f, 12f, 6f, p); c.drawCircle(12f, 12f, 2.2f, p); for (i in 0..7) { val a = i * PI / 4; val u = cos(a).toFloat(); val v = sin(a).toFloat(); c.drawLine(12 + 6 * u, 12 + 6 * v, 12 + 9 * u, 12 + 9 * v, p) } }
        }
        c.restore()
    }
    override fun setAlpha(a: Int) {}; override fun setColorFilter(f: ColorFilter?) {}
    @Deprecated("Android istiyor") override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/** Yuvarlak köşeli düğme; seçilince beyaza döner. */
class Dugme(c: Context, yazi: String, simge: Simge? = null, private val f: () -> Unit) : TextView(c) {
    var vurgulu = false; set(v) { field = v; boya() }
    private var tur = simge
    init { text = yazi; textSize = 14f; typeface = ORTA; gravity = Gravity.CENTER; isFocusable = true; isClickable = true; setSingleLine(); setOnClickListener { f() }; setOnFocusChangeListener { _, _ -> boya() }; boya() }
    fun simge(s: Simge) { tur = s; boya() }
    private fun boya() {
        val renk = if (isFocused) 0xFF0B1224.toInt() else Color.WHITE; setTextColor(renk)
        background = kutu(dp(19), if (isFocused) Color.WHITE else if (vurgulu) TURUNCU else 0x1FFFFFFF)
        setCompoundDrawablesWithIntrinsicBounds(tur?.let { SimgeCizim(it, dp(20), renk) }, null, null, null); compoundDrawablePadding = if (text.isEmpty()) 0 else dp(7)
        val y = if (text.isEmpty()) dp(9) else dp(15); setPadding(y, 0, y, 0)
    }
}

/** Kumandayla gezen imleç: tuş basılı kaldıkça hızlanır, 6 sn kullanılmazsa gizlenir. */
class Imlec(c: Context) : View(c) {
    var ix = -1f; private set
    var iy = -1f; private set
    var acik = false; private set
    private var dalga = 0L
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val y = Path().apply { moveTo(0f, 0f); lineTo(0f, 20f); lineTo(5.5f, 15.5f); lineTo(9f, 23f); lineTo(12f, 21.5f); lineTo(8.7f, 14.3f); lineTo(15f, 14f); close() }
    private val kapa = Runnable { gizle() }
    init { isClickable = false; isFocusable = false; alpha = 0f }
    fun gizle() { if (acik) { acik = false; animate().alpha(0f).setDuration(200).start() } }
    fun goster() { if (ix < 0) { ix = width / 2f; iy = height * 0.45f }; if (!acik) { acik = true; animate().cancel(); alpha = 1f }; removeCallbacks(kapa); postDelayed(kapa, 6000); invalidate() }
    fun bas() { dalga = android.os.SystemClock.uptimeMillis(); invalidate() }
    /** Gidilemeyen dikey miktarı döner; sayfa o kadar kaydırılır. */
    fun tasi(dx: Float, dy: Float): Float {
        goster(); val hy = iy + dy
        ix = (ix + dx).coerceIn(0f, width - dp(10).toFloat()); iy = hy.coerceIn(0f, height - dp(16).toFloat()) // ucu hep görünsün; invalidate()
        return hy - iy
    }
    override fun onDraw(k: Canvas) {
        if (ix < 0) return
        val o = resources.displayMetrics.density; k.translate(ix, iy); k.scale(o, o)
        val t = (android.os.SystemClock.uptimeMillis() - dalga) / 350f
        if (t < 1f) { p.style = Paint.Style.STROKE; p.strokeWidth = 3f * (1 - t); p.color = TURUNCU; k.drawCircle(0f, 0f, 6 + 22 * t, p); postInvalidateOnAnimation() }
        k.scale(1.25f, 1.25f); k.save(); k.translate(1.2f, 1.8f); p.style = Paint.Style.FILL; p.color = 0x59000000; k.drawPath(y, p); k.restore()
        p.color = Color.WHITE; k.drawPath(y, p); p.style = Paint.Style.STROKE; p.strokeJoin = Paint.Join.ROUND; p.strokeWidth = 1.6f; p.color = 0xFF12306B.toInt(); k.drawPath(y, p)
    }
}
