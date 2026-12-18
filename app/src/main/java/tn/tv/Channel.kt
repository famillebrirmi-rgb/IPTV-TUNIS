package tn.tv

import android.content.Context
import org.json.JSONArray
import org.json.JSONException
import java.io.IOException

enum class ChannelType { HLS, WEB }

data class Channel(val name: String, val type: ChannelType, val url: String) {
    /** Une chaîne est utilisable seulement si une URL valide (http/https) est renseignée. */
    val isConfigured: Boolean get() = url.isNotBlank()
}

sealed class LoadResult {
    data class Success(val channels: List<Channel>, val warnings: List<String>) : LoadResult()
    data class Failure(val message: String) : LoadResult()
}

object ChannelRepository {
    private const val FILE_NAME = "channels.json"

    fun load(context: Context): LoadResult {
        val text = try {
            context.assets.open(FILE_NAME).bufferedReader().use { it.readText() }
        } catch (e: IOException) {
            return LoadResult.Failure("Fichier $FILE_NAME introuvable ou illisible dans les assets.")
        }

        val array = try {
            JSONArray(text)
        } catch (e: JSONException) {
            return LoadResult.Failure("channels.json est mal formé : ${e.message}")
        }

        val channels = mutableListOf<Channel>()
        val warnings = mutableListOf<String>()

        for (i in 0 until array.length()) {
            val position = i + 1
            val obj = array.optJSONObject(i)
            if (obj == null) {
                warnings += "Entrée n°$position ignorée : un objet JSON est attendu."
                continue
            }

            val name = if (obj.isNull("name")) "" else obj.optString("name").trim()
            if (name.isEmpty()) {
                warnings += "Entrée n°$position ignorée : champ \"name\" manquant."
                continue
            }

            val typeText = if (obj.isNull("type")) "hls" else obj.optString("type").trim().lowercase()
            val type = when (typeText) {
                "hls" -> ChannelType.HLS
                "web" -> ChannelType.WEB
                else -> {
                    warnings += "$name ignorée : type \"$typeText\" inconnu (attendu : hls ou web)."
                    continue
                }
            }

            var url = if (obj.isNull("url")) "" else obj.optString("url").trim()
            if (url.isNotEmpty() && !(url.startsWith("https://") || url.startsWith("http://"))) {
                warnings += "$name : URL invalide (doit commencer par http:// ou https://)."
                url = ""
            }

            channels += Channel(name, type, url)
        }

        if (channels.isEmpty()) {
            return LoadResult.Failure("Aucune chaîne valide dans channels.json.")
        }
        return LoadResult.Success(channels, warnings)
    }
}
