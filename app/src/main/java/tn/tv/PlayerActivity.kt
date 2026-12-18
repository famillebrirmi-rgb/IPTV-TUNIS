package tn.tv

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.ui.PlayerView

/**
 * Lecteur plein écran (paysage) pour les chaînes de type "hls".
 * Le lecteur est créé dans onStart et libéré dans onStop pour ne rien garder en mémoire en arrière-plan.
 */
@OptIn(UnstableApi::class)
class PlayerActivity : ComponentActivity() {

    companion object {
        const val EXTRA_NAME = "channel_name"
        const val EXTRA_URL = "channel_url"
    }

    private var player: ExoPlayer? = null
    private lateinit var channelName: String
    private lateinit var channelUrl: String

    private lateinit var playerView: PlayerView
    private lateinit var loading: ProgressBar
    private lateinit var errorBox: LinearLayout
    private lateinit var errorText: TextView
    private lateinit var backButton: TextView

    private val listener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_BUFFERING -> loading.visibility = View.VISIBLE
                Player.STATE_READY -> {
                    loading.visibility = View.GONE
                    errorBox.visibility = View.GONE
                }
                Player.STATE_ENDED -> loading.visibility = View.GONE
                else -> Unit
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
                player?.let {
                    it.seekToDefaultPosition()
                    it.prepare()
                }
                return
            }
            loading.visibility = View.GONE
            errorText.text = describeError(error)
            errorBox.visibility = View.VISIBLE
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val name = intent.getStringExtra(EXTRA_NAME).orEmpty()
        val url = intent.getStringExtra(EXTRA_URL).orEmpty()
        if (url.isBlank()) {
            Toast.makeText(this, "URL de flux manquante.", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        channelName = name.ifBlank { "Chaîne" }
        channelUrl = url

        window.setBackgroundDrawable(ColorDrawable(Color.BLACK))
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        WindowCompat.setDecorFitsSystemWindows(window, false)

        setContentView(buildUi())
        hideSystemBars()
    }

    override fun onStart() {
        super.onStart()
        if (!isFinishing) startPlayback()
    }

    override fun onStop() {
        releasePlayer()
        super.onStop()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    // ---------- Lecture ----------

    private fun buildMediaSource(): MediaSource {
        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setUserAgent("TunisiaTV/${BuildConfig.VERSION_NAME}")
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(15_000)
        return HlsMediaSource.Factory(httpFactory)
            .setAllowChunklessPreparation(true)
            .createMediaSource(MediaItem.fromUri(channelUrl))
    }

    private fun startPlayback() {
        if (player != null) return
        errorBox.visibility = View.GONE
        loading.visibility = View.VISIBLE
        val exo = ExoPlayer.Builder(this).build()
        exo.addListener(listener)
        playerView.player = exo
        exo.setMediaSource(buildMediaSource())
        exo.prepare()
        exo.playWhenReady = true
        player = exo
    }

    private fun retryPlayback() {
        val exo = player
        if (exo == null) {
            startPlayback()
            return
        }
        errorBox.visibility = View.GONE
        loading.visibility = View.VISIBLE
        exo.setMediaSource(buildMediaSource())
        exo.prepare()
        exo.playWhenReady = true
    }

    private fun releasePlayer() {
        player?.let {
            it.removeListener(listener)
            it.release()
        }
        player = null
        if (::playerView.isInitialized) playerView.player = null
    }

    private fun describeError(error: PlaybackException): String {
        val http = error.cause as? HttpDataSource.InvalidResponseCodeException
        return when {
            http != null -> "Le serveur a refusé le flux (HTTP ${http.responseCode}). Vérifiez l'URL dans channels.json."
            error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
                "Connexion impossible. Vérifiez votre réseau."
            error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED ||
                error.errorCode == PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED ||
                error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED ||
                error.errorCode == PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED ->
                "Ce flux n'est pas un HLS (.m3u8) valide."
            else -> "Erreur de lecture : ${error.errorCodeName}"
        }
    }

    // ---------- Interface ----------

    private fun hideSystemBars() {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun buildUi(): FrameLayout {
        val match = ViewGroup.LayoutParams.MATCH_PARENT
        val wrap = ViewGroup.LayoutParams.WRAP_CONTENT

        val root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }

        backButton = TextView(this).apply {
            text = "‹  Retour  •  $channelName"
            setTextColor(Color.WHITE)
            textSize = 16f
            setBackgroundColor(0x66000000)
            setPadding(dp(16), dp(10), dp(16), dp(10))
            setOnClickListener { finish() }
        }

        playerView = PlayerView(this).apply {
            layoutParams = FrameLayout.LayoutParams(match, match)
            useController = true
            setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
            setControllerVisibilityListener(
                PlayerView.ControllerVisibilityListener { visibility ->
                    backButton.visibility = if (visibility == View.VISIBLE) View.VISIBLE else View.GONE
                }
            )
        }

        loading = ProgressBar(this).apply {
            layoutParams = FrameLayout.LayoutParams(wrap, wrap, Gravity.CENTER)
        }

        errorText = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(12), dp(24), dp(12))
        }
        val retry = Button(this).apply {
            text = "Réessayer"
            setOnClickListener { retryPlayback() }
        }
        val back = Button(this).apply {
            text = "Retour"
            setOnClickListener { finish() }
        }
        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            addView(retry)
            addView(back)
        }
        errorBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(0xDD000000.toInt())
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(match, match)
            isClickable = true
            addView(errorText)
            addView(buttons)
        }

        root.addView(playerView)
        root.addView(loading)
        root.addView(errorBox)
        root.addView(
            backButton,
            FrameLayout.LayoutParams(wrap, wrap, Gravity.TOP or Gravity.START)
        )
        return root
    }
}
