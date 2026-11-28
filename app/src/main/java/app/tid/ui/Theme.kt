package app.tid.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Green and red are the only strong colors in the app: go and stop. */
object TidColors {
    val Go = Color(0xFF2E7D32)
    val Stop = Color(0xFFC62828)
    val Switch = Color(0xFFEF6C00) // warm orange: "change task"
}

private val Light = lightColorScheme(
    primary = Color(0xFF37474F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3E7EA),
    onPrimaryContainer = Color(0xFF1C2529),
    secondary = Color(0xFF546E7A),
    secondaryContainer = Color(0xFFE3E7EA),
    onSecondaryContainer = Color(0xFF1C2529),
    background = Color(0xFFFAFAFA),
    onBackground = Color(0xFF1A1A1A),
    surface = Color(0xFFFAFAFA),
    onSurface = Color(0xFF1A1A1A),
    surfaceVariant = Color(0xFFE8EAEC),
    onSurfaceVariant = Color(0xFF4A5157),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF4F5F6),
    surfaceContainer = Color(0xFFEFF1F2),
    surfaceContainerHigh = Color(0xFFF4F5F6),
    surfaceContainerHighest = Color(0xFFE3E6E8),
    outline = Color(0xFFB0B6BB),
    outlineVariant = Color(0xFFD5D9DC),
    error = TidColors.Stop,
)

private val Dark = darkColorScheme(
    primary = Color(0xFFCFD8DC),
    onPrimary = Color(0xFF1C2529),
    primaryContainer = Color(0xFF2C3438),
    onPrimaryContainer = Color(0xFFE3E7EA),
    secondary = Color(0xFFB0BEC5),
    secondaryContainer = Color(0xFF2C3438),
    onSecondaryContainer = Color(0xFFE3E7EA),
    background = Color(0xFF121212),
    onBackground = Color(0xFFE6E6E6),
    surface = Color(0xFF121212),
    onSurface = Color(0xFFE6E6E6),
    surfaceVariant = Color(0xFF2A2D30),
    onSurfaceVariant = Color(0xFFBFC5CA),
    surfaceContainerLowest = Color(0xFF0D0D0D),
    surfaceContainerLow = Color(0xFF1A1B1D),
    surfaceContainer = Color(0xFF1E2022),
    surfaceContainerHigh = Color(0xFF242628),
    surfaceContainerHighest = Color(0xFF2E3033),
    outline = Color(0xFF5F666B),
    outlineVariant = Color(0xFF3A3F43),
    error = Color(0xFFEF5350),
)

@Composable
fun TidTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
