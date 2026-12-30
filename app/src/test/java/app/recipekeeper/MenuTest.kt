package app.recipekeeper

import app.recipekeeper.data.Course
import app.recipekeeper.data.Recipe
import app.recipekeeper.data.buildMenu
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MenuTest {
    @Test
    fun menuFollowsCourseAndSectionOrder() {
        val menu = buildMenu(
            listOf(
                Recipe(title = "Mystery stew", course = Course.MAINS),
                Recipe(title = "Shakshuka", course = Course.BREAKFAST, section = "Eggs"),
                Recipe(title = "Paella", course = Course.MAINS, section = "Rice & Grains"),
                Recipe(title = "Pot pie", course = Course.MAINS, section = "Family favourites"),
                Recipe(title = "schnitzel", course = Course.MAINS, section = "Poultry"),
                Recipe(title = "Coq au vin", course = Course.MAINS, section = "Poultry"),
            ),
        )
        assertEquals(listOf(Course.BREAKFAST, Course.MAINS), menu.map { it.course })
        val mains = menu[1].sections
        assertEquals(listOf("Poultry", "Rice & Grains", "Family favourites", ""), mains.map { it.title })
        assertEquals(listOf("Coq au vin", "schnitzel"), mains[0].recipes.map { it.title })
    }

    @Test
    fun formTurnsLinesIntoEntriesAndKnowsWhenItChanged() {
        val saved = Recipe(id = 7, title = "Soup", ingredients = listOf("1 onion"), steps = listOf("Chop.", "Boil."))
        val form = RecipeForm(saved)
        assertFalse(form.hasUnsavedWork)
        assertEquals(saved, form.toRecipe())

        val edited = form.copy(ingredients = "For the soup:\n\n 1 onion \n2 carrots\n")
        assertTrue(edited.hasUnsavedWork)
        assertEquals(listOf("For the soup:", "1 onion", "2 carrots"), edited.toRecipe().ingredients)

        assertFalse(RecipeForm(Recipe()).hasUnsavedWork)
        assertTrue("a fresh import counts as unsaved", RecipeForm(Recipe(title = "Soup")).hasUnsavedWork)
    }
}
