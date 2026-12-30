package app.recipekeeper.importer

import app.recipekeeper.data.Recipe
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

/** A recipe read from a link or text. [image] is the picture its page shows, if it has one. */
class ImportedRecipe(val recipe: Recipe, val image: ByteArray?)

/**
 * Finds the first web address in typed, pasted or shared text. Plain http becomes https, which
 * Android requires and nearly every site supports.
 */
fun firstUrl(text: String): String? =
    Regex("https?://\\S+").find(text)?.value
        ?.trimEnd('.', ',', ')', '"', '\'')
        ?.replaceFirst("http://", "https://")
        ?.takeIf { it.toHttpUrlOrNull() != null }

/** True when [text] is only a link, or a link with the few words apps add when sharing one. */
fun isLink(text: String): Boolean = firstUrl(text) != null && text.lines().count { it.isNotBlank() } <= 3

/**
 * Reads recipes from web pages, YouTube videos and pasted text. All calls block, so run them off
 * the main thread. [onProgress] receives short status lines for the screen.
 */
class RecipeImporter(private val reader: ClaudeRecipeReader, private val userAgent: String) {
    private val http = OkHttpClient.Builder()
        .callTimeout(40, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    fun fromText(text: String, onProgress: (String) -> Unit): ImportedRecipe {
        onProgress(READING)
        return ImportedRecipe(reader.readText(text).recipeOrThrow(), null)
    }

    fun fromPage(url: String, onProgress: (String) -> Unit): ImportedRecipe {
        onProgress("Opening the page…")
        val page = parseWebPage(get(url), url)
        onProgress(READING)
        val recipe = reader.readText("Web page: ${page.title}\n\n${page.text}").recipeOrThrow()
        return ImportedRecipe(recipe.copy(sourceUrl = url), page.imageUrl?.let(::imageOrNull))
    }

    /** [url] is the link the person gave, kept as the recipe's source. */
    fun fromVideo(video: Video, url: String, onProgress: (String) -> Unit): ImportedRecipe {
        onProgress(READING)
        val result = reader.readText(
            """
            |YouTube video: ${video.title}
            |Channel: ${video.channel}
            |
            |Description:
            |${video.description}
            |
            |Transcript:
            |${video.transcript.ifEmpty { "(not available)" }}
            """.trimMargin(),
        )
        // Many cooks only link to the written recipe below the video.
        val link = result.recipeLink?.takeIf { result.recipe == null && it in video.description && youTubeId(it) == null }
        val recipe = result.recipe
            ?: link?.let { fromPage(it, onProgress).recipe }
            ?: throw ImportException(result.problem.ifEmpty { "No recipe was found in this video." })
        val thumbnail = youTubeId(url)?.let { imageOrNull("https://i.ytimg.com/vi/$it/hqdefault.jpg") }
        return ImportedRecipe(recipe.copy(sourceUrl = url), thumbnail)
    }

    private fun ReadResult.recipeOrThrow() =
        recipe ?: throw ImportException(problem.ifEmpty { "No recipe was found there." })

    private fun get(url: String): String = try {
        http.newCall(request(url)).execute().use { response ->
            if (!response.isSuccessful) {
                throw ImportException(
                    "The site wouldn't open for the app (error ${response.code}). " +
                        "Try copying the recipe's text and pasting it here, or add a screenshot.",
                )
            }
            response.body!!.string()
        }
    } catch (e: IOException) {
        throw ImportException("Couldn't open that link. Check the address and your internet connection.", e)
    }

    /** The recipe is still worth having without its picture, so failures here are not fatal. */
    private fun imageOrNull(url: String): ByteArray? = try {
        http.newCall(request(url)).execute().use { if (it.isSuccessful) it.body!!.bytes() else null }
    } catch (_: IOException) {
        null
    } catch (_: IllegalArgumentException) {
        null // Not a usable web address.
    }

    private fun request(url: String) =
        Request.Builder().url(url).header("User-Agent", userAgent).header("Accept-Language", "en,*;q=0.5").build()

    private companion object {
        const val READING = "Claude is writing up the recipe…"
    }
}
