package app.recipekeeper

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.recipekeeper.ui.AddScreen
import app.recipekeeper.ui.EditScreen
import app.recipekeeper.ui.MAX_PHOTOS
import app.recipekeeper.ui.MenuScreen
import app.recipekeeper.ui.RecipeKeeperTheme
import app.recipekeeper.ui.RecipeScreen
import app.recipekeeper.ui.SettingsScreen

class MainActivity : ComponentActivity() {
    private val viewModel: AppViewModel by viewModels()

    /** Set when something was shared to the app and the Add screen should open. */
    private var openAdd by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // After a rotation the same intent is delivered again and must not be handled twice.
        if (savedInstanceState == null) receiveShare(intent)
        setContent {
            RecipeKeeperTheme { RecipeKeeperNavigation(viewModel, openAdd) { openAdd = false } }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        receiveShare(intent)
    }

    private fun receiveShare(intent: Intent) {
        val images = when (intent.action) {
            Intent.ACTION_SEND -> listOfNotNull(IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
            Intent.ACTION_SEND_MULTIPLE ->
                IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
            else -> return
        }
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)
        when {
            images.isNotEmpty() -> viewModel.addPhotos = images.take(MAX_PHOTOS)
            text != null -> viewModel.addText = text
            else -> return
        }
        openAdd = true
    }
}

@Composable
fun RecipeKeeperNavigation(viewModel: AppViewModel, openAdd: Boolean, onAddOpened: () -> Unit) {
    val nav = rememberNavController()
    val context = LocalContext.current
    val recipes by viewModel.recipes.collectAsStateWithLifecycle()

    NavHost(nav, startDestination = "menu") {
        composable("menu") {
            MenuScreen(
                recipes,
                onOpen = { nav.navigate("recipe/$it") },
                onAdd = { nav.navigate("add") },
                onSettings = { nav.navigate("settings") },
            )
        }
        composable("recipe/{id}", listOf(navArgument("id") { type = NavType.LongType })) { entry ->
            val id = entry.arguments!!.getLong("id")
            // Briefly missing while storage loads, and while this screen closes after a delete.
            val recipe = recipes?.find { it.id == id } ?: return@composable
            RecipeScreen(
                recipe,
                imageFile = viewModel.images::file,
                onBack = { nav.popBackStack() },
                onEdit = {
                    viewModel.startEditing(recipe)
                    nav.navigate("edit")
                },
                onDelete = {
                    nav.popBackStack()
                    viewModel.delete(recipe)
                },
            )
        }
        composable("add") {
            val openEditor = { nav.navigate("edit") { popUpTo("menu") } }
            // Watched here, not passed to the import, so that it still works after a rotation.
            LaunchedEffect(viewModel.importState) {
                if (viewModel.importState == ImportState.Done) {
                    viewModel.resetImport()
                    openEditor()
                }
            }
            AddScreen(
                text = viewModel.addText,
                photos = viewModel.addPhotos,
                state = viewModel.importState,
                hasApiKey = viewModel.hasApiKey,
                onTextChange = { viewModel.addText = it },
                onPhotosChange = { viewModel.addPhotos = it },
                onReadText = viewModel::importText,
                onReadPhotos = viewModel::importPhotos,
                onVideoRead = viewModel::importVideo,
                onVideoUnreachable = viewModel::videoUnreachable,
                onCancel = viewModel::resetImport,
                onWriteYourself = {
                    viewModel.startEditing()
                    openEditor()
                },
                onSettings = { nav.navigate("settings") },
                onBack = {
                    viewModel.resetImport()
                    nav.popBackStack()
                },
            )
        }
        composable("edit") {
            val form = viewModel.form
            if (form == null) {
                // Android closed the app in the background, and the unsaved form with it.
                LaunchedEffect(Unit) { nav.popBackStack() }
                return@composable
            }
            EditScreen(
                form,
                imageFile = viewModel.images::file,
                onChange = viewModel::updateForm,
                onPickPhoto = { uri ->
                    viewModel.setFormPhoto(uri) {
                        Toast.makeText(context, "That photo couldn't be opened.", Toast.LENGTH_SHORT).show()
                    }
                },
                onSave = {
                    viewModel.saveForm { id ->
                        nav.navigate("recipe/$id") { popUpTo("menu") }
                    }
                },
                onLeave = { nav.popBackStack() },
            )
        }
        composable("settings") {
            SettingsScreen(viewModel.hasApiKey, viewModel::saveApiKey, viewModel::removeApiKey) { nav.popBackStack() }
        }
    }

    LaunchedEffect(openAdd) {
        if (openAdd) {
            nav.navigate("add") { launchSingleTop = true }
            onAddOpened()
        }
    }
}
