package app.fitbite.core.mascot

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.util.LruCache
import app.fitbite.core.model.Outfit
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

private const val FRAME = 384

/** 角色往下移一點，讓高帽子放得下；畫布和原圖一樣大，穿不穿裝扮角色都一樣大。 */
private const val DROP = 12f

// 以下和 tools/mascot/outfit_art.py 一致：圖寬對應 3.6 個單位，帽口半徑是 1。
private const val ART_UNITS = 3.6f
private const val HAT_BASE = 0.78f
private const val PROP_BASE = 0.94f

/** 帽口比頭頂低一點，看起來才是戴進去，不是放在上面。以帽口半徑為單位。 */
private const val SINK = 0.24f

private val cache = LruCache<Pair<Int, Outfit>, Bitmap>(10)

/** 帽子與道具的原圖，同一段動畫會連續用到同一張。 */
private val artCache = LruCache<Int, Bitmap>(4)

private fun art(context: Context, res: Int): Bitmap =
    artCache.get(res) ?: decode(context, res).also { artCache.put(res, it) }

/** 把一格角色畫上帽子、領巾顏色與道具。會逐像素處理，請在背景執行緒呼叫。 */
fun dressFrame(context: Context, frameRes: Int, outfit: Outfit): Bitmap {
    val key = frameRes to outfit
    cache.get(key)?.let { return it }
    val lying = context.resources.getResourceEntryName(frameRes).contains("_sleep_")
    return dress(context, decode(context, coated(frameRes, outfit.coats)), hatAnchors[frameRes], outfit, lying).also { cache.put(key, it) }
}

/** 把已經讀好的一格畫上裝扮；[frame] 會被改到。[lying] 是趴著睡覺，道具要放到身後才不會擋住臉。 */
internal fun dress(context: Context, frame: Bitmap, anchor: HatAnchor?, outfit: Outfit, lying: Boolean): Bitmap {
    if (outfit.scarf != Outfit.Scarf.GREEN) recolorScarf(frame, outfit.scarf)
    val hat = hatStyle(outfit.hat)
    if (hat != null && hat.shadow && anchor != null) shadeUnderHat(frame, anchor, hat)

    val result = Bitmap.createBitmap(FRAME, FRAME, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(result)
    val prop = propStyle(outfit.prop)
    val behind = prop != null && (prop.behind || lying)
    if (prop != null && behind) drawProp(canvas, art(context, prop.res), prop)
    canvas.drawBitmap(frame, null, RectF(0f, DROP, FRAME.toFloat(), DROP + FRAME), paint())
    if (hat != null && anchor != null) {
        val image = art(context, if (anchor.side) hat.sideRes else hat.res)
        val (x, y) = hatCenter(anchor, hat)
        canvas.drawArt(image, HAT_BASE, anchor.radius * hat.scale * ART_UNITS, x, y + DROP, anchor.angle + hat.tilt)
    }
    if (prop != null && !behind) drawProp(canvas, art(context, prop.res), prop)
    return result
}

private fun paint() = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)

/** 帽口中心在畫格裡的位置，會跟著頭一起歪。 */
private fun hatCenter(anchor: HatAnchor, hat: HatStyle): Pair<Float, Float> {
    val turn = Math.toRadians(anchor.angle.toDouble())
    val dx = hat.right * anchor.radius
    val dy = (SINK + hat.down) * anchor.radius
    return (anchor.x + dx * cos(turn) - dy * sin(turn)).toFloat() to (anchor.y + dx * sin(turn) + dy * cos(turn)).toFloat()
}

/** 帽子壓在毛上的淡淡陰影，只畫在角色身上。 */
private fun shadeUnderHat(frame: Bitmap, anchor: HatAnchor, hat: HatStyle) {
    val (x, y) = hatCenter(anchor, hat)
    val r = anchor.radius * hat.scale
    val shade = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(90, 40, 20, 10)
        maskFilter = BlurMaskFilter(10f, BlurMaskFilter.Blur.NORMAL)
        xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
    }
    Canvas(frame).apply {
        rotate(anchor.angle.toFloat(), x, y)
        drawOval(RectF(x - r * 1.08f, y - r * 0.2f, x + r * 1.08f, y + r * 0.42f), shade)
    }
}

private fun drawProp(canvas: Canvas, image: Bitmap, prop: PropStyle) =
    canvas.drawArt(image, PROP_BASE, prop.size, prop.x, prop.y, prop.tilt)

/** 把圖縮放到寬 [size]，讓圖裡 (0.5, [base]) 那一點落在 ([x], [y])，再繞著它轉 [angle] 度。 */
private fun Canvas.drawArt(image: Bitmap, base: Float, size: Float, x: Float, y: Float, angle: Float) {
    val scale = size / image.width
    val matrix = Matrix().apply {
        setTranslate(-image.width * 0.5f, -image.height * base)
        postScale(scale, scale)
        postRotate(angle)
        postTranslate(x, y)
    }
    drawBitmap(image, matrix, paint())
}

internal fun decode(context: Context, res: Int): Bitmap = BitmapFactory.decodeResource(
    context.resources,
    res,
    BitmapFactory.Options().apply {
        inScaled = false
        inMutable = true
        inPreferredConfig = Bitmap.Config.ARGB_8888
    },
)

private fun recolorScarf(bitmap: Bitmap, scarf: Outfit.Scarf) {
    val pixels = IntArray(bitmap.width * bitmap.height)
    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
    val tint = scarfTint(scarf)
    for (i in pixels.indices) pixels[i] = dyeScarf(pixels[i], tint, scarf.brightness)
    bitmap.setPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
}

/** 新領巾顏色在最亮時的紅、綠、藍（0..1）。 */
internal fun scarfTint(scarf: Outfit.Scarf): FloatArray {
    val h = scarf.hue / 60f
    val sector = floor(h).toInt() % 6
    val f = h - floor(h)
    val low = 1 - scarf.saturation
    val falling = 1 - scarf.saturation * f
    val rising = 1 - scarf.saturation * (1 - f)
    return when (sector) {
        0 -> floatArrayOf(1f, rising, low)
        1 -> floatArrayOf(falling, 1f, low)
        2 -> floatArrayOf(low, 1f, rising)
        3 -> floatArrayOf(low, falling, 1f)
        4 -> floatArrayOf(rising, low, 1f)
        else -> floatArrayOf(1f, low, falling)
    }
}

/**
 * 每隻角色都戴同色系的綠領巾，有的偏黃、有的偏灰。依「像不像領巾」的程度混入新顏色，
 * 邊緣和陰影才會平順；一刀切的話會留下一塊一塊沒換到的綠色。
 */
internal fun dyeScarf(color: Int, tint: FloatArray, brightness: Float): Int {
    val r = color shr 16 and 0xFF
    val g = color shr 8 and 0xFF
    val b = color and 0xFF
    // 綠不夠多、太暗或太亮的一定不是領巾，先略過，省下大部分時間。
    if (g - r <= -16 || g <= 45 || g >= 226 || (g - b) * 10 <= g) return color
    val weight = ramp((g - r).toFloat(), -16f, -6f) *
        ramp((g - b).toFloat() / g, 0.1f, 0.17f) *
        ramp(g.toFloat(), 45f, 75f) *
        (1 - ramp(g.toFloat(), 208f, 226f))
    val light = (maxOf(r, g) * brightness).coerceAtMost(255f)
    fun mix(old: Int, t: Float) = (old + (light * t - old) * weight).roundToInt().coerceIn(0, 255)
    return (color and 0xFF000000.toInt()) or (mix(r, tint[0]) shl 16) or (mix(g, tint[1]) shl 8) or mix(b, tint[2])
}

private fun ramp(value: Float, from: Float, to: Float): Float {
    val t = ((value - from) / (to - from)).coerceIn(0f, 1f)
    return t * t * (3 - 2 * t)
}

/** 一頂帽子的圖與戴法。[right]、[down] 是離頭頂的距離，以帽口半徑為單位。 */
private class HatStyle(
    val res: Int,
    val sideRes: Int,
    val scale: Float = 1f,
    val right: Float = 0f,
    val down: Float = 0f,
    val tilt: Float = 0f,
    val shadow: Boolean = true,
)

private fun hatStyle(hat: Outfit.Hat): HatStyle? = when (hat) {
    Outfit.Hat.NONE -> null
    // 小花別在耳朵旁邊。
    Outfit.Hat.FLOWER -> HatStyle(R.drawable.outfit_hat_flower, R.drawable.outfit_hat_flower_side, 0.62f, right = 0.85f, down = -0.02f, tilt = 14f)
    Outfit.Hat.STRAW -> HatStyle(R.drawable.outfit_hat_straw, R.drawable.outfit_hat_straw_side)
    Outfit.Hat.BEANIE -> HatStyle(R.drawable.outfit_hat_beanie, R.drawable.outfit_hat_beanie_side)
    Outfit.Hat.CHEF -> HatStyle(R.drawable.outfit_hat_chef, R.drawable.outfit_hat_chef_side, 0.9f)
    Outfit.Hat.PARTY -> HatStyle(R.drawable.outfit_hat_party, R.drawable.outfit_hat_party_side)
    Outfit.Hat.BERET -> HatStyle(R.drawable.outfit_hat_beret, R.drawable.outfit_hat_beret_side)
    Outfit.Hat.GRADUATION -> HatStyle(R.drawable.outfit_hat_grad, R.drawable.outfit_hat_grad_side)
    Outfit.Hat.HALO -> HatStyle(R.drawable.outfit_hat_halo, R.drawable.outfit_hat_halo_side, shadow = false)
    Outfit.Hat.HORNS -> HatStyle(R.drawable.outfit_hat_horns, R.drawable.outfit_hat_horns_side)
}

/** 道具放在角色左腳邊；([x], [y]) 是道具底部中心。[behind] 是畫在角色身後。 */
private class PropStyle(
    val res: Int,
    val size: Float,
    val x: Float = 66f,
    val y: Float = 362f,
    val tilt: Float = 0f,
    val behind: Boolean = false,
)

private fun propStyle(prop: Outfit.Prop): PropStyle? = when (prop) {
    Outfit.Prop.NONE -> null
    Outfit.Prop.BALL -> PropStyle(R.drawable.outfit_prop_ball, 150f)
    Outfit.Prop.PLANT -> PropStyle(R.drawable.outfit_prop_plant, 160f)
    // 線的尾端藏在身後，看起來像夥伴牽著。
    Outfit.Prop.BALLOON -> PropStyle(R.drawable.outfit_prop_balloon, 190f, x = 112f, y = 274f, tilt = -15f, behind = true)
    Outfit.Prop.BASKET -> PropStyle(R.drawable.outfit_prop_basket, 140f)
}

/** 衣櫃裡的小圖；「不戴」「不放」沒有圖。 */
fun outfitThumbnail(hat: Outfit.Hat): Int? = hatStyle(hat)?.res

fun outfitThumbnail(prop: Outfit.Prop): Int? = propStyle(prop)?.res
