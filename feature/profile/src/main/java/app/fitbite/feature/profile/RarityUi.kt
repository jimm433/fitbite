package app.fitbite.feature.profile

import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.fitbite.core.model.Rarity
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RarityTag(rarity: Rarity, modifier: Modifier = Modifier) = Text(
    rarity.nameZh,
    style = MaterialTheme.typography.labelMedium,
    color = if (rarity == Rarity.LEGEND) Color(0xFF3B2600) else Color.White,
    maxLines = 1,
    modifier = modifier.background(
        Color(
            when (rarity) {
                Rarity.COMMON -> 0xFF6B7280
                Rarity.RARE -> 0xFF2563C9
                Rarity.SUPER -> 0xFF7C3FD0
                Rarity.LEGEND -> 0xFFFFC81E
            },
        ),
        RoundedCornerShape(10.dp),
    ).padding(horizontal = 8.dp, vertical = 2.dp),
)

/** 孵出來時背後的光：稀有是一圈光，超稀有多了星星，傳說再加上放射的光。網頁版的 Glow 一樣。 */
@Composable
fun Glow(rarity: Rarity, on: Boolean, modifier: Modifier) {
    if (rarity == Rarity.COMMON) return
    val context = LocalContext.current
    val calm = remember { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
    var turn by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(on, calm) {
        if (!on || calm || rarity == Rarity.RARE) return@LaunchedEffect
        val start = withInfiniteAnimationFrameNanos { it }
        while (true) withInfiniteAnimationFrameNanos { turn = (it - start) / 16e9f * 360 % 360 }
    }
    val grow by animateFloatAsState(if (on) 1f else 0f, tween(500), label = "光")
    val color = Color(
        when (rarity) {
            Rarity.SUPER -> 0xFFB07CFF
            Rarity.LEGEND -> 0xFFFFC21E
            else -> 0xFF6FB4FF
        },
    )
    Canvas(modifier) {
        if (grow == 0f) return@Canvas
        val u = size.width / 300
        scale(0.5f + grow / 2) {
            fun light(alpha: Float) = Brush.radialGradient(0.3f to color.copy(alpha = 0.75f * alpha * grow), 1f to color.copy(alpha = 0f), center = center, radius = 150 * u)
            if (rarity == Rarity.LEGEND) {
                val ray = Path().apply {
                    moveTo(150 * u, 150 * u)
                    lineTo(128 * u, 0f)
                    lineTo(172 * u, 0f)
                    close()
                }
                val brush = light(0.5f)
                for (i in 0 until 8) rotate(turn + i * 45) { drawPath(ray, brush) }
            }
            drawCircle(light(1f), 150 * u)
            if (rarity != Rarity.RARE) {
                rotate(-turn) {
                    for (i in 0 until 8) {
                        val at = center + Offset(cos(i * PI / 4).toFloat(), sin(i * PI / 4).toFloat()) * (134 * u)
                        drawPath(star(at, (if (i % 2 == 0) 12 else 7) * u), color, alpha = grow)
                    }
                }
            }
        }
    }
}

/** 四個尖角的星星。 */
private fun star(at: Offset, r: Float) = Path().apply {
    val k = r * 0.28f
    moveTo(at.x, at.y - r)
    listOf(k to -k, r to 0f, k to k, 0f to r, -k to k, -r to 0f, -k to -k).forEach { (x, y) -> lineTo(at.x + x, at.y + y) }
    close()
}
