package com.mygtech.orbit

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.SubtitleView
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.WindowManager
import android.webkit.CookieManager
import android.widget.FrameLayout
import android.widget.Toast
import android.window.OnBackInvokedDispatcher
import androidx.annotation.OptIn
import androidx.media3.common.*
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView

private val BOY = listOf("Küçük" to 0.04f, "Orta" to 0.0533f, "Büyük" to 0.07f)

/** Yakalanan videoyu TV'nin donanım çözücüsüyle tam ekran oynatır. */
@OptIn(UnstableApi::class)
class OynaticiActivity : Activity() {
    private var oyn: ExoPlayer? = null
    private lateinit var ekran: PlayerView
    private lateinit var arayuz: OynaticiArayuz
    private var konum = 0L
    private var devamBakildi = false
    private var bitti = false
    private val sarma = Sarma()
    private val bas get() = intent.getLongExtra("bas", -1)
    private val gecmis by lazy { MainActivity.gecmis(this) }
    private val dil by lazy { getSharedPreferences("dil", 0) }
    private val yazilar by lazy {
        val ad = intent.getStringArrayExtra("yAd").orEmpty(); val d = intent.getStringArrayExtra("yDil").orEmpty()
        intent.getStringArrayExtra("yUrl").orEmpty().mapIndexed { i, u ->
            MediaItem.SubtitleConfiguration.Builder(Uri.parse(u)).setMimeType(MimeTypes.TEXT_VTT).setLanguage(d.getOrNull(i)?.ifEmpty { null })
                .setLabel(ad.getOrNull(i)?.ifEmpty { null } ?: if (d.getOrNull(i).isNullOrEmpty()) "Altyazı ${i + 1}" else null).build()
        }.toMutableList()
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or WindowManager.LayoutParams.FLAG_FULLSCREEN)
        ekran = PlayerView(this).apply { useController = false; setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER) }
        arayuz = OynaticiArayuz(this, intent.getStringExtra("ad").orEmpty())
        arayuz.tiklandi = ::tikla
        sarma.dinleyici = arayuz::sarma
        // Bantlar tam siyah: pencere, PlayerView ve shutter tema grisini göstermesin
        window.setBackgroundDrawable(ColorDrawable(Color.BLACK))
        ekran.setBackgroundColor(Color.BLACK); ekran.setShutterBackgroundColor(Color.BLACK)
        // Boyut [goruntuBoyu] ile hesaplanır; FILL, görüntü kutusunun verilen ölçüde kalmasını sağlar
        ekran.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FILL
        ekran.addOnLayoutChangeListener { _, l, t, r, b2, el, et, er, eb -> if (r - l != er - el || b2 - t != eb - et) ekran.post(::boyutUygula) }
        // Altyazı görüntü kutusundan çıkarılır: yakınlaştırınca ekran dışında kalmasın
        val yazi = ekran.subtitleView!!
        (yazi.parent as ViewGroup).removeView(yazi)
        yazi.setApplyEmbeddedStyles(false)
        yazi.setStyle(CaptionStyleCompat(Color.WHITE, Color.TRANSPARENT, Color.TRANSPARENT, CaptionStyleCompat.EDGE_TYPE_OUTLINE, 0xFF101010.toInt(), null))
        arayuz.acikDegisti = { yazi.setBottomPaddingFraction(if (it) 0.22f else SubtitleView.DEFAULT_BOTTOM_PADDING_FRACTION) }
        gorunumUygula()
        setContentView(FrameLayout(this).apply { setBackgroundColor(Color.BLACK); addView(ekran, FrameLayout.LayoutParams(-1, -1)); addView(yazi, FrameLayout.LayoutParams(-1, -1)); addView(arayuz, FrameLayout.LayoutParams(-1, -1)) }); konum = b?.getLong("k") ?: 0L
        // Android 16'da Geri tuşu finish()'e uğramayabiliyor; sonuç dönsün diye açıkça çağrılır
        if (Build.VERSION.SDK_INT >= 33) onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT) { geri() }
    }
    @Deprecated("Android istiyor") override fun onBackPressed() = geri()
    /** Ayar paneli açıksa bir üst düzeye çıkar; arayüz açık ve video oynuyorsa onu gizler, yoksa çıkar. */
    private fun geri() { if (arayuz.ayar.acik) arayuz.ayar.geri() else if (arayuz.acik && oyn?.playWhenReady == true) arayuz.kapat() else finish() }
    /** Kalıcı görüntü biçimi ve altyazı boyu. */
    private fun gorunumUygula() {
        boyutUygula()
        ekran.subtitleView?.setFractionalTextSize(BOY[dil.getInt("boy", 1)].second)
    }
    private fun goruntu() = goruntuOku(dil.all["goruntu"])
    private fun goruntuSec(g: Goruntu) { dil.edit().putString("goruntu", g.name).apply(); boyutUygula() }
    /** Yalnız görüntü kutusu ölçeklenir; altyazı ve arayüz ayrı katmanda kalır. */
    private fun boyutUygula() {
        val kutu = ekran.videoSurfaceView?.parent as? View ?: return
        if (ekran.width <= 0 || ekran.height <= 0) return
        val v = oyn?.videoSize ?: VideoSize.UNKNOWN
        val (g, y) = goruntuBoyu(v.width, v.height, v.pixelWidthHeightRatio, ekran.width, ekran.height, goruntu())
        val yer = kutu.layoutParams as FrameLayout.LayoutParams
        if (yer.width == g && yer.height == y && yer.gravity == Gravity.CENTER) return
        yer.width = g; yer.height = y; yer.gravity = Gravity.CENTER
        kutu.layoutParams = yer
    }
    private fun ayarBasliklari(p: Player): List<Baslik> {
        fun kalici(ad: String, anahtar: String, adlar: List<String>, varsayilan: Int) = Baslik(ad, adlar.mapIndexed { i, y ->
            Secenek(y, dil.getInt(anahtar, varsayilan) == i) { dil.edit().putInt(anahtar, i).apply(); gorunumUygula() }
        })
        val boyut = Baslik("Görüntü", Goruntu.values().map { g -> Secenek(g.ad, goruntu() == g) { goruntuSec(g) } })
        return izBasliklari(p) + boyut + kalici("Altyazı boyu", "boy", BOY.map { it.first }, 1)
    }
    private fun degistir() { oyn?.let { it.playWhenReady = !it.playWhenReady; arayuz.parla(it.playWhenReady) } }
    private fun tikla(oran: Float?) {
        val p = oyn ?: return
        if (oran == null) return degistir()
        if (!devamBakildi || !p.isCurrentMediaItemSeekable || p.duration <= 0) return
        sarma.sifirla()
        p.seekTo((p.duration * oran.toDouble()).toLong().coerceAtMost((p.duration - 2_000).coerceAtLeast(0)))
        arayuz.tazele()
    }
    /** Son konum, oynatıcı bırakılmadan (onStop'tan önce) okunur. Hiç başlamadıysa istenen "bas" geri döner. */
    override fun finish() {
        val son = if (devamBakildi || konum > 0) oyn?.currentPosition ?: konum else bas
        setResult(RESULT_OK, Intent().putExtra("son", son).putExtra("bitti", bitti))
        super.finish()
    }
    override fun onStart() {
        super.onStart()
        val url = intent.getStringExtra("url") ?: return finish()
        val h = intent.getBundleExtra("h") ?: Bundle()
        val http = DefaultHttpDataSource.Factory().setAllowCrossProtocolRedirects(true).setUserAgent(intent.getStringExtra("ua"))
            .setDefaultRequestProperties(h.keySet().associateWith { h.getString(it).orEmpty() })
        // Çerez her adrese kendi alan adına göre eklenir, başka sunucuya sızmaz
        val kaynak = ResolvingDataSource.Factory(http) { s ->
            CookieManager.getInstance().getCookie(s.uri.toString())?.let { s.withAdditionalHeaders(mapOf("Cookie" to it)) } ?: s
        }
        val tur = medyaTuru(intent.getStringExtra("tur"), url)
        oyn = ExoPlayer.Builder(this).setMediaSourceFactory(DefaultMediaSourceFactory(kaynak)).build().also { p ->
            ekran.player = p
            arayuz.oynatici = p; arayuz.ac()
            dilUygula(p)
            arayuz.ayar.kaynak = { ayarBasliklari(p) }
            fun oge() = MediaItem.Builder().setUri(url).setMimeType(tur).setSubtitleConfigurations(yazilar.toList()).build()
            p.addListener(object : Player.Listener {
                override fun onPlayerError(e: PlaybackException) {
                    Log.w(MainActivity.TAG, "oynatıcı", e)
                    if (yazilar.isEmpty()) return hata(url, e)
                    // Altyazı videoyu engellemesin: hatalı olan (bilinmiyorsa hepsi) çıkarılıp yeniden denenir
                    val bozuk = (e.cause as? HttpDataSource.HttpDataSourceException)?.dataSpec?.uri
                    if (!yazilar.removeAll { it.uri == bozuk }) yazilar.clear()
                    p.setMediaItem(oge(), p.currentPosition); p.prepare()
                }
                override fun onTrackSelectionParametersChanged(parameters: TrackSelectionParameters) = dilKaydet(parameters)
                override fun onTracksChanged(tracks: Tracks) = arayuz.ayar.tazele()
                override fun onVideoSizeChanged(v: VideoSize) { Log.i(MainActivity.TAG, "goruntu ${v.width}x${v.height}"); boyutUygula() }
                override fun onPlaybackStateChanged(d: Int) {
                    arayuz.yukleniyor(d == Player.STATE_BUFFERING)
                    if (d == Player.STATE_ENDED) { bitti = true; yaz(); finish(); return }
                    if (d != Player.STATE_READY || devamBakildi) return
                    devamBakildi = true
                    val k = gecmis.konum(intent.getStringExtra("sayfa").orEmpty(), p.duration)
                    val a = atlama(konum, bas, k, p.isCurrentMediaItemLive, p.duration) ?: return
                    p.seekTo(a.ms)
                    if (a.bildir) Toast.makeText(this@OynaticiActivity, "Kaldığın yerden: ${sureYaz(k)}", Toast.LENGTH_LONG).show()
                }
                override fun onPlayWhenReadyChanged(oynat: Boolean, neden: Int) = arayuz.oynatma(oynat)
                override fun onIsPlayingChanged(o: Boolean) { Log.i(MainActivity.TAG, "oynuyor=$o") }
            })
            p.setMediaItem(oge(), konum)
            p.playWhenReady = true; p.prepare(); ekran.postDelayed(kareAl, 8_000)
        }
    }
    /** Kayıtlı ses/altyazı dili; o dil yoksa oynatıcının varsayılanı kalır. "-": altyazı kapalı. */
    private fun dilUygula(p: Player) {
        val b = p.trackSelectionParameters.buildUpon()
        dil.getString("ses", null)?.let { b.setPreferredAudioLanguage(it) }
        dil.getString("yazi", null)?.let { if (it == "-") b.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true) else b.setPreferredTextLanguage(it) }
        p.trackSelectionParameters = b.build()
    }
    /** Menüden yapılan seçim: belli bir parça (override) ya da altyazıyı kapatma. */
    private fun dilKaydet(s: TrackSelectionParameters) {
        val e = dil.edit()
        fun secilen(tur: Int) = s.overrides.values.firstOrNull { it.type == tur }?.mediaTrackGroup?.getFormat(0)
        secilen(C.TRACK_TYPE_AUDIO)?.let { e.putString("ses", it.language) }
        val y = secilen(C.TRACK_TYPE_TEXT)
        if (y != null) e.putString("yazi", y.language)
        else if (C.TRACK_TYPE_TEXT in s.disabledTrackTypes || s.ignoredTextSelectionFlags and C.SELECTION_FLAG_DEFAULT != 0) e.putString("yazi", "-")
        e.apply()
    }
    private fun hata(url: String, e: PlaybackException) {
        if (isFinishing) return
        AlertDialog.Builder(this).setTitle("Video açılamadı").setMessage("${e.errorCodeName}\nKorumalı (DRM) videolar yalnızca kendi uygulamasında oynar.")
            .setPositiveButton("Sayfaya dön") { _, _ -> finish() }
            .setNeutralButton("Başka oynatıcı") { _, _ ->
                runCatching { startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(url), medyaTuru(intent.getStringExtra("tur"), url) ?: "video/*")) }; finish() }
            .setOnCancelListener { finish() }.show()
    }
    override fun dispatchKeyEvent(e: KeyEvent): Boolean {
        val ilkBasis = e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0
        if (arayuz.tus(e)) return true
        when (e.keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> if (ilkBasis) {
                if (arayuz.acik) goruntu().sonraki().let { goruntuSec(it); arayuz.bildir("Görüntü: ${it.ad}") }
                arayuz.ac()
            }
            KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_MENU -> if (ilkBasis && oyn != null) arayuz.ayarAc()
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_MEDIA_REWIND -> sarTusu(-1, e)
            KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> sarTusu(1, e)
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE ->
                if (ilkBasis) { arayuz.ac(); degistir() }
            KeyEvent.KEYCODE_MEDIA_PLAY -> if (ilkBasis) { arayuz.ac(); oyn?.play(); arayuz.parla(true) }
            KeyEvent.KEYCODE_MEDIA_PAUSE -> if (ilkBasis) { arayuz.ac(); oyn?.pause(); arayuz.parla(false) }
            KeyEvent.KEYCODE_MEDIA_STOP -> if (ilkBasis) finish()
            else -> return super.dispatchKeyEvent(e)
        }
        return true
    }
    private fun sarTusu(yon: Int, e: KeyEvent) {
        val p = oyn ?: return
        if (e.action == KeyEvent.ACTION_DOWN) arayuz.ac() // canlıda ya da sarılamayan videoda da arayüz açılır
        val simdi = SystemClock.uptimeMillis()
        // Kaldığın yere atlanmadan önce sarılmaz
        if (e.action == KeyEvent.ACTION_DOWN) sarma.bas(yon, e.repeatCount > 0, simdi, p.currentPosition, p.duration, devamBakildi && p.isCurrentMediaItemSeekable && !p.isCurrentMediaItemLive)
        else sarma.birak(simdi)
        ekran.removeCallbacks(sar); ekran.postDelayed(sar, Sarma.BEKLEME)
    }
    private val sar = Runnable { sarma.uygula(SystemClock.uptimeMillis())?.let { oyn?.seekTo(it); arayuz.tazele() } }
    /** Ana sayfadaki kart için görüntüden kare alınır; oynatıcı kapanırken yüzey gitmiş olabildiğinden ara ara yenilenir. */
    private val kareAl = object : Runnable { override fun run() {
        val y = ekran.videoSurfaceView as? SurfaceView; val p = oyn ?: return; val v = p.videoSize
        if (y != null && p.isPlaying && v.width > 0 && y.holder.surface.isValid) { val b = Bitmap.createBitmap(384, (384L * v.height / v.width).toInt().coerceIn(100, 400), Bitmap.Config.ARGB_8888); val sayfa = intent.getStringExtra("sayfa").orEmpty()
            runCatching { PixelCopy.request(y, b, { if (it == PixelCopy.SUCCESS) Resimler.kareYaz(applicationContext, sayfa, b) }, ekran.handler) } }
        ekran.postDelayed(this, 15_000) } }
    private fun yaz() { val p = oyn ?: return; if (!devamBakildi || p.isCurrentMediaItemLive || p.duration <= 0) return
        gecmis.izlendi(Izlenen(intent.getStringExtra("sayfa").orEmpty(), intent.getStringExtra("ad").orEmpty(), intent.getStringExtra("resim").orEmpty(), p.currentPosition, p.duration)) }
    override fun onStop() { ekran.removeCallbacks(kareAl); ekran.removeCallbacks(sar); sarma.sifirla(); arayuz.durdur(); yaz(); oyn?.let { konum = it.currentPosition; it.release() }; oyn = null; ekran.player = null; super.onStop() }
    override fun onSaveInstanceState(o: Bundle) { super.onSaveInstanceState(o); o.putLong("k", oyn?.currentPosition ?: konum) }
}
