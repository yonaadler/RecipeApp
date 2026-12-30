package app.recipekeeper

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.recipekeeper.data.ApiKeyStore
import app.recipekeeper.importer.ClaudeRecipeReader
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun recipeCanBeWrittenOpenedAndDeleted() {
        compose.onNodeWithContentDescription("Add recipe").performClick()
        compose.onNodeWithText("Write it myself").performScrollTo().performClick()
        compose.onNodeWithText("Title").performTextInput("Onion Soup")
        compose.onNodeWithText("Total time").performScrollTo().performTextInput("50 min")
        compose.onNodeWithText("Ingredients").performScrollTo().performTextInput("For the soup:\n4 onions")
        compose.onNodeWithText("Save").performClick()

        waitFor("4 onions")
        compose.onNodeWithText("For the soup").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").performClick()

        // On the menu, under its course, with the time in place of a price.
        waitFor("Onion Soup")
        compose.onNodeWithText("50 min").assertIsDisplayed()
        compose.onNodeWithText("Onion Soup").performClick()
        waitFor("4 onions")
        compose.onNodeWithContentDescription("Delete").performClick()
        compose.onNodeWithText("Delete").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Onion Soup").fetchSemanticsNodes().isEmpty() }
    }

    @Test
    fun apiKeySurvivesEncryption() {
        val store = ApiKeyStore(context)
        store.set("test-key")
        assertEquals("test-key", ApiKeyStore(context).get())
        store.clear()
        assertNull(store.get())
    }

    /** The Anthropic SDK is a Java library, so check that it really runs on Android. */
    @Test
    fun claudeSdkWorksOnAndroid() {
        MockWebServer().use { server ->
            server.enqueue(FakeClaude.reply(FakeClaude.SOUP))
            server.start()
            val reader = ClaudeRecipeReader("test-key", server.url("/").toString().removeSuffix("/"))
            assertEquals("Onion Soup", reader.readPhotos(listOf(byteArrayOf(1))).recipe?.title)
        }
    }

    private fun waitFor(text: String) =
        compose.waitUntil(5_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
}
