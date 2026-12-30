package app.recipekeeper

import kotlinx.serialization.json.JsonPrimitive
import okhttp3.mockwebserver.MockResponse

/** Builds replies in the format of the Claude Messages API. */
object FakeClaude {
    const val SOUP = """{"found":true,"problem":"","recipeLink":"","title":"Onion Soup","description":"Slow-cooked onions.",
        "course":"STARTERS","section":"Soups","servings":"4","prepTime":"10 min","cookTime":"40 min","totalTime":"50 min",
        "ingredients":["For the soup:","4 onions"," "],"steps":["Fry.","Simmer."],"notes":""}"""

    fun notFound(link: String = "") = """{"found":false,"problem":"The video only links to the recipe.","recipeLink":"$link",
        "title":"","description":"","course":"MAINS","section":"","servings":"","prepTime":"","cookTime":"","totalTime":"",
        "ingredients":[],"steps":[],"notes":""}"""

    fun reply(text: String, stopReason: String = "end_turn"): MockResponse = json(
        """{"id":"msg_1","type":"message","role":"assistant","model":"claude-opus-5-6","stop_sequence":null,
        "stop_reason":"$stopReason","content":[{"type":"text","text":${JsonPrimitive(text)}}],
        "usage":{"input_tokens":1,"output_tokens":1}}""",
    )

    fun error(status: Int, type: String, message: String): MockResponse =
        json("""{"type":"error","error":{"type":"$type","message":"$message"}}""").setResponseCode(status)

    private fun json(body: String) = MockResponse().setHeader("Content-Type", "application/json").setBody(body)
}
