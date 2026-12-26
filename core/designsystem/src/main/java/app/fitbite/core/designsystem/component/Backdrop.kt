package app.fitbite.core.designsystem.component

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp

/** 被毛玻璃透出來的那一層內容。 */
class Backdrop internal constructor(internal val layer: GraphicsLayer) {
    internal var origin by mutableStateOf(Offset.Zero)
}

@Composable
fun rememberBackdrop(): Backdrop {
    val layer = rememberGraphicsLayer()
    return remember(layer) { Backdrop(layer) }
}

/** 標記「這塊內容會從毛玻璃後面透出來」。毛玻璃本身不能放在裡面。 */
fun Modifier.backdropSource(backdrop: Backdrop): Modifier = this
    .onGloballyPositioned { backdrop.origin = it.positionInRoot() }
    .drawWithContent {
        backdrop.layer.record { this@drawWithContent.drawContent() }
        drawLayer(backdrop.layer)
    }

/** 毛玻璃：把 [backdrop] 模糊後鋪上一層 [color]。Android 11 以下不能模糊，直接用不透明的底色。 */
fun Modifier.frosted(backdrop: Backdrop, shape: Shape, color: Color, background: Color): Modifier = composed {
    val blurred = rememberGraphicsLayer()
    var position by remember { mutableStateOf(Offset.Zero) }
    onGloballyPositioned { position = it.positionInRoot() }
        .clip(shape)
        .drawBehind {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                drawRect(color.copy(alpha = 1f))
                return@drawBehind
            }
            drawRect(background)
            val radius = 24.dp.toPx()
            val offset = backdrop.origin - position
            blurred.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
            blurred.record { translate(offset.x, offset.y) { drawLayer(backdrop.layer) } }
            drawLayer(blurred)
            drawRect(color)
        }
}
