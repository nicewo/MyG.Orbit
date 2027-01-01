package com.mygtech.orbit

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.Gravity
import android.view.KeyEvent
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.View
import android.view.WindowManager
import android.webkit.CookieManager
import android.widget.FrameLayout
import android.widget.TextView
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

/** Yakalanan videoyu TV'nin donanım çözücüsüyle tam ekran oynatır. */
@OptIn(UnstableApi::class)
class OynaticiActivity : Activity() {
    private var oyn: ExoPlayer? = null
    private lateinit var ekran: PlayerView
    private lateinit var baslik: TextView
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
        ekran = PlayerView(this).apply { useController = false; setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING) }
        baslik = TextView(this).apply { text = intent.getStringExtra("ad"); textSize = 19f; typeface = ORTA; setTextColor(Color.WHITE); maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END; setPadding(dp(40), dp(26), dp(40), dp(46)); background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0xCC000000.toInt(), 0)) }
        setContentView(FrameLayout(this).apply { addView(ekran, FrameLayout.LayoutParams(-1, -1)); addView(baslik, FrameLayout.LayoutParams(-1, -2, Gravity.TOP)) }); konum = b?.getLong("k") ?: 0L
        // Android 16'da Geri tuşu finish()'e uğramayabiliyor; sonuç dönsün diye açıkça çağrılır
        if (Build.VERSION.SDK_INT >= 33) onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT) { finish() }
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
        // Film adı ilk 4 sn ve duraklayınca görünür
        val adSonu = SystemClock.uptimeMillis() + 4_000
        baslik.visibility = View.VISIBLE
        ekran.postDelayed({ if (oyn?.playWhenReady == true) baslik.visibility = View.GONE }, 4_000)
        oyn = ExoPlayer.Builder(this).setMediaSourceFactory(DefaultMediaSourceFactory(kaynak)).build().also { p ->
            ekran.player = p
            dilUygula(p)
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
                override fun onVideoSizeChanged(v: VideoSize) { Log.i(MainActivity.TAG, "goruntu ${v.width}x${v.height}") }
                override fun onPlaybackStateChanged(d: Int) {
                    if (d == Player.STATE_ENDED) { bitti = true; yaz(); finish(); return }
                    if (d != Player.STATE_READY || devamBakildi) return
                    devamBakildi = true
                    val k = gecmis.konum(intent.getStringExtra("sayfa").orEmpty(), p.duration)
                    val a = atlama(konum, bas, k, p.isCurrentMediaItemLive, p.duration) ?: return
                    p.seekTo(a.ms)
                    if (a.bildir) Toast.makeText(this@OynaticiActivity, "Kaldığın yerden: %d:%02d".format(k / 60_000, k / 1000 % 60), Toast.LENGTH_LONG).show()
                }
                override fun onPlayWhenReadyChanged(oynat: Boolean, neden: Int) { baslik.visibility = if (!oynat || SystemClock.uptimeMillis() < adSonu) View.VISIBLE else View.GONE }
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
        when (e.keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_MEDIA_REWIND -> sarTusu(-1, e)
            KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> sarTusu(1, e)
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE ->
                if (ilkBasis) oyn?.let { it.playWhenReady = !it.playWhenReady }
            KeyEvent.KEYCODE_MEDIA_PLAY -> if (ilkBasis) oyn?.play()
            KeyEvent.KEYCODE_MEDIA_PAUSE -> if (ilkBasis) oyn?.pause()
            KeyEvent.KEYCODE_MEDIA_STOP -> if (ilkBasis) finish()
            else -> return super.dispatchKeyEvent(e)
        }
        return true
    }
    private fun sarTusu(yon: Int, e: KeyEvent) {
        val p = oyn ?: return
        val simdi = SystemClock.uptimeMillis()
        // Kaldığın yere atlanmadan önce sarılmaz
        if (e.action == KeyEvent.ACTION_DOWN) sarma.bas(yon, e.repeatCount > 0, simdi, p.currentPosition, p.duration, devamBakildi && p.isCurrentMediaItemSeekable && !p.isCurrentMediaItemLive)
        else sarma.birak(simdi)
        ekran.removeCallbacks(sar); ekran.postDelayed(sar, Sarma.BEKLEME)
    }
    private val sar = Runnable { sarma.uygula(SystemClock.uptimeMillis())?.let { oyn?.seekTo(it) } }
    /** Ana sayfadaki kart için görüntüden kare alınır; oynatıcı kapanırken yüzey gitmiş olabildiğinden ara ara yenilenir. */
    private val kareAl = object : Runnable { override fun run() {
        val y = ekran.videoSurfaceView as? SurfaceView; val p = oyn ?: return; val v = p.videoSize
        if (y != null && p.isPlaying && v.width > 0 && y.holder.surface.isValid) { val b = Bitmap.createBitmap(384, (384L * v.height / v.width).toInt().coerceIn(100, 400), Bitmap.Config.ARGB_8888); val sayfa = intent.getStringExtra("sayfa").orEmpty()
            runCatching { PixelCopy.request(y, b, { if (it == PixelCopy.SUCCESS) Resimler.kareYaz(applicationContext, sayfa, b) }, ekran.handler) } }
        ekran.postDelayed(this, 15_000) } }
    private fun yaz() { val p = oyn ?: return; if (!devamBakildi || p.isCurrentMediaItemLive || p.duration <= 0) return
        gecmis.izlendi(Izlenen(intent.getStringExtra("sayfa").orEmpty(), intent.getStringExtra("ad").orEmpty(), intent.getStringExtra("resim").orEmpty(), p.currentPosition, p.duration)) }
    override fun onStop() { ekran.removeCallbacks(kareAl); ekran.removeCallbacks(sar); sarma.sifirla();yaz(); oyn?.let { konum = it.currentPosition; it.release() }; oyn = null; ekran.player = null; super.onStop() }
    override fun onSaveInstanceState(o: Bundle) { super.onSaveInstanceState(o); o.putLong("k", oyn?.currentPosition ?: konum) }
}
