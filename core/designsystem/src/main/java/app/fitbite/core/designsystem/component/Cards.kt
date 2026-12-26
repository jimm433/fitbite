package app.fitbite.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import app.fitbite.core.designsystem.theme.LocalBrandPalette

/** 讓卡片和背景分開：依主題描邊；不描邊的主題靠底色區分。 */
fun Modifier.cardShadow(shape: Shape? = null): Modifier = composed {
    val palette = LocalBrandPalette.current
    if (palette.cardBorder <= 0.dp) this
    else border(palette.cardBorder, palette.rim, shape ?: MaterialTheme.shapes.large)
}

/** 首頁頂部、重點卡片用的品牌漸層背景。 */
fun Modifier.heroBackground(shape: Shape? = null): Modifier = composed {
    val p = LocalBrandPalette.current
    val brush = Brush.verticalGradient(listOf(p.heroStart, p.heroEnd))
    if (shape != null) background(brush, shape) else background(brush)
}

/** 放在 [heroBackground] 上的內容：次要文字和淡色按鈕改用看得清楚的顏色。 */
@Composable
fun OnHero(content: @Composable () -> Unit) {
    val p = LocalBrandPalette.current
    val colors = MaterialTheme.colorScheme.copy(
        onSurface = p.onHero,
        onSurfaceVariant = p.onHero.copy(alpha = 0.78f),
        primaryContainer = p.surface,
        onPrimaryContainer = p.ink,
        secondaryContainer = p.surface,
        onSecondaryContainer = p.ink,
    )
    MaterialTheme(colorScheme = colors) {
        CompositionLocalProvider(LocalContentColor provides p.onHero, content = content)
    }
}
