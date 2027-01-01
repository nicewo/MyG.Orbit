package com.mygtech.orbit

import android.content.Context
import android.graphics.*
import android.os.SystemClock
import android.view.View
import java.util.Random
import kotlin.math.*

/** Ana sayfanın arkası: yavaş dönen gezegen, yörüngeler ve yıldızlar. Yalnız ana sayfa açıkken çizilir. */
class Uzay(c: Context) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG); private val alan = RectF()
    private val r = Random(11); private val yildiz = List(3) { FloatArray(120) { i -> if (i % 2 == 0) r.nextFloat() * 960 else r.nextFloat() * 540 } }
    private val arka = Bitmap.createBitmap(960, 540, Bitmap.Config.ARGB_8888).also { b -> val k = Canvas(b); val q = Paint(Paint.DITHER_FLAG)
        q.shader = LinearGradient(0f, 0f, 500f, 540f, intArrayOf(0xFF070B18.toInt(), 0xFF0B1530.toInt(), 0xFF0A0F22.toInt()), null, Shader.TileMode.CLAMP); k.drawRect(0f, 0f, 960f, 540f, q)
        for ((x, y, rr, renk) in listOf(listOf(800f, 120f, 420f, 0x4D2B6BFF), listOf(620f, 470f, 360f, 0x332F1E7A), listOf(930f, 420f, 300f, 0x33FF6A1A), listOf(80f, 60f, 340f, 0x26205FBF))) {
            q.shader = RadialGradient(x as Float, y as Float, rr as Float, renk as Int, renk and 0xFFFFFF, Shader.TileMode.CLAMP); k.drawRect(0f, 0f, 960f, 540f, q) } }
    private val gezegen = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888).also { b -> val k = Canvas(b); val q = Paint(Paint.ANTI_ALIAS_FLAG)
        q.shader = RadialGradient(200f, 200f, 200f, intArrayOf(0x8C2F8DFF.toInt(), 0x402F8DFF, 0), floatArrayOf(0.72f, 0.82f, 1f), Shader.TileMode.CLAMP); k.drawCircle(200f, 200f, 200f, q)
        q.shader = RadialGradient(145f, 130f, 235f, intArrayOf(0xFF7CC4FF.toInt(), 0xFF1E90FF.toInt(), 0xFF0B3F9C.toInt(), 0xFF05173F.toInt()), floatArrayOf(0f, 0.35f, 0.72f, 1f), Shader.TileMode.CLAMP); k.drawCircle(200f, 200f, 148f, q)
        k.save(); k.clipPath(Path().apply { addCircle(200f, 200f, 148f, Path.Direction.CW) }); k.rotate(-24f, 200f, 200f); q.shader = null; val s = Random(4)
        for (i in 0 until 11) { q.color = if (i % 2 == 0) 0x1AFFFFFF else 0x1F03143A; val y = 60f + i * 27 + s.nextFloat() * 10; k.drawOval(10f, y, 390f, y + 9 + s.nextFloat() * 16, q) }; k.restore() }
    private var acik = false
    private val kare = object : Runnable { override fun run() { if (acik) { invalidate(); postDelayed(this, 40) } } }
    fun calis(a: Boolean) { if (acik == a) return; acik = a; removeCallbacks(kare); if (a) post(kare) }

    private val cx = 770f; private val cy = 98f
    private val yorunge = arrayOf(floatArrayOf(150f, 46f, 15f), floatArrayOf(196f, 62f, 26f), floatArrayOf(246f, 80f, 41f))
    private fun yay(k: Canvas, i: Int, on: Boolean) { val y = yorunge[i]; p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND; p.strokeWidth = if (i == 0) 5f else 1.2f
        p.color = if (i == 0) 0xFFFF7A1A.toInt() else 0x59BFD8FF; alan.set(-y[0], -y[1], y[0], y[1]); k.drawArc(alan, if (on) 0f else 180f, 180f, false, p); p.style = Paint.Style.FILL }
    private fun uydu(k: Canvas, i: Int, t: Float, on: Boolean) { val y = yorunge[i]; val a = t / y[2] * 2 * PI.toFloat() + i * 2.1f; if ((sin(a) >= 0) != on) return
        val b = (5.5f + 2.2f * sin(a)) * (if (i == 0) 1.35f else 0.8f); val x = y[0] * cos(a); val yy = y[1] * sin(a); val renk = intArrayOf(0xFFFF8A2E.toInt(), 0xFFCFE2FF.toInt(), 0xFFFFD9A0.toInt())[i]
        p.color = renk and 0xFFFFFF or 0x40000000; k.drawCircle(x, yy, b * 2.1f, p); p.color = renk; k.drawCircle(x, yy, b, p) }

    override fun onDraw(k: Canvas) {
        val ms = SystemClock.uptimeMillis(); val t = ms / 1000f; k.scale(width / 960f, height / 540f)
        alan.set(0f, 0f, 960f, 540f); p.color = Color.WHITE; k.drawBitmap(arka, null, alan, p); p.strokeCap = Paint.Cap.ROUND
        for (i in 0..2) { p.color = Color.argb((110 + 80 * sin(t * (0.5f + i * 0.3f) + i * 2)).toInt(), 225, 235, 255); p.strokeWidth = 0.9f + i * 0.5f; k.drawPoints(yildiz[i], p) }
        k.save(); k.translate(cx, cy); k.scale(0.66f, 0.66f); k.rotate(-20f)
        for (i in 2 downTo 0) { yay(k, i, false); uydu(k, i, t, false) }
        alan.set(-122f, -122f, 122f, 122f); p.color = Color.WHITE; k.drawBitmap(gezegen, null, alan, p)
        for (i in 0..2) { yay(k, i, true); uydu(k, i, t, true) }
        k.restore()
    }
}
