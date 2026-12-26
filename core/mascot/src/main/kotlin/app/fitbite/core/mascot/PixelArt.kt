package app.fitbite.core.mascot

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.util.LruCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.ScaleFactor
import app.fitbite.core.model.Outfit
import kotlin.math.floor
import kotlin.math.roundToInt

/** 一個像素方塊等於原圖的 6×6，角色大約 48 格高。 */
private const val CELL = 6
private const val OUTLINE = 0xFF241A14.toInt()

private val cache = LruCache<Pair<Int, Outfit>, Bitmap>(40)

/** 已經畫好的像素圖；還沒畫過時是 null。 */
internal fun cachedPixelFrame(frameRes: Int, outfit: Outfit): Bitmap? = cache.get(frameRes to outfit)

/**
 * 把一格角色（連同裝扮）變成像素畫：平均成方塊、減少顏色、外圍描一圈深色。
 * 回傳的圖很小，放大時要關掉平滑。請在背景執行緒呼叫。
 */
internal fun pixelFrame(context: Context, frameRes: Int, outfit: Outfit): Bitmap {
    val key = frameRes to outfit
    cache.get(key)?.let { return it }
    val source = if (outfit.isPlain) decode(context, frameRes) else dressFrame(context, frameRes, outfit)
    val w = source.width / CELL
    val h = source.height / CELL
    val pixels = IntArray(source.width * source.height)
    source.getPixels(pixels, 0, source.width, 0, 0, source.width, source.height)
    val small = IntArray(w * h) { i -> averageCell(pixels, source.width, i % w, i / w) }

    fun solid(x: Int, y: Int) = x in 0 until w && y in 0 until h && Color.alpha(small[y * w + x]) >= 128
    val hsv = FloatArray(3)
    val out = IntArray(w * h) { i ->
        val x = i % w
        val y = i / w
        when {
            solid(x, y) -> fewerColors(small[i], hsv)
            solid(x + 1, y) || solid(x - 1, y) || solid(x, y + 1) || solid(x, y - 1) -> OUTLINE
            else -> Color.TRANSPARENT
        }
    }
    return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888).also { cache.put(key, it) }
}

/** 以透明度加權平均一個方塊，邊緣才不會混進黑色。 */
private fun averageCell(pixels: IntArray, stride: Int, cx: Int, cy: Int): Int {
    var a = 0
    var r = 0
    var g = 0
    var b = 0
    for (y in cy * CELL until (cy + 1) * CELL) {
        for (x in cx * CELL until (cx + 1) * CELL) {
            val c = pixels[y * stride + x]
            val alpha = Color.alpha(c)
            a += alpha
            r += Color.red(c) * alpha
            g += Color.green(c) * alpha
            b += Color.blue(c) * alpha
        }
    }
    if (a == 0) return Color.TRANSPARENT
    return Color.argb(a / (CELL * CELL), r / a, g / a, b / a)
}

private fun fewerColors(color: Int, hsv: FloatArray): Int {
    Color.colorToHSV(color, hsv)
    hsv[0] = (hsv[0] / 12f).roundToInt() * 12f % 360f
    hsv[1] = ((hsv[1] * 1.1f).coerceAtMost(1f) * 5).roundToInt() / 5f
    hsv[2] = (((hsv[2] - 0.5f) * 1.25f + 0.52f).coerceIn(0f, 1f) * 6).roundToInt() / 6f
    return Color.HSVToColor(hsv)
}

/** 只放大整數倍，每個像素方塊才會一樣大。 */
internal val WholePixelScale = object : ContentScale {
    override fun computeScaleFactor(srcSize: Size, dstSize: Size): ScaleFactor {
        val fit = minOf(dstSize.width / srcSize.width, dstSize.height / srcSize.height)
        val scale = if (fit >= 1f) floor(fit) else fit
        return ScaleFactor(scale, scale)
    }
}
