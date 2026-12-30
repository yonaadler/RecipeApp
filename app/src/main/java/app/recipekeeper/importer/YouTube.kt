package app.recipekeeper.importer

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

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

/** What YouTube's watch page says about a video. [transcript] is empty until the page has shown it. */
@Serializable
data class Video(
    val title: String,
    val channel: String,
    val description: String,
    val hasCaptions: Boolean,
    val transcript: String,
)

/** Reads the answer of `res/raw/read_video.js`, which is null until the video's details are there. */
fun parseVideo(json: String): Video? = Json.decodeFromString<Video?>(json)

/**
 * Decides from repeated looks at the watch page when there is nothing more to wait for. The page
 * fills in bit by bit, so one look is never enough. Call [isComplete] once per look.
 */
class VideoWatcher(private val now: () -> Long) {
    private var last: Video? = null
    private var sameLooks = 0
    private var firstSeen = 0L

    fun isComplete(video: Video?): Boolean {
        if (video == null) return false
        if (last == null) firstSeen = now()
        sameLooks = if (video == last) sameLooks + 1 else 0
        last = video
        return when {
            video.transcript.isNotEmpty() -> sameLooks >= 1
            !video.hasCaptions -> sameLooks >= 2
            // The description alone may still hold the recipe.
            else -> now() - firstSeen > TRANSCRIPT_WAIT_MS
        }
    }

    private companion object {
        const val TRANSCRIPT_WAIT_MS = 30_000
    }
}
