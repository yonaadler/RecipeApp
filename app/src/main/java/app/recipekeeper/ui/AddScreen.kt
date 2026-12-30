package app.recipekeeper.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.TakePicture
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import app.recipekeeper.ImportState
import app.recipekeeper.R
import app.recipekeeper.importer.Video
import coil3.compose.AsyncImage
import java.io.File

const val MAX_PHOTOS = 6

@Composable
fun AddScreen(
    text: String,
    photos: List<Uri>,
    state: ImportState,
    hasApiKey: Boolean,
    onTextChange: (String) -> Unit,
    onPhotosChange: (List<Uri>) -> Unit,
    onReadText: () -> Unit,
    onReadPhotos: () -> Unit,
    onVideoRead: (Video) -> Unit,
    onVideoUnreachable: () -> Unit,
    onCancel: () -> Unit,
    onWriteYourself: () -> Unit,
    onSettings: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(topBar = { BackBar("Add a recipe", onBack) }) { padding ->
        if (state is ImportState.Working) {
            BackHandler(onBack = onCancel)
            Working(state.status, onCancel, Modifier.padding(padding))
            return@Scaffold
        }
        if (state is ImportState.OpeningVideo) {
            BackHandler(onBack = onCancel)
            OpeningVideo(state.id, onVideoRead, onVideoUnreachable, onCancel, Modifier.padding(padding))
            return@Scaffold
        }
        Box(Modifier.fillMaxSize().padding(padding).imePadding(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 640.dp).verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (state is ImportState.Failed) {
                    Card(
                        Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(MaterialTheme.colorScheme.primaryContainer),
                    ) { Text(state.message, Modifier.padding(16.dp)) }
                }
                if (!hasApiKey) {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Claude reads photos and links for you. Add your Claude API key once to turn this on.")
                            TextButton(onSettings) { Text("Open Settings") }
                        }
                    }
                }

                SectionTitle("From a photo")
                Text("A cookbook page or a handwritten note. Add every page of the same recipe.")
                PhotoPicker(photos, onPhotosChange)
                if (photos.isNotEmpty()) {
                    Button(onReadPhotos, enabled = hasApiKey) {
                        Text(if (photos.size == 1) "Read this photo" else "Read these ${photos.size} photos")
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 6.dp))

                SectionTitle("From a link")
                Text("A recipe web page or a YouTube video. You can also paste the recipe's text.")
                OutlinedTextField(
                    text,
                    onTextChange,
                    Modifier.fillMaxWidth(),
                    label = { Text("Link or text") },
                    maxLines = 8,
                )
                Button(onReadText, enabled = hasApiKey && text.isNotBlank()) { Text("Read recipe") }
                HorizontalDivider(Modifier.padding(vertical = 6.dp))

                OutlinedButton(onWriteYourself) { Text("Write it myself") }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun PhotoPicker(photos: List<Uri>, onChange: (List<Uri>) -> Unit) {
    val context = LocalContext.current
    // Saved because Android may close this app while the camera is open.
    var pendingPhoto by rememberSaveable { mutableStateOf<Uri?>(null) }
    val camera = rememberLauncherForActivityResult(TakePicture()) { taken ->
        pendingPhoto?.let { if (taken) onChange((photos + it).take(MAX_PHOTOS)) }
        pendingPhoto = null
    }
    val gallery = rememberLauncherForActivityResult(PickMultipleVisualMedia(MAX_PHOTOS)) { picked ->
        onChange((photos + picked).distinct().take(MAX_PHOTOS))
    }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
            onClick = {
                val dir = File(context.cacheDir, "camera").apply { mkdirs() }
                val file = File.createTempFile("photo", ".jpg", dir)
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
                pendingPhoto = uri
                camera.launch(uri)
            },
            enabled = photos.size < MAX_PHOTOS,
        ) { Text("Take a photo") }
        OutlinedButton(
            onClick = { gallery.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
            enabled = photos.size < MAX_PHOTOS,
        ) { Text("Choose photos") }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        photos.forEachIndexed { index, uri ->
            Box {
                AsyncImage(
                    uri,
                    contentDescription = "Page ${index + 1}",
                    modifier = Modifier.width(96.dp).height(128.dp),
                    contentScale = ContentScale.Crop,
                )
                FilledTonalIconButton({ onChange(photos - uri) }, Modifier.align(Alignment.TopEnd)) {
                    Icon(painterResource(R.drawable.ic_close), "Remove page ${index + 1}")
                }
            }
        }
    }
}

@Composable
private fun OpeningVideo(
    id: String,
    onRead: (Video) -> Unit,
    onUnreachable: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier.fillMaxSize().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Reading the video's transcript…", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        LinearProgressIndicator(Modifier.fillMaxWidth())
        Text("If YouTube asks you something, answer it below and the app will carry on.", textAlign = TextAlign.Center)
        VideoReader(watchPage(id), onRead, onUnreachable, Modifier.fillMaxWidth().weight(1f))
        TextButton(onCancel) { Text("Cancel") }
    }
}

@Composable
private fun Working(status: String, onCancel: () -> Unit, modifier: Modifier) {
    Column(
        modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
    ) {
        CircularProgressIndicator()
        Text(status, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text("This can take up to a minute. You'll check the recipe before it's saved.", textAlign = TextAlign.Center)
        TextButton(onCancel) { Text("Cancel") }
    }
}
