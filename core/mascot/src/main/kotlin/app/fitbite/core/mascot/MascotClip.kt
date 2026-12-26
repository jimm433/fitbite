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
import kotlin.math.roundToInt

/** 兩張原圖之間補了幾格，由 tools/mascot/gen_tweens.py 產生。 */
internal const val TWEENS = 7

/** 換姿勢最多花這麼久；原圖停留時間更長時，剩下的時間停在原圖。 */
private const val MAX_MOVE_MS = 280f

/** 實際播放的一格：沒有 [tween] 就是原圖，有的話是往 [next] 走到一半的補間圖。 */
internal data class ClipFrame(
    val key: MascotFrame,
    val next: MascotFrame,
    /** 第幾張補間（1..[TWEENS]），0 是原圖。 */
    val tween: Int,
    val tweenAsset: String?,
    val durationMs: Float,
)

/** 補間圖只存一個方向，反過來播就倒著拿。 */
internal fun tweenAsset(mascot: Mascot, from: String, to: String, step: Int, exists: (String) -> Boolean): String? {
    val dir = "mascot/${mascot.name.lowercase()}"
    return "$dir/$from-$to-$step.webp".takeIf(exists)
        ?: "$dir/$to-$from-${TWEENS + 1 - step}.webp".takeIf(exists)
}

/** 把原圖的動畫排成含補間的時間表，總長度和原本一樣。 */
internal fun clipFrames(mascot: Mascot, action: MascotAction, exists: (String) -> Boolean): List<ClipFrame> {
    val keys = mascotFrames(mascot, action)
    return keys.flatMapIndexed { i, key ->
        val next = keys[(i + 1) % keys.size]
        val assets = (1..TWEENS).mapNotNull { tweenAsset(mascot, key.pose, next.pose, it, exists) }
        if (assets.size < TWEENS) return@flatMapIndexed listOf(ClipFrame(key, next, 0, null, key.durationMs.toFloat()))
        val move = minOf(key.durationMs.toFloat(), MAX_MOVE_MS)
        val step = move / (TWEENS + 1)
        listOf(ClipFrame(key, next, 0, null, key.durationMs - move + step)) +
            assets.mapIndexed { k, asset -> ClipFrame(key, next, k + 1, asset, step) }
    }
}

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

/** 依播放順序把一段動畫的每一格畫好。[draw] 請在背景執行緒、從第一格開始依序呼叫。 */
internal class ClipPainter(private val context: Context, private val key: ClipKey) {
    val frames: List<ClipFrame> = run {
        val dir = "mascot/${key.mascot.name.lowercase()}"
        val files = context.assets.list(dir).orEmpty().mapTo(HashSet()) { "$dir/$it" }
        clipFrames(key.mascot, key.action, files::contains)
    }
    private val artist = PixelArtist()
    private val done = HashMap<Any, ImageBitmap>()

    fun draw(index: Int): ImageBitmap {
        val frame = frames[index]
        // 同一格在一輪裡可能出現好幾次（例如揮手來回），只畫一次。
        return done.getOrPut(frame.tweenAsset ?: frame.key.resId) { paint(frame).asImageBitmap() }
    }

    private fun paint(frame: ClipFrame): Bitmap {
        // 裝扮和像素化都要用原尺寸算，最後才縮小。
        val processed = key.pixelated || !key.outfit.isPlain
        val options = BitmapFactory.Options().apply {
            inScaled = false
            inMutable = processed
            inSampleSize = if (key.small && !processed) 2 else 1
        }
        var bitmap = if (frame.tweenAsset == null) {
            BitmapFactory.decodeResource(context.resources, frame.key.resId, options)
        } else {
            context.assets.open(frame.tweenAsset).use { checkNotNull(BitmapFactory.decodeStream(it, null, options)) }
        }
        if (!key.outfit.isPlain) bitmap = dress(context, bitmap, anchor(frame), key.outfit, key.action == MascotAction.SLEEP)
        return when {
            key.pixelated -> artist.draw(bitmap)
            key.small && processed -> Bitmap.createScaledBitmap(bitmap, bitmap.width / 2, bitmap.height / 2, true)
            else -> bitmap
        }
    }
}

/** 補間畫格的帽子位置，跟著頭從前一張移到下一張。 */
private fun anchor(frame: ClipFrame): HatAnchor? {
    val from = hatAnchors[frame.key.resId]
    if (frame.tween == 0) return from
    val to = hatAnchors[frame.next.resId]
    val t = frame.tween / (TWEENS + 1f)
    if (from == null || to == null) return if (t < 0.5f) from else to
    fun mix(a: Int, b: Int) = (a + (b - a) * t).roundToInt()
    return HatAnchor(
        x = mix(from.x, to.x),
        y = mix(from.y, to.y),
        radius = mix(from.radius, to.radius),
        angle = mix(from.angle, to.angle),
        side = if (t < 0.5f) from.side else to.side,
    )
}
