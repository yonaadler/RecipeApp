package app.recipekeeper.importer

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.jsoup.Jsoup
import org.jsoup.nodes.Document

/** The parts of a web page that matter for a recipe. */
data class WebPage(val title: String, val text: String, val imageUrl: String?)

private const val MAX_TEXT = 100_000

/** Parts of a recipe site that are never the recipe, and the largest share of its text. */
private const val CLUTTER =
    "script, style, noscript, svg, iframe, nav, header, footer, aside, form, #comments, .comments, .comment-list"

fun parseWebPage(html: String, url: String): WebPage {
    val doc = Jsoup.parse(html, url)
    val recipe = findStructuredRecipe(doc)
    val image = doc.selectFirst("meta[property=og:image], meta[name=og:image]")
        ?.absUrl("content")?.takeIf { it.startsWith("http") }
    val title = doc.title()
    if (recipe != null) return WebPage(title, recipe.toString(), image)

    doc.select(CLUTTER).remove()
    // Very long pages are cut here. The person checks every recipe before it is saved.
    return WebPage(title, doc.body().wholeText().replace(Regex("\\s*\\n\\s*"), "\n").trim().take(MAX_TEXT), image)
}

/**
 * Most recipe sites describe the recipe in a schema.org block for search engines. It is exact and
 * far shorter than the page, so it is preferred when it has both ingredients and instructions.
 */
private fun findStructuredRecipe(doc: Document): JsonObject? =
    doc.select("script[type=application/ld+json]").firstNotNullOfOrNull { script ->
        try {
            findRecipe(Json.parseToJsonElement(script.data()))
        } catch (_: SerializationException) {
            null // Broken blocks are common; the page text still works.
        }
    }

private fun findRecipe(element: JsonElement): JsonObject? = when (element) {
    is JsonArray -> element.firstNotNullOfOrNull(::findRecipe)
    is JsonObject ->
        if (element.isRecipe() && element.has("recipeIngredient") && element.has("recipeInstructions")) {
            JsonObject(element.filterKeys { it in RECIPE_KEYS })
        } else {
            element.values.firstNotNullOfOrNull(::findRecipe)
        }
    is JsonPrimitive -> null
}

private fun JsonObject.isRecipe(): Boolean = when (val type = this["@type"]) {
    is JsonPrimitive -> type.content == "Recipe"
    is JsonArray -> type.any { it is JsonPrimitive && it.content == "Recipe" }
    else -> false
}

private fun JsonObject.has(key: String): Boolean = when (val value = this[key]) {
    null -> false
    is JsonPrimitive -> value.content.isNotBlank() && value.content != "null"
    is JsonArray -> value.isNotEmpty()
    is JsonObject -> value.isNotEmpty()
}

private val RECIPE_KEYS = setOf(
    "name", "description", "recipeYield", "prepTime", "cookTime", "totalTime",
    "recipeCategory", "recipeCuisine", "recipeIngredient", "recipeInstructions",
)
