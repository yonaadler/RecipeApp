package app.recipekeeper.ui

import android.annotation.SuppressLint
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import app.recipekeeper.R
import app.recipekeeper.importer.Video
import app.recipekeeper.importer.VideoWatcher
import app.recipekeeper.importer.parseVideo
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** `app=desktop` asks YouTube not to switch to its mobile page. */
fun watchPage(videoId: String) = "https://www.youtube.com/watch?v=$videoId&hl=en&app=desktop"

/**
 * Opens a video's page the way a browser would, presses "Show transcript" and reads the text.
 * YouTube only gives transcripts to its own page, so fetching them directly returns nothing.
 *
 * The page stays visible because YouTube sometimes asks the person something first, such as a
 * cookie choice.
 */
@SuppressLint("SetJavaScriptEnabled") // YouTube needs it. The page gets no access to the app.
@Composable
fun VideoReader(url: String, onRead: (Video) -> Unit, onUnreachable: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val currentOnRead by rememberUpdatedState(onRead)
    val currentOnUnreachable by rememberUpdatedState(onUnreachable)
    val script = remember { context.resources.openRawResource(R.raw.read_video).bufferedReader().use { it.readText() } }
    var page by remember { mutableStateOf<WebView?>(null) }

    AndroidView(
        modifier = modifier,
        factory = {
            WebView(it).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                // The transcript button is on the desktop page, so ask for it like "Desktop site" in Chrome.
                settings.userAgentString = desktopUserAgent(WebSettings.getDefaultUserAgent(it))
                settings.useWideViewPort = true
                settings.loadWithOverviewMode = true
                webViewClient = object : WebViewClient() {
                    // Stay on the page instead of jumping to the YouTube app.
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) =
                        request.url.scheme !in setOf("https", "http")

                    override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                        if (request.isForMainFrame) currentOnUnreachable()
                    }
                }
                loadUrl(url)
                page = this
            }
        },
        onRelease = { it.destroy() },
    )

    LaunchedEffect(page) {
        val view = page ?: return@LaunchedEffect
        val watcher = VideoWatcher(System::currentTimeMillis)
        while (true) {
            delay(500)
            val video = parseVideo(view.run(script))
            if (watcher.isComplete(video)) {
                currentOnRead(video!!)
                break
            }
        }
    }
}

private fun desktopUserAgent(phone: String): String {
    val chrome = Regex("Chrome/\\S+").find(phone)?.value ?: "Chrome/143.0.0.0"
    return "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) $chrome Safari/537.36"
}

private suspend fun WebView.run(script: String): String = suspendCancellableCoroutine { continuation ->
    evaluateJavascript(script) { continuation.resume(it) }
}
