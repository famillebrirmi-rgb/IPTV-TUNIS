package tn.tv

import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import org.json.JSONArray

data class Channel(val name: String, val type: String, val url: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val json = assets.open("channels.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(json)
        val channels = (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Channel(o.getString("name"), o.optString("type", "hls"), o.optString("url", ""))
        }
        setContent { MaterialTheme(colorScheme = darkColorScheme()) { Surface { App(channels) } } }
    }
}

@Composable
fun App(channels: List<Channel>) {
    val ctx = LocalContext.current
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    var current by remember { mutableStateOf<Channel?>(null) }
    val player = remember { ExoPlayer.Builder(ctx).build() }
    DisposableEffect(Unit) { onDispose { player.release() } }

    fun select(c: Channel) {
        if (c.url.isBlank()) {
            Toast.makeText(ctx, "Ajoutez l'URL de ${c.name} dans channels.json", Toast.LENGTH_LONG).show()
            return
        }
        if (c.type == "web") {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(c.url)))
            return
        }
        current = c
        player.setMediaItem(MediaItem.fromUri(c.url))
        player.prepare()
        player.playWhenReady = true
    }

    val playerView: @Composable (Modifier) -> Unit = { m ->
        AndroidView(factory = { PlayerView(it).apply { this.player = player } }, modifier = m)
    }

    if (landscape && current != null) {
        playerView(Modifier.fillMaxSize())
    } else {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            if (current != null) {
                playerView(Modifier.fillMaxWidth().aspectRatio(16f / 9f))
                Text(current!!.name, Modifier.padding(16.dp), style = MaterialTheme.typography.titleMedium)
            }
            LazyColumn {
                items(channels) { c ->
                    ListItem(
                        headlineContent = { Text(c.name) },
                        modifier = Modifier.clickable { select(c) }
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}
