package app.recipekeeper.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.recipekeeper.R
import app.recipekeeper.data.MenuCourse
import app.recipekeeper.data.Recipe
import app.recipekeeper.data.buildMenu
import kotlinx.coroutines.launch

/** [recipes] is null while they are still being read from storage. */
@Composable
fun MenuScreen(recipes: List<Recipe>?, onOpen: (Long) -> Unit, onAdd: () -> Unit, onSettings: () -> Unit) {
    val menu = remember(recipes) { buildMenu(recipes.orEmpty()) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAdd,
                icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
                text = { Text("Add recipe") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
    ) { padding ->
        // The double rule printed around a menu card.
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(10.dp)
                .border(2.dp, MaterialTheme.colorScheme.secondary)
                .padding(5.dp)
                .border(1.dp, MaterialTheme.colorScheme.secondary),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.widthIn(max = 640.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 104.dp),
            ) {
                item { MenuHeader() }
                if (menu.isNotEmpty()) {
                    item {
                        // The header and this row come first, so course n is list item n + 2.
                        CourseIndex(menu) { index -> scope.launch { listState.animateScrollToItem(index + 2) } }
                    }
                    items(menu.size) { index -> CourseBlock(menu[index], onOpen) }
                } else if (recipes != null) {
                    item { EmptyMenu() }
                }
            }
            Box(Modifier.align(Alignment.TopEnd).padding(4.dp)) {
                IconAction(R.drawable.ic_settings, "Settings", onSettings)
            }
        }
    }
}

@Composable
private fun MenuHeader() {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Menu", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
        Text(
            "from my own kitchen",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Ornament(Modifier.padding(top = 14.dp))
    }
}

/** A short rule with a diamond in the middle. */
@Composable
private fun Ornament(modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.secondary
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalDivider(Modifier.width(44.dp), color = color)
        Text("◆", style = MaterialTheme.typography.labelSmall, color = color)
        HorizontalDivider(Modifier.width(44.dp), color = color)
    }
}

@Composable
private fun CourseIndex(menu: List<MenuCourse>, onPick: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp).horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.Center,
    ) {
        menu.forEachIndexed { index, course ->
            TextButton({ onPick(index) }) { Text(course.course.title) }
        }
    }
}

@Composable
private fun CourseBlock(course: MenuCourse, onOpen: (Long) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 26.dp)) {
        Text(
            course.course.title,
            Modifier.fillMaxWidth().semantics { heading() },
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
        )
        HorizontalDivider(Modifier.padding(top = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
        course.sections.forEach { section ->
            Spacer(Modifier.height(14.dp))
            if (section.title.isNotEmpty()) {
                Text(
                    section.title,
                    Modifier.fillMaxWidth().padding(bottom = 2.dp).semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    textAlign = TextAlign.Center,
                )
            }
            section.recipes.forEach { MenuItem(it) { onOpen(it.id) } }
        }
    }
}

/** A dish with its total time where a restaurant would print the price. */
@Composable
private fun MenuItem(recipe: Recipe, onClick: () -> Unit) {
    val dots = MaterialTheme.colorScheme.outline
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text(
                recipe.title,
                Modifier.weight(1f, fill = false).alignByBaseline(),
                style = MaterialTheme.typography.titleLarge,
            )
            if (recipe.totalTime.isNotEmpty()) {
                Text(
                    "",
                    Modifier
                        .weight(0.4f)
                        .alignByBaseline()
                        .padding(horizontal = 6.dp)
                        .drawBehind {
                            val y = size.height * 0.78f
                            drawLine(
                                dots, Offset(0f, y), Offset(size.width, y),
                                strokeWidth = 1.5.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.1f, 5.dp.toPx())),
                            )
                        },
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    recipe.totalTime,
                    Modifier.alignByBaseline(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (recipe.description.isNotEmpty()) {
            Text(
                recipe.description,
                Modifier.padding(end = 48.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptyMenu() {
    Text(
        "Your menu is still blank. Add a recipe from a photo, a web page or a YouTube video, and it will be printed here.",
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 40.dp),
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Center,
    )
}
