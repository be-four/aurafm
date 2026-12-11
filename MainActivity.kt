package com.aurafm.radio

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.PowerManager
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import android.util.Base64
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.media.app.NotificationCompat.MediaStyle
import java.io.File
import java.io.FileOutputStream

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private val publicSiteHost = "aura-fm-pi.vercel.app"
    private val baseAppUrl = "https://aura-fm-pi.vercel.app/"

    private val mediaControlReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.getStringExtra(MediaPlaybackService.EXTRA_ACTION) ?: return
            when (action) {
                MediaPlaybackService.ACTION_PLAY_PAUSE ->
                    webView.post { webView.evaluateJavascript("window.__auraNativePlayPause && window.__auraNativePlayPause();", null) }
                MediaPlaybackService.ACTION_NEXT ->
                    webView.post { webView.evaluateJavascript("window.__auraNativeNext && window.__auraNativeNext();", null) }
                MediaPlaybackService.ACTION_PREV ->
                    webView.post { webView.evaluateJavascript("window.__auraNativePrev && window.__auraNativePrev();", null) }
            }
        }
    }

    private val requestNotifPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, true)
        window.statusBarColor = Color.parseColor("#08080a")
        window.navigationBarColor = Color.parseColor("#08080a")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                requestNotifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        webView = WebView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(Color.parseColor("#08080a"))
            overScrollMode = WebView.OVER_SCROLL_NEVER
        }
        setContentView(webView)

        val settings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.databaseEnabled = true
        settings.mediaPlaybackRequiresUserGesture = false
        settings.allowFileAccess = true
        settings.cacheMode = WebSettings.LOAD_DEFAULT
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true

        webView.addJavascriptInterface(AuraAndroidBridge(), "AuraAndroid")
        webView.webChromeClient = WebChromeClient()

        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                val url = request?.url ?: return null
                if (url.host == publicSiteHost && (url.path.isNullOrEmpty() || url.path == "/" || url.path == "/index.html")) {
                    return try {
                        val stream = assets.open("index.html")
                        WebResourceResponse("text/html", "UTF-8", stream)
                    } catch (e: Exception) {
                        null
                    }
                }
                return super.shouldInterceptRequest(view, request)
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val uri = request?.url ?: return false
                if (uri.host == publicSiteHost) {
                    return false
                }
                return try {
                    startActivity(Intent(Intent.ACTION_VIEW, uri))
                    true
                } catch (e: Exception) {
                    false
                }
            }
        }

        val receiverFilter = IntentFilter(MediaPlaybackService.BROADCAST_MEDIA_ACTION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(mediaControlReceiver, receiverFilter, RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(mediaControlReceiver, receiverFilter)
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) {
                    webView.goBack()
                } else {
                    moveTaskToBack(true)
                }
            }
        })

        webView.loadUrl(resolveStartUrl(intent))
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val url = resolveStartUrl(intent)
        if (url != baseAppUrl) {
            webView.loadUrl(url)
        }
    }

    private fun resolveStartUrl(intent: Intent?): String {
        val data: Uri = intent?.data ?: return baseAppUrl
        val query = data.encodedQuery
        return if (!query.isNullOrBlank()) "$baseAppUrl?$query" else baseAppUrl
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(mediaControlReceiver)
        } catch (_: Exception) {}
        webView.destroy()
        super.onDestroy()
    }

    inner class AuraAndroidBridge {
        @JavascriptInterface
        fun shareLink(title: String, text: String, url: String) {
            runOnUiThread {
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, title)
                    putExtra(Intent.EXTRA_TEXT, "$text\n$url")
                }
                startActivity(Intent.createChooser(sendIntent, "Share via"))
            }
        }

        @JavascriptInterface
        fun shareImageBase64(base64Data: String, fileName: String, title: String, text: String, url: String) {
            try {
                val bytes = Base64.decode(base64Data, Base64.DEFAULT)
                val cacheDir = File(cacheDir, "shared_cards").apply { mkdirs() }
                val outFile = File(cacheDir, fileName.ifBlank { "aura-share.png" })
                FileOutputStream(outFile).use { it.write(bytes) }
                val contentUri = FileProvider.getUriForFile(
                    this@MainActivity,
                    "${packageName}.fileprovider",
                    outFile
                )
                runOnUiThread {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, contentUri)
                        putExtra(Intent.EXTRA_SUBJECT, title)
                        putExtra(Intent.EXTRA_TEXT, "$text\n$url")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    startActivity(Intent.createChooser(shareIntent, "Share AURA Card"))
                }
            } catch (e: Exception) {
                shareLink(title, text, url)
            }
        }

        @JavascriptInterface
        fun updatePlaybackState(
            isPlaying: Boolean,
            title: String,
            artist: String,
            subtitle: String,
            artworkUrl: String
        ) {
            val svcIntent = Intent(this@MainActivity, MediaPlaybackService::class.java).apply {
                putExtra(MediaPlaybackService.EXTRA_IS_PLAYING, isPlaying)
                putExtra(MediaPlaybackService.EXTRA_TITLE, title)
                putExtra(MediaPlaybackService.EXTRA_ARTIST, artist)
                putExtra(MediaPlaybackService.EXTRA_SUBTITLE, subtitle)
            }
            if (isPlaying) {
                ContextCompat.startForegroundService(this@MainActivity, svcIntent)
            } else {
                startService(svcIntent)
            }
        }
    }
}

class MediaPlaybackService : Service() {

    companion object {
        const val CHANNEL_ID = "aura_fm_playback"
        const val NOTIF_ID = 1001
        const val BROADCAST_MEDIA_ACTION = "com.aurafm.radio.MEDIA_ACTION"
        const val EXTRA_ACTION = "action"
        const val ACTION_PLAY_PAUSE = "play_pause"
        const val ACTION_NEXT = "next"
        const val ACTION_PREV = "prev"

        const val EXTRA_IS_PLAYING = "is_playing"
        const val EXTRA_TITLE = "title"
        const val EXTRA_ARTIST = "artist"
        const val EXTRA_SUBTITLE = "subtitle"
    }

    private lateinit var mediaSession: MediaSessionCompat
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        mediaSession = MediaSessionCompat(this, "AuraFmSession").apply {
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onPlay() = emitAction(ACTION_PLAY_PAUSE)
                override fun onPause() = emitAction(ACTION_PLAY_PAUSE)
                override fun onSkipToNext() = emitAction(ACTION_NEXT)
                override fun onSkipToPrevious() = emitAction(ACTION_PREV)
            })
            isActive = true
        }
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "AuraFM::AudioWakeLock")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) return START_NOT_STICKY

        when (intent.action) {
            ACTION_PLAY_PAUSE, ACTION_NEXT, ACTION_PREV -> {
                emitAction(intent.action!!)
                return START_STICKY
            }
        }

        val isPlaying = intent.getBooleanExtra(EXTRA_IS_PLAYING, false)
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "AURA FM"
        val artist = intent.getStringExtra(EXTRA_ARTIST) ?: "98.4 FM"
        val subtitle = intent.getStringExtra(EXTRA_SUBTITLE) ?: "Artist Radio"

        if (isPlaying) {
            if (wakeLock?.isHeld == false) {
                wakeLock?.acquire(6 * 60 * 60 * 1000L)
            }
        } else {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }

        mediaSession.setMetadata(
            MediaMetadataCompat.Builder()
                .putString(MediaMetadataCompat.METADATA_KEY_TITLE, title)
                .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, artist)
                .putString(MediaMetadataCompat.METADATA_KEY_ALBUM, subtitle)
                .build()
        )
        mediaSession.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setState(
                    if (isPlaying) PlaybackStateCompat.STATE_PLAYING else PlaybackStateCompat.STATE_PAUSED,
                    PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN,
                    1.0f
                )
                .setActions(
                    PlaybackStateCompat.ACTION_PLAY_PAUSE or
                        PlaybackStateCompat.ACTION_PLAY or
                        PlaybackStateCompat.ACTION_PAUSE or
                        PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                        PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS
                )
                .build()
        )

        val notification = buildNotification(isPlaying, title, artist)
        startForeground(NOTIF_ID, notification)
        if (!isPlaying) {
            stopForeground(STOP_FOREGROUND_DETACH)
        }
        return START_STICKY
    }

    private fun emitAction(action: String) {
        sendBroadcast(Intent(BROADCAST_MEDIA_ACTION).apply {
            setPackage(packageName)
            putExtra(EXTRA_ACTION, action)
        })
    }

    private fun buildNotification(isPlaying: Boolean, title: String, artist: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        fun actionIntent(action: String, reqCode: Int): PendingIntent {
            val i = Intent(this, MediaPlaybackService::class.java).apply { this.action = action }
            return PendingIntent.getService(
                this, reqCode, i,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(artist)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(openIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(isPlaying)
            .addAction(android.R.drawable.ic_media_previous, "Prev", actionIntent(ACTION_PREV, 1))
            .addAction(
                if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (isPlaying) "Pause" else "Play",
                actionIntent(ACTION_PLAY_PAUSE, 2)
            )
            .addAction(android.R.drawable.ic_media_next, "Next", actionIntent(ACTION_NEXT, 3))
            .setStyle(
                MediaStyle()
                    .setMediaSession(mediaSession.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
            )
            .build()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "AURA FM Playback",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Media playback controls for AURA FM"
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(ch)
        }
    }

    override fun onDestroy() {
        if (wakeLock?.isHeld == true) wakeLock?.release()
        mediaSession.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
