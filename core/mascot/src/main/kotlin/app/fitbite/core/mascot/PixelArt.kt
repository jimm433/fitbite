package app.fitbite.core.mascot

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.ScaleFactor
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

/** 一個像素方塊等於原圖的 6×6，角色大約 48 格高。 */
private const val CELL = 6
private const val OUTLINE = 0xFF241A14.toInt()

/** 和上一格差不到這麼多的方塊沿用上一格的顏色，沒在動的地方才不會一直閃。 */
private const val STEADY = 14

/**
 * 把連續的畫格一格一格變成像素畫：平均成方塊、減少顏色、外圍描一圈深色。
 * 要照播放順序餵進來；回傳的圖很小，放大時要關掉平滑。請在背景執行緒呼叫。
 */
internal class PixelArtist {
    private var previous: IntArray? = null

    fun draw(source: Bitmap): Bitmap {
        val w = source.width / CELL
        val h = source.height / CELL
        val pixels = IntArray(source.width * source.height)
        source.getPixels(pixels, 0, source.width, 0, 0, source.width, source.height)
        val before = previous?.takeIf { it.size == w * h }
        val small = IntArray(w * h) { i ->
            val color = averageCell(pixels, source.width, i % w, i / w)
            if (before != null && nearlySame(before[i], color)) before[i] else color
        }
        previous = small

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
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }
}

private fun nearlySame(a: Int, b: Int): Boolean =
    abs(Color.alpha(a) - Color.alpha(b)) < STEADY &&
        abs(Color.red(a) - Color.red(b)) < STEADY &&
        abs(Color.green(a) - Color.green(b)) < STEADY &&
        abs(Color.blue(a) - Color.blue(b)) < STEADY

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
