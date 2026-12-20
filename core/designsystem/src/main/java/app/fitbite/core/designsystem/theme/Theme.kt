package app.fitbite.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Ink,
    onPrimary = White,
    secondary = Sage,
    onSecondary = White,
    secondaryContainer = SageContainer,
    onSecondaryContainer = Ink,
    background = Paper,
    onBackground = Ink,
    surface = White,
    onSurface = Ink,
    surfaceVariant = Mist,
    onSurfaceVariant = Graphite,
    outline = Stone,
    outlineVariant = Mist,
)

private val DarkColors = darkColorScheme(
    primary = Paper,
    onPrimary = Ink,
    secondary = SageLight,
    onSecondary = Ink,
    secondaryContainer = SageContainerDark,
    onSecondaryContainer = Paper,
    background = Night,
    onBackground = Paper,
    surface = NightSurface,
    onSurface = Paper,
    surfaceVariant = NightOutline,
    onSurfaceVariant = Mist,
    outline = Stone,
    outlineVariant = NightOutline,
)

/** 三大營養素的固定色，深淺色模式共用。 */
@Immutable
data class MacroColors(
    val protein: Color = Slate,
    val carb: Color = Clay,
    val fat: Color = Sand,
)

val LocalMacroColors = staticCompositionLocalOf { MacroColors() }

/**
 * FitBite 主題。刻意不使用 Material You 動態取色，維持品牌一致的低飽和配色。
 */
@Composable
fun FitBiteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = FitBiteTypography,
        content = content,
    )
}
