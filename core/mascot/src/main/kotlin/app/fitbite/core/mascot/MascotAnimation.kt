package app.fitbite.core.mascot

import android.provider.Settings
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import app.fitbite.core.model.Mascot
import app.fitbite.core.model.MascotAction
import app.fitbite.core.model.Outfit
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/** 比這個小（像素）就只用一半大小的圖。 */
private const val SMALL_PX = 240

private const val BREATH_MS = 2_600.0

/** 停在原圖時呼吸起伏的更新間隔，約每秒 30 次。 */
private const val BREATH_STEP_MS = 33.0

/** 同時最多兩隻在準備畫格，好友頁一次出現很多隻時才不會搶走畫面。 */
private val painting: CoroutineDispatcher = Dispatchers.Default.limitedParallelism(2)

/**
 * 角色循環動畫。系統關閉動畫（減少動態效果）時只顯示第一格。
 *
 * 畫格都先在背景讀好；換格只重畫這一塊，不會重新排版。
 */
@Composable
fun MascotAnimation(
    mascot: Mascot,
    action: MascotAction,
    modifier: Modifier = Modifier,
    contentDescription: String? = "${mascot.nameZh}正在${action.labelZh}",
    outfit: Outfit = Outfit(),
    /** 畫成像素小動物（電子寵物機用）。 */
    pixelated: Boolean = false,
) {
    val context = LocalContext.current
    val animate = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
    var small by remember { mutableStateOf<Boolean?>(null) }
    // 換動作時先留著上一個畫面，等新動作的第一格好了再換，不會閃一下。
    var image by remember(mascot, outfit, pixelated) {
        val ready = listOf(false, true).firstNotNullOfOrNull { cachedFirstFrame(ClipKey(mascot, action, outfit, pixelated, it)) }
        mutableStateOf(ready)
    }
    var breath by remember { mutableFloatStateOf(0f) }

    // 像素圖本來就很小，不用等量到大小才開始準備。
    val half = if (pixelated) false else small
    LaunchedEffect(mascot, action, outfit, pixelated, animate, half) {
        val key = ClipKey(mascot, action, outfit, pixelated, half ?: return@LaunchedEffect)
        val cached = cachedClip(key)
        val painter = withContext(painting) {
            ClipPainter(context, key).also { if (cached == null) cacheFirstFrame(key, it.draw(0)) }
        }
        val frames = painter.frames
        val images = arrayOfNulls<ImageBitmap>(frames.size)
        if (cached != null) {
            cached.forEachIndexed { i, bitmap -> images[i] = bitmap }
        } else {
            images[0] = painter.draw(0)
        }
        image = images[0]
        breath = 0f
        if (!animate) return@LaunchedEffect
        if (cached == null) {
            // 一邊播一邊準備後面的畫格。
            launch {
                for (i in 1 until frames.size) images[i] = withContext(painting) { painter.draw(i) }
                cacheClip(key, images.map { checkNotNull(it) })
            }
        }

        // 很小的角色看不出呼吸；像素版要維持整數格；散步時身體本來就在動。
        val breathes = !pixelated && !key.small && action != MascotAction.WALK
        val clock = ClipClock(frames.map { it.durationMs })
        val start = withInfiniteAnimationFrameNanos { it }
        while (true) {
            val wait = if (breathes) minOf(BREATH_STEP_MS, clock.untilNextMs) else clock.untilNextMs
            // 提早一點醒來，才趕得上該換的那一次畫面更新。
            delay((wait - 8).coerceAtLeast(0.0).toLong())
            val now = (withInfiniteAnimationFrameNanos { it } - start) / 1e6
            image = images[clock.advanceTo(now) { images[it] != null }]
            if (breathes) breath = sin(now / BREATH_MS * 2 * PI).toFloat()
        }
    }

    // 還沒讀好之前先放原圖。像素版很快就好，先留空，避免閃一下毛絨版。
    val waiting by remember(mascot, outfit, pixelated) { derivedStateOf { image == null } }
    val placeholder = if (waiting && !pixelated) painterResource(mascotFrames(mascot, action).first().resId) else null
    Spacer(
        modifier
            .semantics {
                if (contentDescription != null) {
                    this.contentDescription = contentDescription
                    role = Role.Image
                }
            }
            .onSizeChanged { small = maxOf(it.width, it.height) <= SMALL_PX }
            .graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 0.95f)
                scaleY = 1f + 0.012f * breath
                scaleX = 1f - 0.006f * breath
            }
            .drawBehind {
                val bitmap = image
                if (bitmap != null) {
                    drawFrame(bitmap, pixelated)
                } else if (placeholder != null) {
                    val side = size.minDimension
                    translate((size.width - side) / 2, (size.height - side) / 2) {
                        with(placeholder) { draw(Size(side, side)) }
                    }
                }
            },
    )
}

private fun DrawScope.drawFrame(bitmap: ImageBitmap, pixelated: Boolean) {
    val source = Size(bitmap.width.toFloat(), bitmap.height.toFloat())
    val scale = (if (pixelated) WholePixelScale else ContentScale.Fit).computeScaleFactor(source, size)
    val width = source.width * scale.scaleX
    val height = source.height * scale.scaleY
    val left = ((size.width - width) / 2).roundToInt().toFloat()
    // 像素版站在螢幕底部，其他置中。
    val top = (if (pixelated) size.height - height else (size.height - height) / 2).roundToInt().toFloat()
    translate(left, top) {
        drawImage(
            image = bitmap,
            dstSize = IntSize(width.roundToInt(), height.roundToInt()),
            filterQuality = if (pixelated) FilterQuality.None else FilterQuality.Low,
        )
    }
}

/** 角色的靜態頭像（揮手第一格），用於選擇清單與 Widget。 */
fun mascotPortrait(mascot: Mascot): Int = mascotFrames(mascot, MascotAction.WAVE).first().resId
