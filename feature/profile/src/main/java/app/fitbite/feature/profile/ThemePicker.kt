package app.fitbite.feature.profile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.fitbite.core.data.ThemeMode
import app.fitbite.core.designsystem.component.SegmentedSelector
import app.fitbite.core.designsystem.theme.BrandPalette
import app.fitbite.core.designsystem.theme.BrandStyle
import app.fitbite.core.designsystem.theme.HomeLayout
import app.fitbite.core.designsystem.theme.palette

/** 選主題：四張縮小的首頁，點了馬上換；下面選深淺色。 */
@Composable
internal fun ThemePicker(
    style: BrandStyle,
    onStyle: (BrandStyle) -> Unit,
    mode: ThemeMode,
    onMode: (ThemeMode) -> Unit,
) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BrandStyle.entries.forEach { option ->
                val selected = option == style
                val shape = MaterialTheme.shapes.medium
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clip(shape)
                        .selectable(selected = selected, role = Role.RadioButton, onClick = { onStyle(option) }),
                ) {
                    val p = option.palette(dark)
                    Canvas(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.62f)
                            .clip(shape)
                            .background(p.background)
                            .border(
                                if (selected) 3.dp else 1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape,
                            ),
                    ) { drawMiniHome(p) }
                    Text(
                        option.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
            }
        }
        SegmentedSelector(ThemeMode.entries.map { it to it.label }, mode, onMode)
    }
}

/** 用幾個色塊畫出那個主題的首頁。座標是寬高的比例。 */
private fun DrawScope.drawMiniHome(p: BrandPalette) {
    fun block(color: Color, x: Float, y: Float, w: Float, h: Float, r: Float = 0.06f) = drawRoundRect(
        color,
        topLeft = Offset(x * size.width, y * size.height),
        size = Size(w * size.width, h * size.height),
        cornerRadius = CornerRadius(r * size.width),
    )
    fun lines(from: Float) {
        repeat(3) { i ->
            val y = from + i * 0.12f
            block(p.badge, 0.12f, y, 0.13f, 0.08f, 0.04f)
            block(p.containerHigh, 0.31f, y + 0.02f, 0.4f, 0.035f)
            block(p.primary, 0.79f, y + 0.01f, 0.1f, 0.06f, 0.05f)
        }
    }
    when (p.layout) {
        HomeLayout.BENTO -> {
            block(p.rim, 0.09f, 0.1f, 0.82f, 0.8f, 0.12f)
            block(p.surface, 0.13f, 0.13f, 0.74f, 0.2f, 0.08f)
            block(p.ink, 0.19f, 0.17f, 0.28f, 0.07f, 0.02f)
            block(p.highlight, 0.19f, 0.27f, 0.5f, 0.025f)
            block(p.highlight, 0.13f, 0.355f, 0.44f, 0.25f, 0.08f)
            block(Color(0xFFDFE8CF), 0.18f, 0.385f, 0.34f, 0.14f, 0.04f)
            block(p.sideCell, 0.61f, 0.355f, 0.26f, 0.1125f, 0.08f)
            block(p.sideCell, 0.61f, 0.4925f, 0.26f, 0.1125f, 0.08f)
            block(p.mealsCell, 0.13f, 0.63f, 0.74f, 0.11f, 0.08f)
            block(p.surface, 0.13f, 0.765f, 0.74f, 0.11f, 0.08f)
        }

        HomeLayout.PLAIN -> {
            block(p.ink, 0.12f, 0.16f, 0.42f, 0.12f, 0.03f)
            drawCircle(Color(0xFFC98350), radius = size.width * 0.13f, center = Offset(size.width * 0.75f, size.height * 0.22f))
            block(p.containerHigh, 0.12f, 0.35f, 0.76f, 0.035f)
            block(p.highlight, 0.12f, 0.35f, 0.45f, 0.035f)
            lines(0.48f)
        }

        HomeLayout.ONSEN -> {
            drawRect(p.heroStart, size = Size(size.width, size.height * 0.42f))
            drawCircle(Color(0xFFC98350), radius = size.width * 0.17f, center = Offset(size.width * 0.72f, size.height * 0.3f))
            drawRect(p.highlight, topLeft = Offset(0f, size.height * 0.33f), size = Size(size.width, size.height * 0.1f))
            block(p.onHero, 0.12f, 0.12f, 0.34f, 0.1f, 0.03f)
            lines(0.52f)
        }
    }
}
