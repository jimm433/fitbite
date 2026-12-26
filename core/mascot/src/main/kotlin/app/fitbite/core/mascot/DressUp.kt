package app.fitbite.core.mascot

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.LruCache
import app.fitbite.core.model.Outfit

private const val FRAME = 384

/** 裝扮後的畫布比原圖大，上方留給帽子、左邊留給道具。 */
private const val CANVAS = 480
private const val LEFT = 48f
private const val TOP = 96f

/** 帽子圖是 200×200，帽底中心在 (100, 150)、帽底寬約 120。 */
private const val HAT_SIZE = 200f
private const val HAT_BASE_WIDTH = 120f
private const val HAT_BASE_Y = 150f
private const val PROP_SIZE = 150f

private val cache = LruCache<Pair<Int, Outfit>, Bitmap>(10)

/** 帽子與道具的原圖，補間畫格會連續用到同一張。 */
private val artCache = LruCache<Int, Bitmap>(4)

private fun art(context: Context, res: Int): Bitmap =
    artCache.get(res) ?: decode(context, res).also { artCache.put(res, it) }

/** 把一格角色畫上帽子、領巾顏色與道具。會逐像素處理，請在背景執行緒呼叫。 */
fun dressFrame(context: Context, frameRes: Int, outfit: Outfit): Bitmap {
    val key = frameRes to outfit
    cache.get(key)?.let { return it }
    return dress(context, decode(context, frameRes), hatAnchors[frameRes], outfit).also { cache.put(key, it) }
}

/** 把已經讀好的一格畫上裝扮；[frame] 會被改到。 */
internal fun dress(context: Context, frame: Bitmap, anchor: HatAnchor?, outfit: Outfit): Bitmap {
    if (outfit.scarf != Outfit.Scarf.GREEN) recolorScarf(frame, outfit.scarf)

    val result = Bitmap.createBitmap(CANVAS, CANVAS, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(result)
    val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    canvas.drawBitmap(frame, null, RectF(LEFT, TOP, LEFT + FRAME, TOP + FRAME), paint)

    val hat = hatRes(outfit.hat)
    if (hat != null && anchor != null) {
        val scale = anchor.width * 0.66f / HAT_BASE_WIDTH
        val x = LEFT + anchor.x - HAT_SIZE / 2 * scale
        val y = TOP + anchor.y + anchor.width * 0.03f - HAT_BASE_Y * scale
        canvas.drawBitmap(art(context, hat), null, RectF(x, y, x + HAT_SIZE * scale, y + HAT_SIZE * scale), paint)
    }
    propRes(outfit.prop)?.let {
        val y = CANVAS - 26f - PROP_SIZE * 0.95f
        canvas.drawBitmap(art(context, it), null, RectF(0f, y, PROP_SIZE, y + PROP_SIZE), paint)
    }
    return result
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

/** 每隻角色都戴同色系的綠領巾，所以挑出綠色的像素換色就好。 */
private fun recolorScarf(bitmap: Bitmap, scarf: Outfit.Scarf) {
    val pixels = IntArray(bitmap.width * bitmap.height)
    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
    val hsv = FloatArray(3)
    for (i in pixels.indices) {
        val c = pixels[i]
        val alpha = Color.alpha(c)
        // 領巾是綠的，綠色不是最強（留一點誤差）的像素不用換算，省下大部分時間。
        if (alpha == 0 || Color.green(c) <= Color.blue(c) || Color.green(c) * 1.05f < Color.red(c)) continue
        Color.colorToHSV(c, hsv)
        if (hsv[0] <= 58f || hsv[0] >= 140f || hsv[1] <= 0.176f) continue
        hsv[0] = scarf.hue
        hsv[1] = (hsv[1] * scarf.saturation).coerceAtMost(1f)
        hsv[2] = (hsv[2] * scarf.brightness).coerceAtMost(1f)
        pixels[i] = Color.HSVToColor(alpha, hsv)
    }
    bitmap.setPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
}

private fun hatRes(hat: Outfit.Hat): Int? = when (hat) {
    Outfit.Hat.NONE -> null
    Outfit.Hat.FLOWER -> R.drawable.outfit_hat_flower
    Outfit.Hat.STRAW -> R.drawable.outfit_hat_straw
    Outfit.Hat.BEANIE -> R.drawable.outfit_hat_beanie
    Outfit.Hat.CHEF -> R.drawable.outfit_hat_chef
    Outfit.Hat.PARTY -> R.drawable.outfit_hat_party
    Outfit.Hat.BERET -> R.drawable.outfit_hat_beret
    Outfit.Hat.GRADUATION -> R.drawable.outfit_hat_grad
    Outfit.Hat.HALO -> R.drawable.outfit_hat_halo
}

private fun propRes(prop: Outfit.Prop): Int? = when (prop) {
    Outfit.Prop.NONE -> null
    Outfit.Prop.BALL -> R.drawable.outfit_prop_ball
    Outfit.Prop.PLANT -> R.drawable.outfit_prop_plant
    Outfit.Prop.BALLOON -> R.drawable.outfit_prop_balloon
    Outfit.Prop.BASKET -> R.drawable.outfit_prop_basket
}
