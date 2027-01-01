package com.mygtech.orbit

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.*
import android.net.Uri
import android.os.Bundle
import android.os.Message
import android.os.SystemClock
import android.util.Log
import android.view.*
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.webkit.*
import android.widget.*
import androidx.webkit.JavaScriptReplyProxy
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.net.URLEncoder
import kotlin.math.abs
import kotlin.math.min

/** Kumanda ve fareyle gezilen tarayıcı; sayfadaki video akışlarını yakalar, TV oynatıcısında açar. */
@SuppressLint("SetJavaScriptEnabled", "SetTextI18n")
class MainActivity : Activity(), Ev.Isler {
    private lateinit var web: WebView
    private lateinit var adres: EditText
    private lateinit var videoDugme: Dugme
    private lateinit var yildiz: Dugme
    private lateinit var kalkan: Dugme
    private lateinit var evDugme: Dugme
    private lateinit var kok: FrameLayout
    private lateinit var imlec: Imlec
    private lateinit var cubuk: LinearLayout
    private lateinit var hap: TextView
    private lateinit var ilerleme: View
    private lateinit var ev: Ev
    private val videolar = VideoListesi()
    private val basliklar = Basliklar()
    private val altyazilar = Altyazilar()
    private var tamEkran: View? = null
    private var tamEkranGeri: WebChromeClient.CustomViewCallback? = null
    private val ayar by lazy { getSharedPreferences("t", 0) }
    private val gecmis by lazy { gecmis(this) }
    private lateinit var engel: Engel
    @Volatile private var engelAcik = true
    private var engellenen = 0
    private var gecmisiSil = false
    private var bekleyenDevam: String? = null // karttan devam: bu adresin videosu beklenir
    private val devamBitti = Runnable { bekleyenDevam = null }
    private val evde get() = ev.visibility == View.VISIBLE

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        engel = Engel(assets.open("engel.txt").bufferedReader().use { it.readLines() }.asSequence())
        web = WebView(this).apply {
            setBackgroundColor(ZEMIN); isFocusableInTouchMode = true; isLongClickable = false; setOnLongClickListener { true }; isHapticFeedbackEnabled = false
            settings.apply {
                javaScriptEnabled = true; domStorageEnabled = true; useWideViewPort = true; loadWithOverviewMode = true
                mediaPlaybackRequiresUserGesture = true; allowFileAccess = false; allowContentAccess = false; setSupportMultipleWindows(true)
                // WebView izini sil: bazı siteler uygulama içi görünümü reddediyor
                userAgentString = userAgentString.replace("; wv", "").replace(Regex("Version/\\S+ "), "")
            }
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            webViewClient = Istemci(); webChromeClient = Krom()
            setDownloadListener { url, _, _, mime, _ ->
                if (mime?.startsWith("video") == true || videoMu(url)) { ekle(Video(url, emptyMap())); oynat(videolar.sirali().first { it.url == url }) }
                else bildir("Dosya indirme yok")
            }
        }
        Dinleyici.bagla(web, { if (!evde) ekle(it.copy(baslik = basliklar.al(it.url))) },
            { d, yanit -> if (!evde) durumGeldi(d, yanit) }, { if (durumlar.remove(it) != null) videoYaz() },
            { if (!evde) { videolar.yeniVideo(it, SystemClock.uptimeMillis()); videoYaz() } },
            { if (!evde) altyazilar.ekle(it) })
        adres = EditText(this).apply {
            setSingleLine(); hint = "Adres yaz ya da ara"; setTextColor(Color.WHITE); setHintTextColor(0x99FFFFFF.toInt()); textSize = 14f; showSoftInputOnFocus = false
            imeOptions = EditorInfo.IME_ACTION_GO or EditorInfo.IME_FLAG_NO_EXTRACT_UI; inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI
            setSelectAllOnFocus(true); setPadding(dp(16), 0, dp(16), 0)
            val boya = { background = kutu(dp(19), if (isFocused) 0xFF152C5C.toInt() else 0x1FFFFFFF, TURUNCU, if (isFocused) dp(2) else 0) }; boya(); setOnFocusChangeListener { _, _ -> boya() }
            setOnClickListener { getSystemService(InputMethodManager::class.java).showSoftInput(this, 0) }
            setOnEditorActionListener { _, _, e -> if (e == null || e.action == KeyEvent.ACTION_DOWN) git(text.toString()); true }
        }
        yildiz = Dugme(this, "", Simge.YILDIZ) { yildizla() }
        kalkan = Dugme(this, "", Simge.KALKAN) { kalkanDegistir() }
        videoDugme = Dugme(this, "Video yok", Simge.OYNAT) { videoSec() }
        evDugme = Dugme(this, "", Simge.EV) { anaSayfa() }
        cubuk = LinearLayout(this).apply {
            setPadding(dp(24), dp(9), dp(24), dp(9)); gravity = Gravity.CENTER_VERTICAL; background = android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0xFA0A1122.toInt(), 0xEB0A1122.toInt()))
            fun koy(v: View) = addView(v, LinearLayout.LayoutParams(-2, dp(38)).apply { marginEnd = dp(8) })
            koy(Dugme(context, "", Simge.GERI) { if (web.canGoBack()) web.goBack() else anaSayfa() }); koy(evDugme); koy(Dugme(context, "", Simge.YENILE) { web.reload() })
            addView(adres, LinearLayout.LayoutParams(0, dp(38), 1f).apply { marginEnd = dp(8) }); koy(kalkan); koy(yildiz); addView(videoDugme, LinearLayout.LayoutParams(-2, dp(38)))
        }
        imlec = Imlec(this); ilerleme = View(this).apply { setBackgroundColor(TURUNCU); pivotX = 0f; alpha = 0f }
        hap = TextView(this).apply { textSize = 15f; typeface = ORTA; setTextColor(Color.WHITE); gravity = Gravity.CENTER; setPadding(dp(22), 0, dp(22), 0); alpha = 0f; elevation = dp(8).toFloat(); compoundDrawablePadding = dp(9) }
        ev = Ev(this, gecmis, { favoriler().sorted().map { f -> Site(f.substringBefore("\n"), f.substringAfter("\n", f)) } }, { ayar.getStringSet("gizli", emptySet())!! }, this)
        kok = FrameLayout(this).apply {
            setBackgroundColor(ZEMIN); addView(web, FrameLayout.LayoutParams(-1, -1)); addView(cubuk, FrameLayout.LayoutParams(-1, dp(56), Gravity.TOP)); addView(ilerleme, FrameLayout.LayoutParams(-1, dp(3), Gravity.TOP))
            addView(imlec, FrameLayout.LayoutParams(-1, -1)); addView(ev, FrameLayout.LayoutParams(-1, -1)); addView(hap, FrameLayout.LayoutParams(-2, dp(44), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = dp(28) })
        }
        setContentView(kok)
        // Service worker üzerinden giden istekler WebViewClient'a düşmez
        ServiceWorkerController.getInstance().setServiceWorkerClient(object : ServiceWorkerClient() {
            override fun shouldInterceptRequest(r: WebResourceRequest) = yakala(r)
        })
        intent.data?.let { git(it.toString()) } ?: anaSayfa()
        Guncelleyici.denetle(this)
    }
    override fun onNewIntent(i: Intent) { super.onNewIntent(i); i.data?.let { git(it.toString()) } }

    // --- gezinme ---
    override fun git(s: String) {
        val t = s.trim(); if (t.isEmpty()) return
        val url = when {
            t.startsWith("http://", true) || t.startsWith("https://", true) -> t
            ' ' !in t && '.' in t -> "https://$t"
            else -> "https://www.google.com/search?q=" + URLEncoder.encode(t, "UTF-8")
        }
        getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(kok.windowToken, 0)
        if (evde) { gecmisiSil = true; web.visibility = View.VISIBLE; ev.kapa(); web.onResume() }
        bekleyenDevam = null; web.loadUrl(url); web.requestFocus(); cubukGoster()
    }
    override fun devam(v: Izlenen) { git(v.sayfa); bekleyenDevam = v.sayfa; web.removeCallbacks(devamBitti); web.postDelayed(devamBitti, 60_000); bildir("Video hazır olunca kaldığın yerden açılacak", 5000) }
    override fun favoriSil(u: String) { ayar.edit().putStringSet("fav", favoriler().apply { removeAll { it.substringBefore("\n") == u } }).apply() }
    override fun hazirGizle(u: String) { ayar.edit().putStringSet("gizli", ayar.getStringSet("gizli", emptySet())!! + u).apply() }
    override fun guncelle() = Guncelleyici.denetle(this, true)
    private fun favoriler(): MutableSet<String> = LinkedHashSet(ayar.getStringSet("fav", emptySet())!!)

    private fun anaSayfa() {
        dur(); web.stopLoading(); web.loadUrl("about:blank"); web.onPause(); videolar.temizle(); durumSil(); videoYaz(); bekleyenDevam = null; imlec.gizle(); hap.animate().alpha(0f).start()
        ev.ac(); ev.ara.requestFocus(); web.visibility = View.INVISIBLE; cubukGizle() // görünmeyen sayfa kumandayı kapmasın
    }
    private fun yildizla() {
        val u = web.url?.takeIf { it.startsWith("http") } ?: return
        val f = favoriler(); val vardi = f.removeAll { it.substringBefore("\n") == u }; if (!vardi) f.add(u + "\n" + (web.title ?: u))
        ayar.edit().putStringSet("fav", f).apply(); yildizYaz(); bildir(if (vardi) "Yıldız kaldırıldı" else "Ana sayfaya eklendi")
    }
    private fun yildizYaz() = yildiz.simge(if (favoriler().any { it.substringBefore("\n") == web.url }) Simge.YILDIZ_DOLU else Simge.YILDIZ)

    // --- reklam engeli ---
    private fun izinli() = ayar.getStringSet("reklamli", emptySet())!!
    private fun kalkanYaz(u: String) { engelAcik = Engel.kokAlan(Uri.parse(u).host) !in izinli(); kalkan.simge(if (engelAcik) Simge.KALKAN else Simge.KALKAN_KAPALI) }
    private fun kalkanDegistir() {
        val u = web.url?.takeIf { it.startsWith("http") } ?: return; val k = Engel.kokAlan(Uri.parse(u).host)
        val s = izinli(); ayar.edit().putStringSet("reklamli", if (k in s) s - k else s + k).apply(); kalkanYaz(u); web.reload()
        bildir(if (engelAcik) "$k: reklam engeli açık" else "$k: reklam engeli kapalı")
    }

    // --- üst çubuk ve bildirim ---
    private val cubukKapa = Runnable { if (!cubuk.hasFocus()) cubuk.animate().translationY(-cubuk.height.toFloat()).setDuration(220).start() else cubukGoster() }
    private fun cubukGoster(sure: Long = 3500) { cubuk.animate().translationY(0f).setDuration(160).start(); cubuk.removeCallbacks(cubukKapa); cubuk.postDelayed(cubukKapa, sure) }
    private fun cubukGizle() { cubuk.removeCallbacks(cubukKapa); cubuk.animate().translationY(-cubuk.height.toFloat()).setDuration(160).start() }
    private val hapKapa = Runnable { hap.animate().alpha(0f).setDuration(250).start() }
    private fun bildir(s: String, sure: Long = 2600, video: Boolean = false) {
        hap.text = s; hap.background = kutu(hap.dp(22), if (video) 0xF2E8650A.toInt() else 0xF2182744.toInt(), 0x40FFFFFF, 2); hap.setCompoundDrawablesWithIntrinsicBounds(if (video) SimgeCizim(Simge.OYNAT, hap.dp(18)) else null, null, null, null)
        hap.animate().alpha(1f).setDuration(160).start(); hap.removeCallbacks(hapKapa); hap.postDelayed(hapKapa, sure)
    }

    // --- video yakalama ---
    private fun videoMu(u: String) = VIDEO.containsMatchIn(u)
    /** Sayfanın ve service worker'ın istekleri: reklamı keser, video akışını listeye alır. Arka plan iş parçacığında çalışır. */
    private fun yakala(r: WebResourceRequest): WebResourceResponse? {
        if (r.isForMainFrame) return null
        if (engelAcik && engel.reklamMi(r.url.host)) { engellenen++; return WebResourceResponse("text/plain", "utf-8", 204, "No Content", mapOf("Access-Control-Allow-Origin" to "*"), ByteArrayInputStream(ByteArray(0))) }
        val u = r.url.toString()
        if (u.startsWith("http")) {
            val h = basliklar.koy(u, r.requestHeaders)
            if (videoMu(u)) runOnUiThread { ekle(Video(u, h)) }
        }
        return null
    }
    /** Sayfanın mesajla bildirdiği akış güvenilmez: yalnız kullanıcı karttan geldiyse kendiliğinden oynatılır. */
    private fun ekle(v: Video) {
        val ilk = videolar.sayi == 0
        val yeni = videolar.ekle(v, SystemClock.uptimeMillis())
        // Devam isteği url yeni olmasa da işler
        val d = bekleyenDevam
        val devamEt = d != null && d == web.url
        if (devamEt) {
            bekleyenDevam = null
            web.postDelayed({ if (!evde && videolar.sayi > 0 && d == web.url) { sayfayiDurdur(); oynat(videolar.sirali()[0]) } }, 1500)
        }
        if (!yeni) return
        Log.i(TAG, "video bulundu: ${Uri.parse(v.url).host}"); videoYaz()
        if (ilk && !devamEt) bildir("TV'de oynat: OK'e basılı tut", 6000, true)
    }
    // --- sayfada oynayan video ---
    private class Kare(val d: Durum, val yanit: JavaScriptReplyProxy, val an: Long)
    private val durumlar = HashMap<String, Kare>()
    private var donus: JavaScriptReplyProxy? = null // oynatıcıdan dönünce konumun yazılacağı çerçeve
    private var durumAdresi = ""
    private val tazele = Runnable { videoYaz() }
    private fun durumSil() { durumlar.clear(); altyazilar.temizle(); donus = null }
    private fun durumAdres(u: String) { val a = u.substringBefore('#'); if (a != durumAdresi) { durumAdresi = a; durumSil() } }
    private fun durumGeldi(d: Durum, yanit: JavaScriptReplyProxy) {
        if (d.cerceve !in durumlar && durumlar.size >= 16) return
        durumlar[d.cerceve] = Kare(d, yanit, SystemClock.uptimeMillis()); videoYaz()
        videoDugme.removeCallbacks(tazele); videoDugme.postDelayed(tazele, BAYAT_MS + 100)
    }
    /** Oynayan (yoksa korumalı) çerçeve; sesi kesilen çerçeve gitmiş sayılır. */
    private fun kare(): Kare? {
        val sinir = SystemClock.uptimeMillis() - BAYAT_MS
        durumlar.values.removeAll { it.an < sinir }
        return durumlar.values.filter { it.d.oynuyor || it.d.drm }.maxWithOrNull(compareBy<Kare>({ it.d.oynuyor }, { it.an }))
    }

    private fun videoYaz() {
        val n = videolar.sayi; val k = kare()
        videoDugme.text = when {
            k == null -> if (n == 0) "Video yok" else "TV'de oynat" + if (n > 1) " ($n)" else ""
            k.d.drm -> "Korumalı video"
            Dinleyici.esle(k.d, videolar.sirali()) == null -> "Sayfada oynuyor"
            else -> "Oynatıcıda devam et"
        }
        videoDugme.vurgulu = if (k == null) n > 0 else !k.d.drm && Dinleyici.esle(k.d, videolar.sirali()) != null
    }
    @SuppressLint("RequiresFeature")
    private fun videoSec() {
        if (evde) return
        kare()?.let { k ->
            if (k.d.drm) { bildir("Korumalı video: yalnız sayfada izlenebilir"); return }
            val v = Dinleyici.esle(k.d, videolar.sirali())
            if (v == null) { bildir("Bu videonun akışı yakalanamadı, sayfada izlemeye devam et"); return }
            runCatching { k.yanit.postMessage("durdur") }
            val canli = k.d.sure < 0
            oynat(if (v.baslik.isEmpty()) v.copy(baslik = basliklar.al(v.url)) else v, if (canli) -1 else (k.d.t * 1000).toLong(), k.yanit.takeUnless { canli }, k.d.cerceve)
            return
        }
        if (videolar.sayi == 0) { bildir("Önce sayfadaki videoyu başlat"); return }
        val s = videolar.sirali(); if (s.size == 1) { oynat(s[0]); return }
        AlertDialog.Builder(this).setTitle("Hangi video?").setItems(s.mapIndexed { i, v ->
            val u = Uri.parse(v.url); "${i + 1}. ${u.lastPathSegment?.take(50)}  ·  ${u.host}"
        }.toTypedArray()) { _, i -> oynat(s[i]) }.show().listView.apply { isFocusableInTouchMode = true; requestFocusFromTouch(); setSelection(0) } // ilk OK hemen oynatsın
    }
    /** Oynatıcıdan dönen son konum (ms); -1: bilinmiyor. */
    private var sonKonum = -1L

    @SuppressLint("RequiresFeature")
    override fun onActivityResult(istek: Int, sonuc: Int, veri: Intent?) {
        super.onActivityResult(istek, sonuc, veri)
        if (istek != OYNATICI) return
        if (sonuc == RESULT_OK) sonKonum = veri?.getLongExtra("son", -1) ?: -1
        if (sonuc == RESULT_OK && sonKonum >= 0) donus?.let { runCatching { it.postMessage("git:${sonKonum / 1000.0}") } }
        donus = null
    }

    /** Çerçevelerdeki videoları durdurur; ana çerçeveyi [oynat] ayrıca durdurur. */
    @SuppressLint("RequiresFeature")
    private fun sayfayiDurdur() = durumlar.values.forEach { runCatching { it.yanit.postMessage("durdur") } }

    private fun oynat(v: Video, bas: Long = -1, geri: JavaScriptReplyProxy? = null, cerceve: String? = v.cerceve) {
        donus = geri; bekleyenDevam = null
        val yazi = altyazilar.al(cerceve)
        val sayfa = web.url.orEmpty(); val ad = web.title.orEmpty(); val ua = web.settings.userAgentString
        web.evaluateJavascript("(function(){document.querySelectorAll('video,audio').forEach(function(v){v.pause()});function m(p){var e=document.querySelector('meta[property=\"'+p+'\"]');return e?e.content:''}var v=document.querySelector('video[poster]');return {a:m('og:title'),r:m('og:image')||(v?v.poster:'')}})()") { c ->
            val j = runCatching { JSONObject(c) }.getOrDefault(JSONObject())
            @Suppress("DEPRECATION")
            startActivityForResult(Intent(this, OynaticiActivity::class.java).putExtra("url", v.url).putExtra("tur", v.tur).putExtra("bas", bas).putExtra("ua", ua).putExtra("sayfa", sayfa)
                .putExtra("ad", sadeAd(j.optString("a").ifBlank { ad }).take(200)).putExtra("resim", j.optString("r").takeIf { it.startsWith("http") }.orEmpty().take(1000))
                .putExtra("yUrl", yazi.map { it.url }.toTypedArray()).putExtra("yAd", yazi.map { it.ad }.toTypedArray()).putExtra("yDil", yazi.map { it.dil }.toTypedArray())
                .putExtra("h", Bundle().apply { v.baslik.forEach { (k, d) -> putString(k, d) } }), OYNATICI)
        }
    }

    /** "Film adı | Site" gibi başlıklardan site adını atar. */
    private fun sadeAd(s: String) = s.split(" | ", " : Free Download").first().trim().ifEmpty { s }

    private inner class Istemci : WebViewClient() {
        override fun shouldInterceptRequest(w: WebView, r: WebResourceRequest) = yakala(r)
        override fun shouldOverrideUrlLoading(w: WebView, r: WebResourceRequest): Boolean {
            if (r.url.scheme !in setOf("http", "https")) return true // uygulama açtırma
            if (r.isForMainFrame && engelAcik && engel.reklamMi(r.url.host)) { bildir("Reklam sayfası engellendi"); return true }
            return false
        }
        override fun onPageStarted(w: WebView, u: String, f: Bitmap?) {
            if (evde || !u.startsWith("http")) return
            videolar.temizle(); videolar.adresDegisti(u, SystemClock.uptimeMillis()); durumSil(); durumAdresi = u.substringBefore('#'); videoYaz(); engellenen = 0; adres.setText(u); yildizYaz(); kalkanYaz(u); cubukGoster()
        }
        override fun doUpdateVisitedHistory(w: WebView, u: String, r: Boolean) {
            if (evde || !u.startsWith("http")) return
            if (gecmisiSil) { gecmisiSil = false; w.clearHistory() } // ana sayfadan yeni gidiş: eski sayfalar geride kalmasın
            if (!adres.hasFocus()) adres.setText(u); yildizYaz()
            if (u != bekleyenDevam) bekleyenDevam = null
            videolar.adresDegisti(u, SystemClock.uptimeMillis()); durumAdres(u); videoYaz()
        }
        override fun onPageFinished(w: WebView, u: String) { if (!evde && u == w.url) { gecmis.ziyaret(u, w.title.orEmpty()); Log.i(TAG, "sayfa bitti, engellenen=$engellenen") } }
        override fun onRenderProcessGone(w: WebView, d: RenderProcessGoneDetail): Boolean {
            // Bellek bitince sayfa süreci ölür; uygulama çökmesin, yeniden açılsın
            Toast.makeText(this@MainActivity, "Sayfa belleği doldu, yeniden açılıyor", Toast.LENGTH_LONG).show(); recreate(); return true
        }
    }
    private inner class Krom : WebChromeClient() {
        override fun onProgressChanged(w: WebView, n: Int) { if (evde) return; ilerleme.scaleX = n / 100f; ilerleme.animate().alpha(if (n in 1..99) 1f else 0f).setDuration(if (n < 100) 80 else 400).start() }
        override fun onReceivedIcon(w: WebView, b: Bitmap) { Uri.parse(w.url ?: return).host?.let { Resimler.simgeKaydet(this@MainActivity, it, b) } }
        override fun onShowCustomView(v: View, c: CustomViewCallback) { dur(); imlec.gizle(); tamEkran = v; tamEkranGeri = c; kok.addView(v, FrameLayout.LayoutParams(-1, -1)) }
        override fun onHideCustomView() { tamEkran?.let { kok.removeView(it) }; tamEkran = null; tamEkranGeri = null; web.requestFocus() }
        override fun getDefaultVideoPoster(): Bitmap = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        /** Yeni pencere: gerçek bağlantılar aynı ekranda açılır, kendiliğinden fırlayan pencereler açılmaz. */
        override fun onCreateWindow(w: WebView, iletisim: Boolean, dokundu: Boolean, m: Message): Boolean {
            val t = w.hitTestResult; val hedef = t.extra.takeIf { t.type == WebView.HitTestResult.SRC_ANCHOR_TYPE }; val resim = t.type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE
            if (!dokundu) { bildir("Açılır pencere engellendi"); return false }
            val gecici = WebView(this@MainActivity)
            gecici.webViewClient = object : WebViewClient() {
                private var bitti = false
                private fun karar(u: Uri) { if (bitti) return; bitti = true
                    val h = Engel.kokAlan(u.host); val ayni = h == Engel.kokAlan(Uri.parse(web.url.orEmpty()).host)
                    if (u.scheme in setOf("http", "https") && !(engelAcik && engel.reklamMi(u.host)) && (!engelAcik || ayni || resim || hedef != null && Engel.kokAlan(Uri.parse(hedef).host) == h)) web.loadUrl(u.toString()) else bildir("Açılır pencere engellendi")
                    web.post { gecici.destroy() } }
                override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest): Boolean { karar(r.url); return true }
                override fun onPageStarted(v: WebView, u: String, f: Bitmap?) { if (u != "about:blank") { v.stopLoading(); karar(Uri.parse(u)) } }
            }
            (m.obj as WebView.WebViewTransport).webView = gecici; m.sendToTarget(); return true
        }
    }

    // --- kumanda: yön tuşları imleci gezdirir, basılı tutunca hızlanır ---
    private var yonX = 0; private var yonY = 0; private var yonBas = 0L; private var sonKare = 0L; private var hareket = false
    private val kare = object : Choreographer.FrameCallback {
        override fun doFrame(ns: Long) {
            if (!hareket) return
            val t = SystemClock.uptimeMillis(); val dt = min((t - sonKare) / 1000f, 0.05f); sonKare = t; val basili = (t - yonBas) / 1000f
            if (basili > 0.14f) { val hiz = min(200f + 850f * basili, 1000f) * resources.displayMetrics.density * dt; ilerlet(yonX * hiz, yonY * hiz) }
            Choreographer.getInstance().postFrameCallback(this)
        }
    }
    private fun ilerlet(dx: Float, dy: Float) {
        val artan = imlec.tasi(dx, dy)
        if (abs(artan) > 0.5f) kaydir(-artan / (64 * resources.displayMetrics.density)) else uzerinde()
    }
    private fun yon(x: Int, y: Int, e: KeyEvent): Boolean {
        if (e.action == KeyEvent.ACTION_UP) { if (x != 0) yonX = 0; if (y != 0) yonY = 0; if (yonX == 0 && yonY == 0) dur(); return true }
        if (e.repeatCount > 0) return true
        if (y < 0 && imlec.iy <= 0f && imlec.acik && !web.canScrollVertically(-1) || y < 0 && !imlec.acik && !web.canScrollVertically(-1) && cubuk.translationY == 0f) { cubukGoster(); evDugme.requestFocus(); dur(); return true }
        if (cubuk.translationY == 0f && y > 0) cubukGizle()
        if (x != 0) yonX = x; if (y != 0) yonY = y; yonBas = SystemClock.uptimeMillis(); val a = 12 * resources.displayMetrics.density; ilerlet(x * a, y * a)
        if (!hareket) { hareket = true; sonKare = SystemClock.uptimeMillis(); Choreographer.getInstance().postFrameCallback(kare) }
        return true
    }
    private fun dur() { hareket = false; yonX = 0; yonY = 0 }

    private var uzunOldu = false
    private var tamBasilan: KeyEvent? = null // tam ekranda bekletilen OK; kısa basışsa sayfaya iletilir
    private val uzunBas = Runnable {
        uzunOldu = true
        if (tamEkran != null) videoSec()
        else { dokun(MotionEvent.ACTION_CANCEL); if (videolar.sayi > 0 || kare() != null) videoSec() else { cubukGoster(); evDugme.requestFocus() } }
    }
    private var geriUzun = false

    override fun dispatchKeyEvent(e: KeyEvent): Boolean {
        val bas = e.action == KeyEvent.ACTION_DOWN
        when (e.keyCode) {
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_MEDIA_PLAY -> { if (bas && e.repeatCount == 0) videoSec(); return true }
            KeyEvent.KEYCODE_MENU -> { if (bas && !evde) { cubukGoster(); evDugme.requestFocus() }; return true }
            KeyEvent.KEYCODE_BACK -> {
                if (bas) { if (e.repeatCount == 0) geriUzun = false; if (e.repeatCount > 0 && e.eventTime - e.downTime > 600 && !geriUzun && !evde) { geriUzun = true; tamEkranGeri?.onCustomViewHidden(); anaSayfa() } }
                else if (!geriUzun) geri()
                return true
            }
        }
        if (!evde && tamEkran != null && (e.keyCode == KeyEvent.KEYCODE_DPAD_CENTER || e.keyCode == KeyEvent.KEYCODE_ENTER)) {
            if (bas) { if (e.repeatCount == 0) { tamBasilan = KeyEvent(e); uzunOldu = false; web.postDelayed(uzunBas, 600) } }
            else { web.removeCallbacks(uzunBas); tamBasilan?.let { if (!uzunOldu) { super.dispatchKeyEvent(it); super.dispatchKeyEvent(e) } }; tamBasilan = null }
            return true
        }
        if (evde || tamEkran != null) return super.dispatchKeyEvent(e)
        if (!web.hasFocus()) { if (cubuk.hasFocus()) { if (bas && e.keyCode == KeyEvent.KEYCODE_DPAD_DOWN) { web.requestFocus(); cubukGizle(); imlec.goster(); return true }; cubukGoster() }; return super.dispatchKeyEvent(e) }
        when (e.keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> return yon(0, -1, e)
            KeyEvent.KEYCODE_DPAD_DOWN -> return yon(0, 1, e)
            KeyEvent.KEYCODE_DPAD_LEFT -> return yon(-1, 0, e)
            KeyEvent.KEYCODE_DPAD_RIGHT -> return yon(1, 0, e)
            KeyEvent.KEYCODE_PAGE_UP, KeyEvent.KEYCODE_CHANNEL_UP -> { if (bas) web.pageUp(false); return true }
            KeyEvent.KEYCODE_PAGE_DOWN, KeyEvent.KEYCODE_CHANNEL_DOWN -> { if (bas) web.pageDown(false); return true }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                if (e.keyCode == KeyEvent.KEYCODE_ENTER && !imlec.acik && getSystemService(InputMethodManager::class.java).isAcceptingText) return super.dispatchKeyEvent(e) // klavyeyle form doldururken
                if (bas && e.repeatCount == 0) { imlec.goster(); imlec.bas(); uzunOldu = false; dokun(MotionEvent.ACTION_DOWN); web.postDelayed(uzunBas, 600) }
                else if (!bas) { web.removeCallbacks(uzunBas); if (!uzunOldu) dokun(MotionEvent.ACTION_UP) }
                return true
            }
        }
        return super.dispatchKeyEvent(e)
    }
    private var basma = 0L
    private fun dokun(tur: Int) {
        val t = SystemClock.uptimeMillis(); if (tur == MotionEvent.ACTION_DOWN) basma = t
        MotionEvent.obtain(basma, t, tur, imlec.ix, imlec.iy, 0).let { it.source = InputDevice.SOURCE_TOUCHSCREEN; web.dispatchTouchEvent(it); it.recycle() }
    }
    private fun fare(tur: Int, kaydirma: Float) {
        val t = SystemClock.uptimeMillis()
        val p = MotionEvent.PointerProperties().apply { id = 0; toolType = MotionEvent.TOOL_TYPE_MOUSE }
        val c = MotionEvent.PointerCoords().apply { x = imlec.ix; this.y = imlec.iy; setAxisValue(MotionEvent.AXIS_VSCROLL, kaydirma) }
        MotionEvent.obtain(t, t, tur, 1, arrayOf(p), arrayOf(c), 0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_MOUSE, 0).let { web.dispatchGenericMotionEvent(it); it.recycle() }
    }
    private fun kaydir(y: Float) = fare(MotionEvent.ACTION_SCROLL, y)
    private fun uzerinde() = fare(MotionEvent.ACTION_HOVER_MOVE, 0f) // imlecin altındaki bağlantı parlasın, menüler açılsın
    override fun dispatchGenericMotionEvent(e: MotionEvent): Boolean { if (e.action == MotionEvent.ACTION_HOVER_MOVE) { imlec.gizle(); if (!evde && e.y < 4) cubukGoster() }; return super.dispatchGenericMotionEvent(e) }
    private var sonGeri = 0L
    private fun geri() {
        when {
            tamEkran != null -> tamEkranGeri?.onCustomViewHidden()
            evde -> if (SystemClock.uptimeMillis() - sonGeri < 2500) finish() else { sonGeri = SystemClock.uptimeMillis(); bildir("Çıkmak için bir daha bas", 2500) }
            cubuk.hasFocus() -> { web.requestFocus(); cubukGizle() }
            web.canGoBack() -> web.goBack()
            else -> anaSayfa()
        }
    }

    override fun onWindowFocusChanged(o: Boolean) { super.onWindowFocusChanged(o); if (!o) { dur(); web.removeCallbacks(uzunBas) } }
    override fun onPause() { dur(); web.onPause(); ev.canli(false); super.onPause() }
    override fun onResume() { super.onResume(); if (evde) { ev.doldur(); ev.canli(true); ev.ara.requestFocus() } else web.onResume() }
    override fun onDestroy() { ServiceWorkerController.getInstance().setServiceWorkerClient(null); (web.parent as? ViewGroup)?.removeView(web); web.destroy(); super.onDestroy() }

    companion object {
        const val TAG = "MYGORBIT"
        private const val OYNATICI = 1
        private const val BAYAT_MS = 3000L
        val ZEMIN = Color.parseColor("#0A1122")
        val VIDEO = Regex("\\.(m3u8|mpd|mp4|webm|mkv|mov)(\\?|#|$)", RegexOption.IGNORE_CASE)
        fun gecmis(c: android.content.Context): Gecmis { val p = c.applicationContext.getSharedPreferences("gecmis", 0); return Gecmis({ p.getString(it, null) }, { k, v -> p.edit().putString(k, v).apply() }) }
    }
}
