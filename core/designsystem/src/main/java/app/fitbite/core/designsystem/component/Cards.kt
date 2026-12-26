package app.fitbite.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import app.fitbite.core.designsystem.theme.LocalBrandPalette

/** 讓卡片和背景分開：描邊風格畫粗框，其他風格用柔和陰影。 */
fun Modifier.cardShadow(shape: Shape? = null): Modifier = composed {
    val palette = LocalBrandPalette.current
    if (palette.outlined) return@composed border(2.dp, palette.rim, shape ?: MaterialTheme.shapes.large)
    val tint = palette.ink.copy(alpha = 0.12f)
    shadow(
        elevation = 10.dp,
        shape = shape ?: MaterialTheme.shapes.large,
        clip = false,
        ambientColor = tint,
        spotColor = tint,
    )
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
