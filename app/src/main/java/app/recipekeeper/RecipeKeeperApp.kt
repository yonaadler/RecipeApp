package app.recipekeeper

import android.app.Application
import androidx.room.Room
import app.recipekeeper.data.ApiKeyStore
import app.recipekeeper.data.ImageStore
import app.recipekeeper.data.RecipeDatabase

class RecipeKeeperApp : Application() {
    val database by lazy { Room.databaseBuilder(this, RecipeDatabase::class.java, "recipes.db").build() }
    val images by lazy { ImageStore(this) }
    val apiKey by lazy { ApiKeyStore(this) }
}
