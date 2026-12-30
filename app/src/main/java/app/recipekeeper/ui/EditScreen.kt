package app.recipekeeper.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import app.recipekeeper.RecipeForm
import app.recipekeeper.data.Course
import coil3.compose.AsyncImage
import java.io.File

/** Used both to check a recipe that was just read and to change a saved one. */
@Composable
fun EditScreen(
    form: RecipeForm,
    imageFile: (String) -> File,
    onChange: (RecipeForm.() -> RecipeForm) -> Unit,
    onPickPhoto: (Uri) -> Unit,
    onSave: () -> Unit,
    onLeave: () -> Unit,
) {
    var confirmLeave by rememberSaveable { mutableStateOf(false) }
    val leave = { if (form.hasUnsavedWork) confirmLeave = true else onLeave() }
    BackHandler(onBack = leave)

    val title = when {
        !form.isNew -> "Edit recipe"
        form.original.title.isNotEmpty() -> "Check the recipe"
        else -> "New recipe"
    }
    Scaffold(
        topBar = { BackBar(title, leave) { TextButton(onSave, enabled = form.title.isNotBlank()) { Text("Save") } } },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).imePadding(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 640.dp).verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Field("Title", form.title) { onChange { copy(title = it) } }
                Field("Short description", form.description) { onChange { copy(description = it) } }
                CoursePicker(form.course) { onChange { copy(course = it) } }
                Field("Section on the menu", form.section, singleLine = true) { onChange { copy(section = it) } }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    form.course.sections.filter { it != form.section }.forEach { section ->
                        SuggestionChip({ onChange { copy(section = section) } }, { Text(section) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Field("Servings", form.servings, Modifier.weight(1f), true) { onChange { copy(servings = it) } }
                    Field("Total time", form.totalTime, Modifier.weight(1f), true) { onChange { copy(totalTime = it) } }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Field("Prep time", form.prepTime, Modifier.weight(1f), true) { onChange { copy(prepTime = it) } }
                    Field("Cook time", form.cookTime, Modifier.weight(1f), true) { onChange { copy(cookTime = it) } }
                }
                Field("Ingredients", form.ingredients, hint = "One per line. End a line with : to make it a heading.") {
                    onChange { copy(ingredients = it) }
                }
                Field("Steps", form.steps, hint = "One per line. Numbers are added for you.") { onChange { copy(steps = it) } }
                Field("Notes", form.notes) { onChange { copy(notes = it) } }
                DishPhoto(form.photo, imageFile, onPickPhoto) { onChange { copy(photo = null) } }
            }
        }
    }

    if (confirmLeave) {
        ConfirmDialog(
            title = "Leave without saving?",
            text = if (form.isNew) "This recipe hasn't been added to your menu yet." else "Your changes will be lost.",
            confirm = "Leave",
            dismiss = "Stay",
            onConfirm = onLeave,
            onDismiss = { confirmLeave = false },
        )
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = false,
    hint: String? = null,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value,
        onChange,
        modifier.fillMaxWidth(),
        label = { Text(label) },
        supportingText = hint?.let { { Text(it) } },
        singleLine = singleLine,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CoursePicker(course: Course, onPick: (Course) -> Unit) {
    var open by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(open, { open = it }) {
        OutlinedTextField(
            course.title,
            {},
            Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
            readOnly = true,
            label = { Text("Course") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(open) },
        )
        DropdownMenu(open, { open = false }, Modifier.exposedDropdownSize()) {
            Course.entries.forEach {
                DropdownMenuItem({ Text(it.title) }, { onPick(it); open = false })
            }
        }
    }
}

@Composable
private fun DishPhoto(photo: String?, imageFile: (String) -> File, onPick: (Uri) -> Unit, onRemove: () -> Unit) {
    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri -> uri?.let(onPick) }
    if (photo != null) {
        AsyncImage(
            imageFile(photo),
            contentDescription = "Photo of the dish",
            modifier = Modifier.fillMaxWidth().height(180.dp),
            contentScale = ContentScale.Crop,
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton({ picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) }) {
            Text(if (photo == null) "Add a photo of the dish" else "Change photo")
        }
        if (photo != null) TextButton(onRemove) { Text("Remove photo") }
    }
}
