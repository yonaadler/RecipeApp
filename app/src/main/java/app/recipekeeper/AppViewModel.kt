package app.recipekeeper

import android.app.Application
import android.net.Uri
import android.webkit.WebSettings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.recipekeeper.data.Course
import app.recipekeeper.data.Recipe
import app.recipekeeper.importer.ClaudeRecipeReader
import app.recipekeeper.importer.ImportException
import app.recipekeeper.importer.ImportedRecipe
import app.recipekeeper.importer.RecipeImporter
import app.recipekeeper.importer.Video
import app.recipekeeper.importer.firstUrl
import app.recipekeeper.importer.isLink
import app.recipekeeper.importer.youTubeId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import java.io.IOException

sealed interface ImportState {
    data object Idle : ImportState
    data class Working(val status: String) : ImportState
    /** The Add screen is showing the video's page to read its transcript. */
    data class OpeningVideo(val id: String) : ImportState
    data class Failed(val message: String) : ImportState

    /** The recipe is in the form, ready to be checked. */
    data object Done : ImportState
}

/** The editor's text fields. Ingredients and steps are edited as plain text, one per line. */
data class RecipeForm(
    val original: Recipe,
    val title: String = original.title,
    val description: String = original.description,
    val course: Course = original.course,
    val section: String = original.section,
    val servings: String = original.servings,
    val prepTime: String = original.prepTime,
    val cookTime: String = original.cookTime,
    val totalTime: String = original.totalTime,
    val ingredients: String = original.ingredients.joinToString("\n"),
    val steps: String = original.steps.joinToString("\n\n"),
    val notes: String = original.notes,
    val photo: String? = original.photo,
) {
    val isNew get() = original.id == 0L

    /** True when leaving the editor would lose something, including a fresh import. */
    val hasUnsavedWork get() = toRecipe() != original || (isNew && original.title.isNotEmpty())

    fun toRecipe() = original.copy(
        title = title.trim(),
        description = description.trim(),
        course = course,
        section = section.trim(),
        servings = servings.trim(),
        prepTime = prepTime.trim(),
        cookTime = cookTime.trim(),
        totalTime = totalTime.trim(),
        ingredients = ingredients.toEntries(),
        steps = steps.toEntries(),
        notes = notes.trim(),
        photo = photo,
    )

    private fun String.toEntries() = lines().map { it.trim() }.filter { it.isNotEmpty() }
}

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as RecipeKeeperApp
    private val dao = app.database.recipes()
    val images = app.images

    /** Null until the first read from storage finishes. */
    val recipes = dao.observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    var hasApiKey by mutableStateOf(false)
        private set
    var importState by mutableStateOf<ImportState>(ImportState.Idle)
        private set
    var form by mutableStateOf<RecipeForm?>(null)
        private set

    // What the Add screen is holding, kept here so that rotation and sharing both work.
    var addText by mutableStateOf("")
    var addPhotos by mutableStateOf(emptyList<Uri>())

    private var importJob: Job? = null

    init {
        viewModelScope.launch(Dispatchers.IO) {
            hasApiKey = app.apiKey.get() != null
            // Safe only here, before an import or the editor can hold pictures not yet saved.
            val inUse = dao.getAll().flatMap { it.sourcePhotos + listOfNotNull(it.photo) }.toSet()
            images.deleteAllExcept(inUse)
        }
    }

    fun saveApiKey(key: String) {
        app.apiKey.set(key.trim())
        hasApiKey = true
    }

    fun removeApiKey() {
        app.apiKey.clear()
        hasApiKey = false
    }

    fun importText() {
        val input = addText.trim()
        val link = if (isLink(input)) firstUrl(input) else null
        val videoId = link?.let(::youTubeId)
        when {
            videoId != null -> importState = ImportState.OpeningVideo(videoId)
            link != null -> importWith { fromPage(link, it) }
            else -> importWith { fromText(input, it) }
        }
    }

    /** Continues [importText] once the video's page has been read. */
    fun importVideo(video: Video) {
        if (importState !is ImportState.OpeningVideo) return
        val link = firstUrl(addText) ?: return
        importWith { fromVideo(video, link, it) }
    }

    fun videoUnreachable() {
        importState = ImportState.Failed("Couldn't open YouTube. Check your internet connection.")
    }

    private fun importWith(read: RecipeImporter.(progress: (String) -> Unit) -> ImportedRecipe) = import { reader, progress ->
        val result = RecipeImporter(reader, WebSettings.getDefaultUserAgent(app)).read(progress)
        // A page's picture is a bonus, so one that can't be decoded is skipped.
        val photo = result.image?.let { try { images.save(it) } catch (_: IOException) { null } }
        result.recipe.copy(photo = photo)
    }

    fun importPhotos() {
        val uris = addPhotos
        import { reader, progress ->
            progress("Preparing the photos…")
            val names = try {
                uris.map(images::save)
            } catch (e: IOException) {
                throw ImportException("One of the photos couldn't be opened. Remove it and try again.", e)
            }
            progress("Claude is reading the recipe…")
            val result = reader.readPhotos(names.map { images.file(it).readBytes() })
            val recipe = result.recipe
                ?: throw ImportException(result.problem.ifEmpty { "No recipe could be read in the photos." })
            recipe.copy(sourcePhotos = names)
        }
    }

    private fun import(read: (ClaudeRecipeReader, (String) -> Unit) -> Recipe) {
        importState = ImportState.Working("Starting…")
        importJob = viewModelScope.launch {
            try {
                val job = coroutineContext.job
                val recipe = runInterruptible(Dispatchers.IO) {
                    val key = app.apiKey.get() ?: throw ImportException("Add your Claude API key in Settings first.")
                    read(ClaudeRecipeReader(key)) { if (job.isActive) importState = ImportState.Working(it) }
                }
                form = RecipeForm(recipe)
                addText = ""
                addPhotos = emptyList()
                importState = ImportState.Done
            } catch (e: ImportException) {
                importState = ImportState.Failed(e.message!!)
            }
        }
    }

    /** Stops a running import, or clears the result of a finished one. */
    fun resetImport() {
        importJob?.cancel()
        importState = ImportState.Idle
    }

    fun startEditing(recipe: Recipe = Recipe()) {
        form = RecipeForm(recipe)
    }

    fun updateForm(change: RecipeForm.() -> RecipeForm) {
        form = form?.change()
    }

    fun setFormPhoto(uri: Uri, onError: () -> Unit) {
        viewModelScope.launch {
            try {
                val name = withContext(Dispatchers.IO) { images.save(uri) }
                updateForm { copy(photo = name) }
            } catch (_: IOException) {
                onError()
            }
        }
    }

    /** Saves the open form and passes on the recipe's id. */
    fun saveForm(onSaved: (Long) -> Unit) {
        val recipe = form?.toRecipe() ?: return
        viewModelScope.launch {
            val newId = dao.upsert(recipe)
            onSaved(if (recipe.id == 0L) newId else recipe.id)
        }
    }

    fun delete(recipe: Recipe) {
        // Its pictures are removed the next time the app starts.
        viewModelScope.launch { dao.delete(recipe) }
    }
}
