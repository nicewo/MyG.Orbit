package com.mygtech.orbit

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.KeyEvent
import android.view.WindowManager
import android.webkit.CookieManager
import androidx.annotation.OptIn
import androidx.media3.common.*
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView

/** Yakalanan videoyu TV'nin donanım çözücüsüyle tam ekran oynatır. */
@OptIn(UnstableApi::class)
class OynaticiActivity : Activity() {
    private var oyn: ExoPlayer? = null
    private lateinit var ekran: PlayerView
    private var konum = 0L

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or WindowManager.LayoutParams.FLAG_FULLSCREEN)
        ekran = PlayerView(this).apply { setShowNextButton(false); setShowPreviousButton(false); setShowSubtitleButton(true); setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING); controllerShowTimeoutMs = 3000 }
        setContentView(ekran); konum = b?.getLong("k") ?: 0L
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
        val tur = when { Regex("\\.m3u8", RegexOption.IGNORE_CASE).containsMatchIn(url) -> MimeTypes.APPLICATION_M3U8; Regex("\\.mpd", RegexOption.IGNORE_CASE).containsMatchIn(url) -> MimeTypes.APPLICATION_MPD; else -> null }
        oyn = ExoPlayer.Builder(this).setMediaSourceFactory(DefaultMediaSourceFactory(kaynak)).setSeekBackIncrementMs(10_000).setSeekForwardIncrementMs(30_000).build().also { p ->
            ekran.player = p
            p.addListener(object : Player.Listener {
                override fun onPlayerError(e: PlaybackException) { Log.w(MainActivity.TAG, "oynatıcı", e); hata(url, e) }
                override fun onVideoSizeChanged(v: VideoSize) { Log.i(MainActivity.TAG, "goruntu ${v.width}x${v.height}") }
                override fun onIsPlayingChanged(o: Boolean) { Log.i(MainActivity.TAG, "oynuyor=$o") }
            })
            p.setMediaItem(MediaItem.Builder().setUri(url).setMimeType(tur).build(), konum)
            p.playWhenReady = true; p.prepare()
        }
    }
    private fun hata(url: String, e: PlaybackException) {
        if (isFinishing) return
        AlertDialog.Builder(this).setTitle("Video açılamadı").setMessage("${e.errorCodeName}\nKorumalı (DRM) videolar yalnızca kendi uygulamasında oynar.")
            .setPositiveButton("Sayfaya dön") { _, _ -> finish() }
            .setNeutralButton("Başka oynatıcı") { _, _ ->
                runCatching { startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(url), if (".m3u8" in url) "application/x-mpegURL" else "video/*")) }; finish() }
            .setOnCancelListener { finish() }.show()
    }
    override fun dispatchKeyEvent(e: KeyEvent): Boolean = if (e.keyCode != KeyEvent.KEYCODE_BACK && ekran.dispatchKeyEvent(e)) true else super.dispatchKeyEvent(e)
    override fun onStop() { oyn?.let { konum = it.currentPosition; it.release() }; oyn = null; ekran.player = null; super.onStop() }
    override fun onSaveInstanceState(o: Bundle) { super.onSaveInstanceState(o); o.putLong("k", oyn?.currentPosition ?: konum) }
}
