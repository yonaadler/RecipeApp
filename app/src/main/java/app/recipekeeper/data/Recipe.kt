package app.recipekeeper.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * The menu's courses, in the order they are printed. [sections] are the suggested sub-categories;
 * a recipe may use any other name, so a new section needs no code change.
 */
enum class Course(val title: String, val sections: List<String>) {
    BREAKFAST("Breakfast", listOf("Eggs", "Pancakes & Waffles", "Porridge & Granola", "Pastries")),
    STARTERS("Starters", listOf("Soups", "Salads", "Dips & Spreads", "Small Plates")),
    MAINS("Mains", listOf("Meat", "Poultry", "Fish & Seafood", "Vegetarian", "Pasta & Noodles", "Rice & Grains")),
    SIDES("Sides", listOf("Vegetables", "Potatoes", "Grains & Beans", "Breads")),
    DESSERTS("Desserts", listOf("Cakes", "Cookies & Bars", "Pies & Tarts", "Puddings & Creams", "Frozen")),
    DRINKS("Drinks", listOf("Hot Drinks", "Cold Drinks", "Cocktails")),
    BASICS("Sauces & Basics", listOf("Sauces", "Dressings", "Spice Mixes", "Preserves", "Doughs")),
}

/**
 * [ingredients] and [steps] hold one entry per line. An entry that ends with a colon, such as
 * "For the sauce:", is a heading for the entries below it.
 *
 * [photo] and [sourcePhotos] are file names in [ImageStore]. [sourcePhotos] are the pictures of the
 * book page or handwritten note that the recipe was read from.
 */
@Entity(tableName = "recipes")
data class Recipe(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String = "",
    val description: String = "",
    val course: Course = Course.MAINS,
    val section: String = "",
    val servings: String = "",
    val prepTime: String = "",
    val cookTime: String = "",
    val totalTime: String = "",
    val ingredients: List<String> = emptyList(),
    val steps: List<String> = emptyList(),
    val notes: String = "",
    val photo: String? = null,
    val sourcePhotos: List<String> = emptyList(),
    val sourceUrl: String? = null,
)

fun isHeading(line: String) = line.endsWith(":")

data class MenuSection(val title: String, val recipes: List<Recipe>)
data class MenuCourse(val course: Course, val sections: List<MenuSection>)

/** Groups recipes the way the menu prints them. Courses and sections with no recipes are left out. */
fun buildMenu(recipes: List<Recipe>): List<MenuCourse> =
    recipes.groupBy { it.course }.toSortedMap().map { (course, inCourse) ->
        val sections = inCourse.groupBy { it.section.trim() }.map { (title, items) ->
            MenuSection(title, items.sortedBy { it.title.lowercase() })
        }
        // Suggested sections keep their menu order, then the person's own, then the unnamed rest.
        MenuCourse(
            course,
            sections.sortedWith(
                compareBy(
                    { it.title.isEmpty() },
                    { course.sections.indexOf(it.title).let { i -> if (i < 0) Int.MAX_VALUE else i } },
                    { it.title.lowercase() },
                ),
            ),
        )
    }
