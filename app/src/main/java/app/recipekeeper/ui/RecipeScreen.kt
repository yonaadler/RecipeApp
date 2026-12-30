package app.recipekeeper.ui

import android.content.ActivityNotFoundException
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.recipekeeper.R
import app.recipekeeper.data.Recipe
import app.recipekeeper.data.isHeading
import app.recipekeeper.importer.youTubeId
import coil3.compose.AsyncImage
import java.io.File

@Composable
fun RecipeScreen(recipe: Recipe, imageFile: (String) -> File, onBack: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            BackBar("", onBack) {
                IconAction(R.drawable.ic_edit, "Edit", onEdit)
                IconAction(R.drawable.ic_delete, "Delete") { confirmDelete = true }
            }
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (recipe.photo != null) {
                AsyncImage(
                    imageFile(recipe.photo),
                    contentDescription = null,
                    modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().height(240.dp),
                    contentScale = ContentScale.Crop,
                )
            }
            SelectionContainer {
                Column(
                    Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        listOf(recipe.course.title, recipe.section).filter { it.isNotEmpty() }.joinToString(" · "),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Text(
                        recipe.title,
                        Modifier.semantics { heading() },
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (recipe.description.isNotEmpty()) Text(recipe.description, style = MaterialTheme.typography.bodyLarge)
                    Facts(recipe)
                    if (recipe.ingredients.isNotEmpty()) {
                        Heading("Ingredients")
                        recipe.ingredients.forEach { Entry(it, "•", 16) }
                    }
                    if (recipe.steps.isNotEmpty()) {
                        Heading("Method")
                        var number = 0
                        recipe.steps.forEach { Entry(it, if (isHeading(it)) "" else "${++number}.", 30) }
                    }
                    if (recipe.notes.isNotEmpty()) {
                        Heading("Notes")
                        Text(recipe.notes, style = MaterialTheme.typography.bodyLarge)
                    }
                    Source(recipe, imageFile)
                }
            }
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete this recipe?",
            text = "“${recipe.title}” will be removed from your menu. This can't be undone.",
            confirm = "Delete",
            dismiss = "Keep",
            onConfirm = onDelete,
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun Facts(recipe: Recipe) {
    val facts = listOf(
        "Serves" to recipe.servings,
        "Prep" to recipe.prepTime,
        "Cook" to recipe.cookTime,
        "Total" to recipe.totalTime,
    ).filter { it.second.isNotEmpty() }
    if (facts.isEmpty()) return
    val line = MaterialTheme.colorScheme.outlineVariant
    HorizontalDivider(color = line)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(28.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        facts.forEach { (label, value) ->
            Column {
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.titleLarge)
            }
        }
    }
    HorizontalDivider(color = line)
}

@Composable
private fun Heading(text: String) {
    Text(
        text,
        Modifier.padding(top = 14.dp).semantics { heading() },
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun Entry(text: String, marker: String, markerWidth: Int) {
    if (isHeading(text)) {
        Text(text.removeSuffix(":"), Modifier.padding(top = 6.dp), style = MaterialTheme.typography.titleLarge)
        return
    }
    Row {
        Text(
            marker,
            Modifier.width(markerWidth.dp),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.secondary,
        )
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun Source(recipe: Recipe, imageFile: (String) -> File) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    var enlarged by rememberSaveable { mutableStateOf<String?>(null) }

    if (recipe.sourceUrl != null) {
        OutlinedButton(
            onClick = {
                try {
                    uriHandler.openUri(recipe.sourceUrl)
                } catch (_: IllegalArgumentException) {
                    Toast.makeText(context, "No app could open this link.", Toast.LENGTH_SHORT).show()
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(context, "No app could open this link.", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier.padding(top = 14.dp),
        ) { Text(if (youTubeId(recipe.sourceUrl) != null) "Watch the video" else "Open the original page") }
    }
    if (recipe.sourcePhotos.isNotEmpty()) {
        Heading("The original")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            recipe.sourcePhotos.forEach { name ->
                AsyncImage(
                    imageFile(name),
                    contentDescription = "Original recipe photo. Tap to enlarge.",
                    modifier = Modifier.width(110.dp).height(146.dp).clickable { enlarged = name },
                    contentScale = ContentScale.Crop,
                )
            }
        }
    }
    enlarged?.let { PhotoViewer(imageFile(it)) { enlarged = null } }
}
