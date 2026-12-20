package app.fitbite.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = Ink,
    onPrimary = LightSurface,
    secondary = Sage,
    onSecondary = LightSurface,
    secondaryContainer = SageContainerLight,
    onSecondaryContainer = Ink,
    background = LightBackground,
    onBackground = Ink,
    surface = LightSurface,
    onSurface = Ink,
    surfaceVariant = LightContainer,
    onSurfaceVariant = InkSoft,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightContainer,
    surfaceContainerHigh = LightContainerHigh,
    surfaceContainerHighest = LightContainerHigh,
    outline = InkSoft,
    outlineVariant = LightOutline,
    error = ErrorLight,
)

private val DarkColors = darkColorScheme(
    primary = Paper,
    onPrimary = Ink,
    secondary = SageLight,
    onSecondary = Ink,
    secondaryContainer = SageContainerDark,
    onSecondaryContainer = Paper,
    background = DarkBackground,
    onBackground = Paper,
    surface = DarkSurface,
    onSurface = Paper,
    surfaceVariant = DarkContainer,
    onSurfaceVariant = PaperSoft,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkContainer,
    surfaceContainerHigh = DarkContainerHigh,
    surfaceContainerHighest = DarkContainerHigh,
    outline = PaperSoft,
    outlineVariant = DarkOutline,
    error = ErrorDark,
)

private val FitBiteShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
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
 * FitBite 主題。不使用 Material You 動態取色，並內建 Noto Sans TC，
 * 不受手機系統字型（例如 Samsung 字型樣式）影響，維持一致的品牌質感。
 */
@Composable
fun FitBiteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = FitBiteTypography,
        shapes = FitBiteShapes,
        content = content,
    )
}
