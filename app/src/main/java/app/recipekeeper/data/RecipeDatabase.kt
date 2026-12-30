package app.recipekeeper.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.Json

@Dao
interface RecipeDao {
    @Query("SELECT * FROM recipes")
    fun observeAll(): Flow<List<Recipe>>

    @Query("SELECT * FROM recipes")
    suspend fun getAll(): List<Recipe>

    /** Returns the new row's id, or -1 when an existing recipe was updated. */
    @Upsert
    suspend fun upsert(recipe: Recipe): Long

    @Delete
    suspend fun delete(recipe: Recipe)
}

class Converters {
    @TypeConverter
    fun toJson(lines: List<String>): String = Json.encodeToString(lines)

    @TypeConverter
    fun fromJson(json: String): List<String> = Json.decodeFromString(json)
}

@Database(entities = [Recipe::class], version = 1, exportSchema = false)
@TypeConverters(Converters::class)
abstract class RecipeDatabase : RoomDatabase() {
    abstract fun recipes(): RecipeDao
}
