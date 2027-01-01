package com.mygtech.orbit

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.text.Html
import android.util.Log
import android.view.*
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.webkit.*
import android.widget.*
import java.net.URLEncoder
import kotlin.math.min

/** Kumanda ve fareyle gezilen tarayıcı; sayfadaki video akışlarını yakalar, TV oynatıcısında açar. */
@SuppressLint("SetJavaScriptEnabled", "SetTextI18n")
class MainActivity : Activity() {
    data class Video(val url: String, val baslik: Map<String, String>)

    private lateinit var web: WebView
    private lateinit var adres: EditText
    private lateinit var videoDugme: TextView
    private lateinit var yildiz: TextView
    private lateinit var kok: FrameLayout
    private lateinit var imlec: Imlec
    private val videolar = mutableListOf<Video>()
    private var tamEkran: View? = null
    private var tamEkranGeri: WebChromeClient.CustomViewCallback? = null
    private val ayar by lazy { getSharedPreferences("t", 0) }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        web = WebView(this).apply {
            setBackgroundColor(ZEMIN); isFocusableInTouchMode = true
            settings.apply {
                javaScriptEnabled = true; domStorageEnabled = true; useWideViewPort = true; loadWithOverviewMode = true
                mediaPlaybackRequiresUserGesture = true; allowFileAccess = false; allowContentAccess = false
                // WebView izini sil: bazı siteler uygulama içi görünümü reddediyor
                userAgentString = userAgentString.replace("; wv", "").replace(Regex("Version/\\S+ "), "")
            }
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            webViewClient = Istemci(); webChromeClient = Krom()
            setDownloadListener { url, _, _, mime, _ ->
                if (mime?.startsWith("video") == true || videoMu(url)) { ekle(Video(url, emptyMap())); oynat(videolar.last { it.url == url }) }
                else Toast.makeText(this@MainActivity, "Dosya indirme yok", Toast.LENGTH_SHORT).show()
            }
        }
        adres = EditText(this).apply {
            setSingleLine(); hint = "Adres yaz ya da ara"; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY); textSize = 15f
            imeOptions = EditorInfo.IME_ACTION_GO; inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI
            setSelectAllOnFocus(true); arkaPlan(this)
            setOnEditorActionListener { _, _, e -> if (e == null || e.action == KeyEvent.ACTION_DOWN) git(text.toString()); true }
        }
        yildiz = dugme("☆") { yildizla() }
        videoDugme = dugme("▶ Video yok") { videoSec() }
        val cubuk = LinearLayout(this).apply {
            setPadding(dp(8), dp(6), dp(8), dp(6)); setBackgroundColor(ZEMIN)
            listOf(dugme("◀") { if (web.canGoBack()) web.goBack() }, dugme("⌂") { anaSayfa() }, dugme("⟳") { web.reload() }).forEach { addView(it, olcu()) }
            addView(adres, LinearLayout.LayoutParams(0, -1, 1f).apply { marginStart = dp(6); marginEnd = dp(6) })
            addView(yildiz, olcu()); addView(videoDugme, olcu())
        }
        imlec = Imlec(this)
        val alan = FrameLayout(this).apply { addView(web); addView(imlec) }
        kok = FrameLayout(this).apply {
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(cubuk, LinearLayout.LayoutParams(-1, dp(52))); addView(alan, LinearLayout.LayoutParams(-1, 0, 1f))
            })
        }
        setContentView(kok)
        intent.data?.let { git(it.toString()) } ?: anaSayfa()
        web.requestFocus()
        Guncelleyici.denetle(this)
    }
    override fun onNewIntent(i: Intent) { super.onNewIntent(i); i.data?.let { git(it.toString()) } }

    // --- gezinme ---
    private fun git(s: String) {
        val t = s.trim(); if (t.isEmpty()) return
        val url = when {
            t.startsWith("http://", true) || t.startsWith("https://", true) -> t
            ' ' !in t && '.' in t -> "https://$t"
            else -> "https://www.google.com/search?q=" + URLEncoder.encode(t, "UTF-8")
        }
        getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(adres.windowToken, 0)
        web.loadUrl(url); web.requestFocus()
    }
    private fun favoriler(): MutableSet<String> = LinkedHashSet(ayar.getStringSet("fav", emptySet())!!)
    private fun anaSayfa() {
        val k = { ad: String, u: String -> "<a href=\"${Html.escapeHtml(u)}\">${Html.escapeHtml(ad)}</a>" }
        val hazir = listOf("Google" to "https://www.google.com", "TRT İzle" to "https://www.trtizle.com", "Vikipedi" to "https://tr.wikipedia.org", "Archive filmler" to "https://archive.org/details/feature_films")
        val fav = favoriler().sorted().joinToString("") { f -> val (u, ad) = f.split("\n", limit = 2).let { it[0] to it.getOrElse(1) { _ -> it[0] } }; k(ad, u) }
        web.loadDataWithBaseURL(null, """<html><head><meta charset=utf-8><meta name=viewport content="width=device-width"><style>
            body{background:#14171c;color:#9aa4b2;font-family:sans-serif;padding:24px}h3{font-weight:500}
            a{display:inline-block;width:190px;height:74px;line-height:74px;margin:6px;padding:0 10px;background:#2a303a;color:#fff;border-radius:12px;text-align:center;text-decoration:none;overflow:hidden;white-space:nowrap;text-overflow:ellipsis}
            a:hover,a:active{background:#1673d6}</style></head><body><h3>Siteler</h3>${hazir.joinToString("") { k(it.first, it.second) }}
            <h3>Yıldızladıkların</h3>${fav.ifEmpty { "Bir sitedeyken ☆ düğmesine bas, buraya eklenir." }}</body></html>""", "text/html", "utf-8", null)
        web.requestFocus()
    }
    private fun yildizla() {
        val u = web.url?.takeIf { it.startsWith("http") } ?: return
        val f = favoriler(); if (!f.removeAll { it.substringBefore("\n") == u }) f.add(u + "\n" + (web.title ?: u))
        ayar.edit().putStringSet("fav", f).apply(); yildizYaz()
    }
    private fun yildizYaz() { yildiz.text = if (favoriler().any { it.substringBefore("\n") == web.url }) "★" else "☆" }

    // --- video yakalama ---
    private fun videoMu(u: String) = VIDEO.containsMatchIn(u)
    private fun ekle(v: Video) {
        if (videolar.any { it.url == v.url }) return
        if (videolar.size >= 12) videolar.removeAt(videolar.size - 1)
        videolar.add(v); Log.i(TAG, "video bulundu: ${Uri.parse(v.url).host}"); videoYaz()
    }
    private fun videoYaz() {
        val n = videolar.size
        videoDugme.text = if (n == 0) "▶ Video yok" else "▶ TV'de oynat ($n)"
        videoDugme.tag = n > 0; arkaPlan(videoDugme)
    }
    private fun videoSec() {
        if (videolar.isEmpty()) { Toast.makeText(this, "Önce sayfadaki videoyu başlat", Toast.LENGTH_SHORT).show(); return }
        // Ana akış listeleri (m3u8/mpd) düz dosyalardan önce; aynı türde ilk istek genelde ana listedir
        val s = videolar.sortedBy { if (AKIS.containsMatchIn(it.url)) 0 else 1 }
        if (s.size == 1) { oynat(s[0]); return }
        AlertDialog.Builder(this).setTitle("Hangi video?").setItems(s.mapIndexed { i, v ->
            val u = Uri.parse(v.url); "${i + 1}. ${u.lastPathSegment?.take(50)}  ·  ${u.host}"
        }.toTypedArray()) { _, i -> oynat(s[i]) }.show().listView.apply { isFocusableInTouchMode = true; requestFocusFromTouch(); setSelection(0) } // ilk OK hemen oynatsın
    }
    private fun oynat(v: Video) {
        web.evaluateJavascript("document.querySelectorAll('video,audio').forEach(function(v){v.pause()})", null)
        startActivity(Intent(this, OynaticiActivity::class.java).putExtra("url", v.url).putExtra("baslik", web.title)
            .putExtra("ua", web.settings.userAgentString)
            .putExtra("h", Bundle().apply { v.baslik.forEach { (k, d) -> putString(k, d) } }))
    }

    private inner class Istemci : WebViewClient() {
        override fun shouldInterceptRequest(w: WebView, r: WebResourceRequest): WebResourceResponse? {
            val u = r.url.toString()
            if (!r.isForMainFrame && u.startsWith("http") && videoMu(u)) {
                val h = r.requestHeaders.filterKeys { it.equals("Referer", true) || it.equals("Origin", true) }
                runOnUiThread { ekle(Video(u, h)) }
            }
            return null
        }
        override fun shouldOverrideUrlLoading(w: WebView, r: WebResourceRequest) = r.url.scheme !in setOf("http", "https") // uygulama açtırma
        override fun onPageStarted(w: WebView, u: String, f: Bitmap?) { videolar.clear(); videoYaz(); adres.setText(if (u.startsWith("http")) u else ""); yildizYaz() }
        override fun doUpdateVisitedHistory(w: WebView, u: String, r: Boolean) { if (!adres.hasFocus()) adres.setText(if (u.startsWith("http")) u else ""); yildizYaz() }
        override fun onRenderProcessGone(w: WebView, d: RenderProcessGoneDetail): Boolean {
            // Bellek bitince sayfa süreci ölür; uygulama çökmesin, yeniden açılsın
            Toast.makeText(this@MainActivity, "Sayfa belleği doldu, yeniden açılıyor", Toast.LENGTH_LONG).show(); recreate(); return true
        }
    }
    private inner class Krom : WebChromeClient() {
        override fun onShowCustomView(v: View, c: CustomViewCallback) { tamEkran = v; tamEkranGeri = c; kok.addView(v, FrameLayout.LayoutParams(-1, -1)) }
        override fun onHideCustomView() { tamEkran?.let { kok.removeView(it) }; tamEkran = null; tamEkranGeri = null; web.requestFocus() }
        override fun getDefaultVideoPoster(): Bitmap = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
    }

    // --- kumanda: yön tuşları imleci gezdirir ---
    override fun dispatchKeyEvent(e: KeyEvent): Boolean {
        val bas = e.action == KeyEvent.ACTION_DOWN
        when (e.keyCode) {
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_MEDIA_PLAY -> { if (bas && e.repeatCount == 0) videoSec(); return true }
            KeyEvent.KEYCODE_BACK -> if (!bas) { geri(); return true } else return true
        }
        if (!web.hasFocus() || tamEkran != null) return super.dispatchKeyEvent(e)
        val adim = dp(6) + min(e.repeatCount, 20) * dp(1)
        when (e.keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> { if (bas && !imlec.tasi(0, -adim)) { if (e.repeatCount == 0 && !web.canScrollVertically(-1)) adres.requestFocus() else kaydir(1f) } }
            KeyEvent.KEYCODE_DPAD_DOWN -> if (bas && !imlec.tasi(0, adim)) kaydir(-1f)
            KeyEvent.KEYCODE_DPAD_LEFT -> if (bas) imlec.tasi(-adim, 0)
            KeyEvent.KEYCODE_DPAD_RIGHT -> if (bas) imlec.tasi(adim, 0)
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> if (!imlec.acik) return super.dispatchKeyEvent(e) else if (e.repeatCount == 0) tikla(bas)
            else -> return super.dispatchKeyEvent(e)
        }
        return true
    }
    private var basma = 0L
    private fun tikla(bas: Boolean) {
        val t = SystemClock.uptimeMillis(); if (bas) basma = t
        MotionEvent.obtain(basma, t, if (bas) MotionEvent.ACTION_DOWN else MotionEvent.ACTION_UP, imlec.ix, imlec.iy, 0).let {
            it.source = InputDevice.SOURCE_TOUCHSCREEN; web.dispatchTouchEvent(it); it.recycle() }
    }
    private fun kaydir(y: Float) {
        val t = SystemClock.uptimeMillis()
        val p = MotionEvent.PointerProperties().apply { id = 0; toolType = MotionEvent.TOOL_TYPE_MOUSE }
        val c = MotionEvent.PointerCoords().apply { x = imlec.ix; this.y = imlec.iy; setAxisValue(MotionEvent.AXIS_VSCROLL, y) }
        MotionEvent.obtain(t, t, MotionEvent.ACTION_SCROLL, 1, arrayOf(p), arrayOf(c), 0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_MOUSE, 0).let { web.dispatchGenericMotionEvent(it); it.recycle() }
    }
    override fun dispatchGenericMotionEvent(e: MotionEvent): Boolean { if (e.action == MotionEvent.ACTION_HOVER_MOVE) imlec.gizle(); return super.dispatchGenericMotionEvent(e) }
    private var sonGeri = 0L
    private fun geri() {
        when {
            tamEkran != null -> tamEkranGeri?.onCustomViewHidden()
            web.canGoBack() -> web.goBack()
            SystemClock.uptimeMillis() - sonGeri < 2500 -> finish()
            else -> { sonGeri = SystemClock.uptimeMillis(); Toast.makeText(this, "Çıkmak için bir daha bas", Toast.LENGTH_SHORT).show() }
        }
    }

    override fun onPause() { web.onPause(); super.onPause() }
    override fun onResume() { super.onResume(); web.onResume() }
    override fun onDestroy() { (web.parent as? ViewGroup)?.removeView(web); web.destroy(); super.onDestroy() }

    // --- görünüm ---
    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()
    private fun olcu() = LinearLayout.LayoutParams(-2, -1).apply { marginEnd = dp(4) }
    private fun arkaPlan(v: View) {
        val r = if (v.isFocused) MAVI else if (v.tag == true) TURUNCU else PANEL
        v.background = GradientDrawable().apply { setColor(r); cornerRadius = dp(10).toFloat() }
        v.setPadding(dp(14), 0, dp(14), 0)
    }
    private fun dugme(ad: String, f: () -> Unit) = TextView(this).apply {
        text = ad; gravity = Gravity.CENTER; setTextColor(Color.WHITE); textSize = 15f; isFocusable = true; arkaPlan(this)
        setOnFocusChangeListener { v, _ -> arkaPlan(v) }; setOnClickListener { f() }
    }

    companion object {
        const val TAG = "MYGORBIT"
        val ZEMIN = Color.parseColor("#14171C"); val PANEL = Color.parseColor("#2A303A")
        val MAVI = Color.parseColor("#1673D6"); val TURUNCU = Color.parseColor("#D9621A")
        val AKIS = Regex("\\.(m3u8|mpd)(\\?|#|$|/)", RegexOption.IGNORE_CASE)
        val VIDEO = Regex("\\.(m3u8|mpd|mp4|webm|mkv|mov)(\\?|#|$)", RegexOption.IGNORE_CASE)
    }
}

/** Kumanda imleci; 6 sn kullanılmazsa gizlenir. */
class Imlec(c: Context) : View(c) {
    var ix = -1f; private set
    var iy = -1f; private set
    var acik = false; private set
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val y by lazy { Path().apply { moveTo(0f, 0f); lineTo(0f, 20f); lineTo(5.5f, 15.5f); lineTo(9f, 23f); lineTo(12f, 21.5f); lineTo(8.7f, 14.3f); lineTo(15f, 14f); close() } }
    private val kapa = Runnable { gizle() }
    init { isClickable = false; isFocusable = false; alpha = 0f }
    fun gizle() { if (acik) { acik = false; alpha = 0f } }
    /** Kenara dayandıysa false döner (sayfa kaydırılır). */
    fun tasi(dx: Int, dy: Int): Boolean {
        if (ix < 0) { ix = width / 2f; iy = height / 2f }
        acik = true; alpha = 1f; removeCallbacks(kapa); postDelayed(kapa, 6000)
        val ex = ix; val ey = iy
        ix = (ix + dx).coerceIn(0f, width - 1f); iy = (iy + dy).coerceIn(0f, height - 1f); invalidate()
        return ix != ex || iy != ey
    }
    override fun onDraw(k: Canvas) {
        val o = resources.displayMetrics.density; k.translate(ix, iy); k.scale(o, o)
        p.style = Paint.Style.FILL; p.color = Color.WHITE; k.drawPath(y, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 1.5f; p.color = Color.BLACK; k.drawPath(y, p)
    }
}
