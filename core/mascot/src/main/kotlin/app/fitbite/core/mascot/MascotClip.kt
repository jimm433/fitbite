package app.fitbite.core.mascot

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import app.fitbite.core.model.Mascot
import app.fitbite.core.model.MascotAction
import app.fitbite.core.model.Outfit

/** 依經過的時間決定現在該播第幾格。時間都是從開始播放起算的毫秒。 */
internal class ClipClock(private val durations: List<Float>) {
    private var index = 0
    private var now = 0.0
    private var until = durations[0].toDouble()

    /** 離下一次換格還有多久。 */
    val untilNextMs: Double get() = until - now

    /** 走到 [time]，回傳該播的格；下一格還沒準備好就停在原地等。 */
    fun advanceTo(time: Double, ready: (Int) -> Boolean): Int {
        now = time
        // App 剛從背景回來，從現在接著播，不要快轉。
        if (now - until > 500) until = now
        while (now >= until) {
            val next = (index + 1) % durations.size
            if (!ready(next)) {
                until = now
                break
            }
            index = next
            until += durations[index]
        }
        return index
    }
}

internal data class ClipKey(
    val mascot: Mascot,
    val action: MascotAction,
    val outfit: Outfit,
    val pixelated: Boolean,
    /** 顯示得很小時只讀一半大小的圖，省記憶體。 */
    val small: Boolean,
)

/** 播過的動畫留著，再看到時不用重畫。上限 64 MB。 */
private val clips = object : LruCache<ClipKey, List<ImageBitmap>>(64 * 1024) {
    override fun sizeOf(key: ClipKey, value: List<ImageBitmap>): Int =
        value.distinct().sumOf { it.asAndroidBitmap().allocationByteCount } / 1024
}

/** 每段動畫的第一格，畫面一打開就有東西可以放。 */
private val firstFrames = LruCache<ClipKey, ImageBitmap>(24)

internal fun cachedFirstFrame(key: ClipKey): ImageBitmap? = firstFrames.get(key)

internal fun cacheFirstFrame(key: ClipKey, image: ImageBitmap) {
    firstFrames.put(key, image)
}

internal fun cachedClip(key: ClipKey): List<ImageBitmap>? = clips.get(key)

internal fun cacheClip(key: ClipKey, images: List<ImageBitmap>) {
    clips.put(key, images)
}

/** 把一段動畫的每一格畫好。[draw] 請在背景執行緒呼叫。 */
internal class ClipPainter(private val context: Context, private val key: ClipKey) {
    val frames: List<MascotFrame> = mascotFrames(key.mascot, key.action)
    private val done = HashMap<Int, ImageBitmap>()

    fun draw(index: Int): ImageBitmap {
        val res = frames[index].resId
        // 同一格在一輪裡可能出現好幾次（例如揮手來回），只畫一次。
        return done.getOrPut(res) { paint(res).asImageBitmap() }
    }

    private fun paint(res: Int): Bitmap {
        // 裝扮和像素化都要用原尺寸算，最後才縮小。
        val processed = key.pixelated || !key.outfit.isPlain
        val options = BitmapFactory.Options().apply {
            inScaled = false
            inMutable = processed
            inSampleSize = if (key.small && !processed) 2 else 1
        }
        var bitmap = BitmapFactory.decodeResource(context.resources, coated(res, key.outfit.coats), options)
        if (!key.outfit.isPlain) bitmap = dress(context, bitmap, hatAnchors[res], key.outfit, key.action == MascotAction.SLEEP)
        return when {
            key.pixelated -> pixelArt(bitmap)
            key.small && processed -> Bitmap.createScaledBitmap(bitmap, bitmap.width / 2, bitmap.height / 2, true)
            else -> bitmap
        }
    }
}
