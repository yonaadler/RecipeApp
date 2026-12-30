package app.recipekeeper.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.recipekeeper.R

private val Cormorant = FontFamily(
    Font(R.font.cormorant_medium, FontWeight.Medium),
    Font(R.font.cormorant_bold, FontWeight.Bold),
    Font(R.font.cormorant_italic, FontWeight.Medium, FontStyle.Italic),
)
private val Playfair = FontFamily(
    Font(R.font.playfair_sc, FontWeight.Normal),
    Font(R.font.playfair_sc_bold, FontWeight.Bold),
)

private val Light = lightColorScheme(
    primary = Color(0xFF7A1F2B),
    onPrimary = Color(0xFFFBF5E6),
    primaryContainer = Color(0xFFF0DDD0),
    onPrimaryContainer = Color(0xFF4A0F18),
    secondary = Color(0xFF7D6032),
    onSecondary = Color(0xFFFBF5E6),
    secondaryContainer = Color(0xFFEEE2C6),
    onSecondaryContainer = Color(0xFF3B2C12),
    background = Color(0xFFFBF5E6),
    onBackground = Color(0xFF2B2118),
    surface = Color(0xFFFBF5E6),
    onSurface = Color(0xFF2B2118),
    surfaceVariant = Color(0xFFF1E8D2),
    onSurfaceVariant = Color(0xFF66553F),
    surfaceContainerLow = Color(0xFFF7F0DE),
    surfaceContainer = Color(0xFFF5EDD9),
    surfaceContainerHigh = Color(0xFFF1E8D2),
    surfaceContainerHighest = Color(0xFFEDE3CB),
    outline = Color(0xFF8F7D62),
    outlineVariant = Color(0xFFCFBF9F),
    error = Color(0xFFA3271C),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFE3B26B),
    onPrimary = Color(0xFF33220A),
    primaryContainer = Color(0xFF4A3518),
    onPrimaryContainer = Color(0xFFF6DFB8),
    secondary = Color(0xFFC9B48E),
    onSecondary = Color(0xFF33290F),
    secondaryContainer = Color(0xFF433824),
    onSecondaryContainer = Color(0xFFEDE0C5),
    background = Color(0xFF1D1814),
    onBackground = Color(0xFFEFE6D5),
    surface = Color(0xFF1D1814),
    onSurface = Color(0xFFEFE6D5),
    surfaceVariant = Color(0xFF2E2720),
    onSurfaceVariant = Color(0xFFC4B59D),
    surfaceContainerLow = Color(0xFF241E19),
    surfaceContainer = Color(0xFF29221C),
    surfaceContainerHigh = Color(0xFF322A23),
    surfaceContainerHighest = Color(0xFF3C332B),
    outline = Color(0xFF9A8A72),
    outlineVariant = Color(0xFF574A39),
)

private val Type = Typography().let { base ->
    // Cormorant runs small, so its sizes are a step larger than Material's.
    val serif = TextStyle(fontFamily = Cormorant, fontWeight = FontWeight.Medium)
    val caps = TextStyle(fontFamily = Playfair)
    base.copy(
        displaySmall = caps.copy(fontSize = 38.sp, lineHeight = 44.sp, fontWeight = FontWeight.Bold),
        headlineMedium = serif.copy(fontSize = 34.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold),
        headlineSmall = caps.copy(fontSize = 25.sp, lineHeight = 32.sp, letterSpacing = 1.sp),
        titleLarge = serif.copy(fontSize = 22.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold),
        titleMedium = serif.copy(fontSize = 21.sp, lineHeight = 26.sp, fontStyle = FontStyle.Italic),
        bodyLarge = serif.copy(fontSize = 20.sp, lineHeight = 26.sp),
        bodyMedium = serif.copy(fontSize = 18.sp, lineHeight = 23.sp),
    )
}

@Composable
fun RecipeKeeperTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Dark else Light,
        typography = Type,
        content = content,
    )
}
