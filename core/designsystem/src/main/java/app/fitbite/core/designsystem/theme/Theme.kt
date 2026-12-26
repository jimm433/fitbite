package app.fitbite.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private fun schemeOf(p: BrandPalette, dark: Boolean): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = p.primary,
        onPrimary = p.onPrimary,
        primaryContainer = p.primaryContainer,
        onPrimaryContainer = p.onPrimaryContainer,
        secondary = p.success,
        onSecondary = if (dark) p.background else Color.White,
        secondaryContainer = p.primaryContainer,
        onSecondaryContainer = p.onPrimaryContainer,
        tertiary = p.highlight,
        onTertiary = p.ink,
        tertiaryContainer = p.successContainer,
        onTertiaryContainer = p.ink,
        background = p.background,
        onBackground = p.ink,
        surface = p.surface,
        onSurface = p.ink,
        surfaceVariant = p.container,
        onSurfaceVariant = p.inkSoft,
        surfaceTint = Color.Transparent,
        surfaceBright = p.surface,
        surfaceDim = p.background,
        surfaceContainerLowest = p.surface,
        surfaceContainerLow = p.surface,
        surfaceContainer = p.container,
        surfaceContainerHigh = p.containerHigh,
        surfaceContainerHighest = p.containerHigh,
        inverseSurface = p.ink,
        inverseOnSurface = p.background,
        inversePrimary = p.heroRing,
        outline = p.inkSoft,
        outlineVariant = p.outline,
        error = p.error,
    )
}

/** 目前風格的品牌色，給漸層、進度環等 Material 色票沒有的地方用。 */
val LocalBrandPalette = staticCompositionLocalOf { Palettes.BentoLight }

private val FitBiteShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(34.dp),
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
    style: BrandStyle = BrandStyle.BENTO,
    content: @Composable () -> Unit,
) {
    val palette = Palettes.of(style, darkTheme)
    CompositionLocalProvider(LocalBrandPalette provides palette) {
        MaterialTheme(
            colorScheme = schemeOf(palette, darkTheme),
            typography = FitBiteTypography,
            shapes = FitBiteShapes,
            content = content,
        )
    }
}
