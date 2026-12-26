package app.fitbite.core.mascot

import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import app.fitbite.core.model.Mascot
import app.fitbite.core.model.MascotAction
import app.fitbite.core.model.Outfit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * 角色循環動畫。系統關閉動畫（減少動態效果）時只顯示第一格。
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
    val frames = remember(mascot, action) { mascotFrames(mascot, action) }
    val context = LocalContext.current
    val animate = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
    var index by remember(mascot, action) { mutableIntStateOf(0) }
    if (animate) {
        LaunchedEffect(frames) {
            while (true) {
                delay(frames[index].durationMs.toLong())
                index = (index + 1) % frames.size
            }
        }
    }
    // 裝扮要先在背景畫好；畫好之前先顯示原本的樣子。
    val processed = pixelated || !outfit.isPlain
    val dressed by produceState<Map<Int, ImageBitmap>>(emptyMap(), frames, outfit, pixelated) {
        if (processed) {
            value = withContext(Dispatchers.Default) {
                frames.map { it.resId }.distinct().associateWith {
                    (if (pixelated) pixelFrame(context, it, outfit) else dressFrame(context, it, outfit)).asImageBitmap()
                }
            }
        }
    }
    val frame = frames[index].resId
    val bitmap = when {
        pixelated -> dressed[frame] ?: cachedPixelFrame(frame, outfit)?.asImageBitmap()
        processed -> dressed[frame]
        else -> null
    }
    if (pixelated && bitmap == null) {
        // 像素圖很快就畫好，先留空，避免閃一下毛絨版。
        Spacer(modifier)
        return
    }
    Image(
        painter = bitmap?.let { BitmapPainter(it, filterQuality = if (pixelated) FilterQuality.None else FilterQuality.Low) }
            ?: painterResource(frame),
        contentDescription = contentDescription,
        modifier = modifier,
        alignment = if (pixelated) Alignment.BottomCenter else Alignment.Center,
        contentScale = if (pixelated) WholePixelScale else ContentScale.Fit,
    )
}

/** 角色的靜態頭像（揮手第一格），用於選擇清單與 Widget。 */
fun mascotPortrait(mascot: Mascot): Int = mascotFrames(mascot, MascotAction.WAVE).first().resId
