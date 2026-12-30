package app.recipekeeper

import app.recipekeeper.data.Course
import app.recipekeeper.importer.ClaudeRecipeReader
import app.recipekeeper.importer.ImportException
import app.recipekeeper.importer.RecipeImporter
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Runs the real Anthropic SDK and page fetching against a local stand-in for the servers. */
class ImportTest {
    private val server = MockWebServer()
    private lateinit var reader: ClaudeRecipeReader
    private lateinit var importer: RecipeImporter

    @Before
    fun start() {
        server.start()
        val base = server.url("/").toString().removeSuffix("/")
        reader = ClaudeRecipeReader("test-key", base)
        importer = RecipeImporter(reader, "test-agent", base)
    }

    @After
    fun stop() = server.shutdown()

    @Test
    fun readsPhotos() {
        server.enqueue(FakeClaude.reply(FakeClaude.SOUP))
        val recipe = reader.readPhotos(listOf(byteArrayOf(1, 2), byteArrayOf(3))).recipe!!

        assertEquals("Onion Soup", recipe.title)
        assertEquals(Course.STARTERS, recipe.course)
        assertEquals(listOf("For the soup:", "4 onions"), recipe.ingredients)

        val request = server.takeRequest()
        assertEquals("Bearer test-key", request.getHeader("Authorization"))
        val body = Json.parseToJsonElement(request.body.readUtf8()).jsonObject
        val content = body["messages"]!!.jsonArray[0].jsonObject["content"]!!.jsonArray
        assertEquals(listOf("image", "image", "text"), content.map { it.jsonObject["type"]!!.jsonPrimitive.content })
        val schema = body["output_config"]!!.jsonObject["format"]!!.jsonObject["schema"]!!.jsonObject
        assertEquals("object", schema["type"]!!.jsonPrimitive.content)
        assertEquals(schema["properties"]!!.jsonObject.keys, schema["required"]!!.jsonArray.map { it.jsonPrimitive.content }.toSet())
    }

    @Test
    fun readsWebPage() {
        server.enqueue(MockResponse().setBody("<title>Soup</title><p>4 onions</p>"))
        server.enqueue(FakeClaude.reply(FakeClaude.SOUP))
        val url = server.url("/soup").toString()
        val statuses = mutableListOf<String>()
        val imported = importer.fromLink(url) { statuses += it }

        assertEquals(url, imported.recipe.sourceUrl)
        assertEquals(2, statuses.size)
        assertEquals("test-agent", server.takeRequest().getHeader("User-Agent"))
        assertTrue("4 onions" in server.takeRequest().body.readUtf8())
    }

    @Test
    fun followsTheRecipeLinkBelowAVideo() {
        val link = server.url("/written").toString()
        val captions = server.url("/captions?lang=en").toString()
        server.enqueue(
            MockResponse().setBody(
                """ytInitialPlayerResponse = {"videoDetails":{"title":"Soup","shortDescription":"Recipe: $link"},
                "captions":{"playerCaptionsTracklistRenderer":{"captionTracks":[{"baseUrl":"$captions"}]}}};""",
            ),
        )
        server.enqueue(MockResponse().setBody("""{"events":[{"segs":[{"utf8":"hello cooks"}]}]}"""))
        server.enqueue(FakeClaude.reply(FakeClaude.notFound(link)))
        server.enqueue(MockResponse().setBody("<p>4 onions</p>"))
        server.enqueue(FakeClaude.reply(FakeClaude.SOUP))

        val imported = importer.fromLink("https://youtu.be/abcDEF_12-3") {}

        assertEquals("Onion Soup", imported.recipe.title)
        assertEquals("https://youtu.be/abcDEF_12-3", imported.recipe.sourceUrl)
        assertEquals("/watch?v=abcDEF_12-3&hl=en", server.takeRequest().path)
        assertEquals("/captions?lang=en&fmt=json3", server.takeRequest().path)
        assertTrue("hello cooks" in server.takeRequest().body.readUtf8())
        assertEquals("/written", server.takeRequest().path)
    }

    @Test
    fun explainsFailures() {
        server.enqueue(FakeClaude.error(401, "authentication_error", "invalid x-api-key"))
        assertMessage("API key") { reader.readText("soup") }
        server.enqueue(FakeClaude.error(400, "invalid_request_error", "Your credit balance is too low"))
        assertMessage("out of credit") { reader.readText("soup") }
        server.enqueue(FakeClaude.reply("{\"found\":tr", "max_tokens"))
        assertMessage("too long") { reader.readText("soup") }
        server.enqueue(FakeClaude.reply("not json"))
        assertMessage("couldn't be read") { reader.readText("soup") }
        server.enqueue(FakeClaude.reply(FakeClaude.notFound()))
        assertMessage("only links") { importer.fromText("hello") {} }
        server.enqueue(MockResponse().setResponseCode(403))
        assertMessage("error 403") { importer.fromLink(server.url("/blocked").toString()) {} }
    }

    private fun assertMessage(part: String, action: () -> Unit) {
        val message = assertThrows(ImportException::class.java) { action() }.message!!
        assertTrue(message, part in message)
    }
}
