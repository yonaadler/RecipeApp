package app.recipekeeper

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.recipekeeper.importer.Video
import app.recipekeeper.ui.VideoReader
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VideoReaderTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** A small copy of how YouTube's watch page behaves: open the description, then the transcript, which loads late. */
    private val page = """
        <html><body><video></video>
        <ytd-text-inline-expander><button id="expand" onclick="
          document.getElementById('more').innerHTML =
            '<ytd-video-description-transcript-section-renderer><button>Show transcript</button></ytd-video-description-transcript-section-renderer>';
          document.querySelector('ytd-video-description-transcript-section-renderer button').onclick = () => setTimeout(() => {
            document.getElementById('panel').innerHTML = ['chop the', 'onion'].map(t =>
              '<transcript-segment-view-model><div>0:01</div><div>1 second</div><span role=&quot;text&quot;>' + t + '</span></transcript-segment-view-model>').join('');
          }, 700);">more</button></ytd-text-inline-expander>
        <div id="more"></div><div id="panel"></div>
        <script>var ytInitialPlayerResponse = {videoDetails: {title: 'Soup', author: 'Cook', shortDescription: 'Easy "soup"'},
          captions: {playerCaptionsTracklistRenderer: {captionTracks: [{}]}}};</script></body></html>
    """

    @Test
    fun opensAndReadsTheTranscript() {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setHeader("Content-Type", "text/html").setBody(page))
            server.start()
            val url = server.url("/watch").toString()
            var video: Video? = null
            compose.setContent { VideoReader(url, { video = it }, { throw AssertionError("unreachable") }, Modifier.fillMaxSize()) }
            compose.waitUntil(30_000) { video != null }
            assertEquals(Video("Soup", "Cook", "Easy \"soup\"", true, "chop the onion"), video)
            assertFalse("Android" in server.takeRequest().getHeader("User-Agent")!!)
        }
    }
}
