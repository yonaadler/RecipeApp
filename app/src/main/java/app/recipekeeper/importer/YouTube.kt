package app.recipekeeper.importer

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

private val json = Json { ignoreUnknownKeys = true }

/** Returns the video's id, or null when [url] is not a YouTube video. */
fun youTubeId(url: String): String? {
    val parsed = url.toHttpUrlOrNull() ?: return null
    val host = parsed.host.removePrefix("www.").removePrefix("m.").removePrefix("music.")
    val path = parsed.pathSegments
    val id = when (host) {
        "youtu.be" -> path.firstOrNull()
        "youtube.com" -> when (path.firstOrNull()) {
            "watch" -> parsed.queryParameter("v")
            "shorts", "live", "embed" -> path.getOrNull(1)
            else -> null
        }
        else -> null
    }
    return id?.takeIf { Regex("[\\w-]{11}").matches(it) }
}

data class VideoPage(val title: String, val channel: String, val description: String, val captionsUrl: String?)

/** Reads the video's details from the data that YouTube's own watch page carries. */
fun parseVideoPage(html: String): VideoPage? {
    val marker = Regex("ytInitialPlayerResponse\\s*=\\s*\\{").find(html) ?: return null
    val objectText = balancedObject(html, marker.range.last) ?: return null
    val response = try {
        json.decodeFromJsonElement<PlayerResponse>(json.decodeFromString<JsonObject>(objectText))
    } catch (_: SerializationException) {
        return null
    }
    val details = response.videoDetails ?: return null
    val tracks = response.captions?.playerCaptionsTracklistRenderer?.captionTracks.orEmpty()
    // Captions written by a person beat automatic ones.
    val track = tracks.firstOrNull { it.kind != "asr" } ?: tracks.firstOrNull()
    return VideoPage(details.title, details.author, details.shortDescription, track?.baseUrl)
}

/** Joins the words of a caption file in YouTube's "json3" format. Empty when there are none. */
fun parseCaptions(body: String): String {
    if (body.isBlank()) return ""
    val captions = try {
        json.decodeFromString<Captions>(body)
    } catch (_: SerializationException) {
        return ""
    }
    return captions.events.joinToString(" ") { event -> event.segs.joinToString("") { it.utf8 } }
        .replace(Regex("\\s+"), " ").trim()
}

/** Returns the JSON object that starts at [start], ignoring braces inside strings. */
private fun balancedObject(text: String, start: Int): String? {
    var depth = 0
    var inString = false
    var i = start
    while (i < text.length) {
        when (val c = text[i]) {
            '\\' -> if (inString) i++
            '"' -> inString = !inString
            '{', '}' -> if (!inString) {
                depth += if (c == '{') 1 else -1
                if (depth == 0) return text.substring(start, i + 1)
            }
        }
        i++
    }
    return null
}

@Serializable
private data class PlayerResponse(val videoDetails: VideoDetails? = null, val captions: CaptionInfo? = null)

@Serializable
private data class VideoDetails(val title: String = "", val author: String = "", val shortDescription: String = "")

@Serializable
private data class CaptionInfo(val playerCaptionsTracklistRenderer: TrackList? = null)

@Serializable
private data class TrackList(val captionTracks: List<CaptionTrack> = emptyList())

@Serializable
private data class CaptionTrack(val baseUrl: String, val kind: String? = null)

@Serializable
private data class Captions(val events: List<CaptionEvent> = emptyList())

@Serializable
private data class CaptionEvent(val segs: List<CaptionSegment> = emptyList())

@Serializable
private data class CaptionSegment(val utf8: String = "")
