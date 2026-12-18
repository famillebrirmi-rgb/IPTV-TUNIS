package tn.tv

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val result = ChannelRepository.load(this)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(Modifier.fillMaxSize()) { ChannelListScreen(result) }
            }
        }
    }
}

@Composable
fun ChannelListScreen(result: LoadResult) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        Header()
        when (result) {
            is LoadResult.Failure -> MessageCard(result.message, isError = true)
            is LoadResult.Success -> {
                if (result.warnings.isNotEmpty()) {
                    MessageCard(result.warnings.joinToString("\n"), isError = false)
                }
                LazyColumn {
                    items(result.channels) { channel ->
                        ChannelRow(channel) { onChannelClick(context, channel) }
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun Header() {
    Row(
        Modifier.fillMaxWidth().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "Tunisia TV",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.weight(1f)
        )
        Badge(BuildConfig.VERSION_NAME)
    }
}

@Composable
private fun Badge(label: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

@Composable
private fun MessageCard(message: String, isError: Boolean) {
    val container =
        if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant
    val content =
        if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content)
    ) {
        Text(message, Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ChannelRow(channel: Channel, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(channel.name) },
        supportingContent = {
            Text(if (channel.isConfigured) "Prête" else "URL manquante dans channels.json")
        },
        trailingContent = {
            Badge(if (channel.type == ChannelType.HLS) "HLS" else "Web / YouTube")
        },
        modifier = Modifier.clickable(onClick = onClick)
    )
}

private fun onChannelClick(context: Context, channel: Channel) {
    if (!channel.isConfigured) {
        Toast.makeText(
            context,
            "Ajoutez l'URL de ${channel.name} dans channels.json",
            Toast.LENGTH_LONG
        ).show()
        return
    }
    when (channel.type) {
        ChannelType.HLS -> context.startActivity(
            Intent(context, PlayerActivity::class.java)
                .putExtra(PlayerActivity.EXTRA_NAME, channel.name)
                .putExtra(PlayerActivity.EXTRA_URL, channel.url)
        )
        ChannelType.WEB -> openExternal(context, channel)
    }
}

private fun openExternal(context: Context, channel: Channel) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(channel.url)))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(
            context,
            "Aucune application ne peut ouvrir ce lien.",
            Toast.LENGTH_LONG
        ).show()
    }
}
