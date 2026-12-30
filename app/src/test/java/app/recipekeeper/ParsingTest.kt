package app.recipekeeper

import app.recipekeeper.importer.firstUrl
import app.recipekeeper.importer.isLink
import app.recipekeeper.importer.parseCaptions
import app.recipekeeper.importer.parseVideoPage
import app.recipekeeper.importer.parseWebPage
import app.recipekeeper.importer.youTubeId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ParsingTest {
    @Test
    fun findsYouTubeIds() {
        listOf(
            "https://www.youtube.com/watch?v=abcDEF_12-3&t=40s",
            "https://m.youtube.com/watch?app=desktop&v=abcDEF_12-3",
            "https://youtu.be/abcDEF_12-3?si=xyz",
            "https://youtube.com/shorts/abcDEF_12-3?feature=share",
        ).forEach { assertEquals(it, "abcDEF_12-3", youTubeId(it)) }
        listOf("https://www.youtube.com/@somecook", "https://example.com/watch?v=abcDEF_12-3", "soup")
            .forEach { assertNull(it, youTubeId(it)) }
    }

    @Test
    fun tellsLinksFromPastedRecipes() {
        assertEquals("https://example.com/a?b=1", firstUrl("Look at this: http://example.com/a?b=1."))
        assertTrue(isLink("Best Soup Ever\nhttps://example.com/soup"))
        assertFalse(isLink("Soup\n1 onion\n2 carrots\nBoil.\nFrom https://example.com/soup"))
        assertFalse(isLink("1 onion, chopped"))
    }

    @Test
    fun prefersStructuredRecipeData() {
        val page = parseWebPage(
            """
            <html><head><title>Soup</title><meta property="og:image" content="/soup.jpg">
            <script type="application/ld+json">{broken</script>
            <script type="application/ld+json">{"@graph":[{"@type":"WebSite","name":"Site"},
              {"@type":["Recipe"],"name":"Soup","recipeIngredient":["1 onion"],
               "recipeInstructions":[{"@type":"HowToStep","text":"Boil."}],"review":[{"text":"Yum"}]}]}</script>
            </head><body><p>My long story</p></body></html>
            """,
            "https://example.com/soup",
        )
        assertEquals("https://example.com/soup.jpg", page.imageUrl)
        assertTrue("1 onion" in page.text && "Boil." in page.text)
        assertFalse("Yum" in page.text || "story" in page.text)
    }

    @Test
    fun fallsBackToPageTextWithoutClutter() {
        val page = parseWebPage(
            "<title>Soup</title><nav>Home</nav><h1>Soup</h1>\n<ul><li>1 onion</li>\n<li>2 carrots</li></ul><div id=comments>Yum</div>",
            "https://example.com",
        )
        assertEquals("Soup\n1 onion\n2 carrots", page.text)
        assertNull(page.imageUrl)
    }

    @Test
    fun readsVideoDetailsAndPrefersHumanCaptions() {
        val video = parseVideoPage(
            """<script>var ytInitialPlayerResponse = {"videoDetails":{"title":"Soup {easy}","author":"Cook","lengthSeconds":"9",
            "shortDescription":"1 onion \"big\" }\n2 carrots"},"captions":{"playerCaptionsTracklistRenderer":{"captionTracks":[
            {"baseUrl":"https://y/auto","kind":"asr"},{"baseUrl":"https://y/human?a=1\u0026b=2"}]}}};var x = {};</script>""",
        )!!
        assertEquals("Soup {easy}", video.title)
        assertEquals("1 onion \"big\" }\n2 carrots", video.description)
        assertEquals("https://y/human?a=1&b=2", video.captionsUrl)
        assertNull(parseVideoPage("<html>Before you continue to YouTube</html>"))
    }

    @Test
    fun joinsCaptions() {
        val body = """{"events":[{"tStartMs":0},{"segs":[{"utf8":"chop "},{"utf8":"the"}]},{"segs":[{"utf8":"\n"}]},{"segs":[{"utf8":"onion"}]}]}"""
        assertEquals("chop the onion", parseCaptions(body))
        assertEquals("", parseCaptions(""))
        assertEquals("", parseCaptions("<html>"))
    }
}
