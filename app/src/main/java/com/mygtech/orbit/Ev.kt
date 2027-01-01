package com.mygtech.orbit

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.text.TextUtils
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.*

/** Ana sayfa: arama, yarım kalan videolar, siteler, yıldızlılar ve son gezilenler. */
@SuppressLint("ViewConstructor")
class Ev(c: Context, private val gecmis: Gecmis, private val favoriler: () -> List<Site>, private val gizli: () -> Set<String>, private val is_: Isler) : FrameLayout(c) {
    interface Isler { fun git(s: String); fun devam(v: Izlenen); fun favoriSil(u: String); fun hazirGizle(u: String); fun guncelle() }
    private val uzay = Uzay(c); private val sira = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; clipChildren = false; clipToPadding = false; setPadding(dp(48), dp(26), 0, dp(40)) }
    private val kay = Kaydirma(c).apply { isVerticalScrollBarEnabled = false; clipChildren = false; clipToPadding = false; isFocusable = false; addView(sira, LayoutParams(-1, -2)) }
    val ara = EditText(c)

    init {
        addView(uzay, LayoutParams(-1, -1)); addView(kay, LayoutParams(-1, -1)); isClickable = true
        ara.apply { setSingleLine(); hint = "Ara ya da adres yaz"; textSize = 18f; setTextColor(Color.WHITE); setHintTextColor(0xB3DCE8FF.toInt()); typeface = ORTA; imeOptions = EditorInfo.IME_ACTION_GO or EditorInfo.IME_FLAG_NO_EXTRACT_UI
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI; showSoftInputOnFocus = false
            setCompoundDrawablesWithIntrinsicBounds(SimgeCizim(Simge.ARA, dp(24), 0xFF9CC8FF.toInt()), null, null, null); compoundDrawablePadding = dp(12); setPadding(dp(20), 0, dp(20), 0)
            val boya = { background = kutu(dp(28), if (isFocused) 0xE6152C5C.toInt() else 0x8C14223F.toInt(), if (isFocused) TURUNCU else 0x40FFFFFF, if (isFocused) dp(2) else dp(1)) }; boya(); setOnFocusChangeListener { _, o -> boya(); if (o) post { kay.smoothScrollTo(0, 0) } }
            setOnClickListener { context.getSystemService(InputMethodManager::class.java).showSoftInput(this, 0) }
            setOnEditorActionListener { _, _, e -> if (e == null || e.action == KeyEvent.ACTION_DOWN) { val s = text.toString(); if (s.isNotBlank()) { setText(""); is_.git(s) } }; true } }
    }

    fun ac() { visibility = VISIBLE; doldur(); uzay.calis(true) }
    fun kapa() { visibility = GONE; uzay.calis(false) }
    fun canli(a: Boolean) = uzay.calis(a && visibility == VISIBLE)

    fun doldur() {
        sira.removeAllViews()
        sira.addView(TextView(context).apply { textSize = 30f; setTextColor(Color.WHITE); typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            text = android.text.SpannableString("MYG Orbit").apply { setSpan(android.text.style.ForegroundColorSpan(0xFF5DB2FF.toInt()), 4, 9, 0); setSpan(android.text.style.StyleSpan(Typeface.BOLD), 0, 3, 0) } })
        (ara.parent as? ViewGroup)?.removeView(ara); sira.addView(ara, LinearLayout.LayoutParams(dp(520), dp(54)).apply { topMargin = dp(16); bottomMargin = dp(8) })
        val v = gecmis.izlenenler()
        if (v.isNotEmpty()) satir("Kaldığın yerden", v.take(12).map { x -> kart(184, 104, x.ad, { is_.devam(x) }, { gecmis.videoSil(x.sayfa); doldur() }).also { k -> k.oran = x.oran; k.alt = sure(x.sure - x.konum) + " kaldı"; Resimler.kapak(context, x) { b -> k.kapak = b } } })
        val h = HAZIR.filter { it.url !in gizli() }
        if (h.isNotEmpty()) satir("Siteler", h.map { s -> siteKart(s) { is_.hazirGizle(s.url); doldur() } })
        val f = favoriler(); if (f.isNotEmpty()) satir("Yıldızladıkların", f.map { s -> siteKart(s) { is_.favoriSil(s.url); doldur() } })
        val g = gecmis.siteler(); if (g.isNotEmpty()) satir("Son gezdiklerin", g.take(15).map { s -> siteKart(s) { gecmis.siteSil(s.url); doldur() } })
        val alt = LinearLayout(context).apply { clipChildren = false }
        fun ekle(d: View) = alt.addView(d, LinearLayout.LayoutParams(-2, dp(38)).apply { marginEnd = dp(10) })
        ekle(Dugme(context, "Nasıl kullanılır?") { yardim() })
        if (v.isNotEmpty() || g.isNotEmpty()) ekle(Dugme(context, "Geçmişi temizle") { AlertDialog.Builder(context).setTitle("Geçmiş silinsin mi?").setMessage("Yarım kalan videolar ve gezdiğin siteler listeden silinir. Yıldızladıkların kalır.").setPositiveButton("Sil") { _, _ -> gecmis.temizle(); Resimler.temizle(context); doldur(); ara.requestFocus() }.setNegativeButton("Vazgeç", null).show().getButton(AlertDialog.BUTTON_NEGATIVE).requestFocus() })
        ekle(Dugme(context, "Güncelleme denetle") { is_.guncelle() })
        sira.addView(alt, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(26) })
    }
    private fun sure(ms: Long): String { val d = (ms / 60_000).coerceAtLeast(1); return if (d >= 60) "${d / 60} sa ${d % 60} dk" else "$d dk" }
    private fun satir(ad: String, l: List<View>) {
        sira.addView(TextView(context).apply { text = ad; textSize = 15f; setTextColor(0xFFDCE7F7.toInt()); typeface = ORTA }, LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(16) })
        val s = LinearLayout(context).apply { clipChildren = false; clipToPadding = false; setPadding(0, dp(9), dp(48), dp(5)) }; l.forEach { s.addView(it) }
        sira.addView(YanKaydirma(context).apply { isHorizontalScrollBarEnabled = false; clipChildren = false; clipToPadding = false; isFocusable = false; addView(s) }, LinearLayout.LayoutParams(-1, -2))
    }
    private fun siteKart(s: Site, sil: () -> Unit): Kart { val alan = Uri.parse(s.url).host.orEmpty(); return kart(132, 84, s.ad, { is_.git(s.url) }, sil).also { k -> k.harf = alan.removePrefix("www.").removePrefix("tr."); Resimler.simge(context, alan) { b -> k.simge = b } } }
    private fun kart(en: Int, boy: Int, ad: String, ac: () -> Unit, sil: () -> Unit) = Kart(context, ad).apply {
        layoutParams = LinearLayout.LayoutParams(dp(en), dp(boy)).apply { marginEnd = dp(13) }; setOnClickListener { ac() }
        setOnLongClickListener { AlertDialog.Builder(context).setTitle(ad).setItems(arrayOf("Aç", "Listeden kaldır")) { _, i -> if (i == 0) ac() else { sil(); ara.requestFocus() } }.show(); true } }
    private fun yardim() = AlertDialog.Builder(context).setTitle("Nasıl kullanılır?").setMessage("• Yön tuşları imleci gezdirir, basılı tutunca hızlanır. Kenara dayanınca sayfa kayar.\n• OK: tıkla.\n• OK'e basılı tut ya da Oynat tuşu: sayfadaki videoyu TV oynatıcısında aç.\n• Sayfanın en üstünde yukarı: adres çubuğu.\n• Geri: önceki sayfa. Geri'ye basılı tut: ana sayfa.\n• Kartlara basılı tut: listeden kaldır.\n• Kalkan: reklam engelini o site için aç ya da kapat.").setPositiveButton("Tamam", null).show()

    companion object {
        val HAZIR = listOf(Site("https://www.google.com", "Google"), Site("https://www.tabii.com", "tabii (TRT)"), Site("https://www.trtcocuk.net.tr", "TRT Çocuk"), Site("https://www.trthaber.com", "TRT Haber"), Site("https://tr.wikipedia.org", "Vikipedi"), Site("https://archive.org/details/feature_films", "Archive filmler"))
    }
}

/** Hazır kaydırıcı, hızlı basışta ekrandan çıkan seçimi başka karta atlatıyor; yön tuşları odak aramasına bırakılır. */
private class Kaydirma(c: Context) : ScrollView(c) {
    override fun executeKeyEvent(e: KeyEvent) = false
    /** Seçilen satırın başlığı da görünsün. */
    override fun computeScrollDeltaToGetChildRectOnScreen(r: Rect) = super.computeScrollDeltaToGetChildRectOnScreen(Rect(r).apply { top = if (top < dp(150)) 0 else top - dp(44); bottom += dp(34) })
}
private class YanKaydirma(c: Context) : HorizontalScrollView(c) { override fun executeKeyEvent(e: KeyEvent) = false }

/** Site ya da video kartı; seçilince büyür ve parlar. */
@SuppressLint("ViewConstructor")
class Kart(c: Context, private val ad: String) : View(c) {
    var simge: Bitmap? = null; set(v) { field = v; invalidate() }
    var kapak: Bitmap? = null; set(v) { field = v; invalidate() }
    var oran = -1f; var alt = ""; var harf = ""
    private val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG); private val y = android.text.TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = ORTA; color = Color.WHITE }; private val al = RectF(); private val kes = Path()
    init { isFocusable = true; isClickable = true; contentDescription = ad; setOnFocusChangeListener { v, o -> v.animate().scaleX(if (o) 1.09f else 1f).scaleY(if (o) 1.09f else 1f).setDuration(140).start(); v.elevation = if (o) dp(12).toFloat() else 0f; invalidate() }
        outlineProvider = object : android.view.ViewOutlineProvider() { override fun getOutline(v: View, o: Outline) { o.setRoundRect(0, 0, v.width, v.height, dp(14).toFloat()) } } }
    private fun renk(): Int { val h = (harf.ifEmpty { ad }.hashCode() and 0xFFFF) % 360; return Color.HSVToColor(floatArrayOf(h.toFloat(), 0.55f, 0.55f)) }
    override fun onDraw(k: Canvas) {
        val w = width.toFloat(); val h = height.toFloat(); val r = dp(14).toFloat(); al.set(0f, 0f, w, h); kes.reset(); kes.addRoundRect(al, r, r, Path.Direction.CW); k.save(); k.clipPath(kes)
        val kp = kapak; val video = oran >= 0; p.color = Color.WHITE
        if (kp != null) { val o = maxOf(w / kp.width, h / kp.height); val g = kp.width * o; val u = kp.height * o; al.set((w - g) / 2, (h - u) / 2, (w + g) / 2, (h + u) / 2); k.drawBitmap(kp, null, al, p) }
        else { val a = renk(); p.shader = LinearGradient(0f, 0f, w, h, a, Color.rgb(Color.red(a) / 4 + 8, Color.green(a) / 4 + 14, Color.blue(a) / 4 + 34), Shader.TileMode.CLAMP); k.drawRect(0f, 0f, w, h, p); p.shader = null }
        if (!video) { val s = simge; val b = dp(38).toFloat(); val cx = w / 2; val cy = dp(33).toFloat()
            if (s != null) { al.set(cx - b / 2 - dp(3), cy - b / 2 - dp(3), cx + b / 2 + dp(3), cy + b / 2 + dp(3)); p.color = Color.WHITE; k.drawRoundRect(al, dp(10).toFloat(), dp(10).toFloat(), p); al.inset(dp(3).toFloat(), dp(3).toFloat()); k.drawBitmap(s, null, al, p) }
            else { y.textSize = dp(30).toFloat(); y.textAlign = Paint.Align.CENTER; k.drawText(harf.take(1).uppercase(), cx, cy + dp(11), y); y.textAlign = Paint.Align.LEFT } }
        else { p.shader = LinearGradient(0f, h * 0.35f, 0f, h, 0, 0xE6050A16.toInt(), Shader.TileMode.CLAMP); k.drawRect(0f, 0f, w, h, p); p.shader = null
            y.textSize = dp(10).toFloat(); y.color = 0xFFFFC28F.toInt(); k.drawText(alt, dp(10).toFloat(), h - dp(28), y); y.color = Color.WHITE
            p.color = 0x59FFFFFF; k.drawRect(0f, h - dp(4), w, h, p); p.color = TURUNCU; k.drawRect(0f, h - dp(4), w * oran, h, p) }
        y.textSize = dp(12).toFloat(); val en = w - dp(18); val t = TextUtils.ellipsize(ad, y, en, TextUtils.TruncateAt.END).toString(); val gen = y.measureText(t)
        k.drawText(t, if (video) dp(10).toFloat() else (w - gen) / 2, h - dp(if (video) 13 else 10), y); k.restore()
        val q = dp(1).toFloat(); p.style = Paint.Style.STROKE; p.strokeWidth = if (isFocused) dp(3).toFloat() else q; p.color = if (isFocused) Color.WHITE else 0x26FFFFFF; val i = p.strokeWidth / 2; al.set(i, i, w - i, h - i); k.drawRoundRect(al, r - i, r - i, p); p.style = Paint.Style.FILL
    }
}
