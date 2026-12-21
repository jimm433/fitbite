package app.fitbite.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import app.fitbite.core.designsystem.theme.LocalBrandPalette

/** 卡片的柔和暖色陰影（取代細框線）。 */
fun Modifier.cardShadow(shape: Shape? = null): Modifier = composed {
    val tint = LocalBrandPalette.current.ink.copy(alpha = 0.12f)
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
