package app.fitbite.feature.profile

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import app.fitbite.core.domain.Battle
import app.fitbite.core.domain.Battle.Element
import app.fitbite.core.domain.Battle.Item
import app.fitbite.core.domain.Battle.Trait
import app.fitbite.core.mascot.R as MascotR
import app.fitbite.core.mascot.BattlePose
import app.fitbite.core.mascot.PixelSize
import app.fitbite.core.mascot.battleFrame
import app.fitbite.core.mascot.hasBattleArt
import app.fitbite.core.mascot.pixelSheet
import app.fitbite.core.model.Mascot
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * 對戰畫面的動畫：背景、角色、招式特效、大招特寫都畫在同一張畫布上。
 * 每一格只由「演到第幾毫秒」決定，和網頁版的 arena.js 用同一套算式，長度單位都是 dp。
 */

/** 每個屬性三種顏色：亮、主色、深。 */
internal class Tones(val light: Color, val main: Color, val deep: Color) {
    operator fun get(i: Int): Color = when (i) {
        0 -> light
        1 -> main
        else -> deep
    }
}

internal fun tones(element: Element): Tones = when (element) {
    Element.FIRE -> Fire
    Element.WATER -> Water
    Element.GRASS -> Grass
    Element.EARTH -> Earth
    Element.BOLT -> Bolt
}

private val Fire = Tones(Color(0xFFFFF0B8), Color(0xFFFF8A2A), Color(0xFFE5341F))
private val Water = Tones(Color(0xFFE6FBFF), Color(0xFF45B8FF), Color(0xFF1F5BFF))
private val Grass = Tones(Color(0xFFF2FFC9), Color(0xFF7EDB57), Color(0xFF1E9A55))
private val Earth = Tones(Color(0xFFFFEBC8), Color(0xFFE0A458), Color(0xFF8E5A2C))
private val Bolt = Tones(Color(0xFFFFFFFF), Color(0xFFFFE14D), Color(0xFF9A5BFF))
private val Plain = Tones(Color(0xFFFFFFFF), Color(0xFFFFE9A8), Color(0xFFFFB85C))
private val Night = Color(0xFF05040F)

/** 正在演的事。 */
internal sealed interface Act {
    /** 第幾毫秒打到、總共多久。 */
    val hit: Int
    val end: Int

    class Hit(val move: Battle.Move) : Act {
        override val hit = intArrayOf(320, 640, 380, 1750)[move.move]
        override val end = intArrayOf(1000, 1350, 1050, 2700)[move.move]
    }

    class Use(val used: Battle.Used) : Act {
        override val hit = 250
        override val end = 850
    }

    /** 換人：舊的退到畫面外，新的跳進來。 */
    class Change(val byMe: Boolean) : Act {
        override val hit = 300
        override val end = 700
    }

    /** 倒下；分出勝負時贏的那隻歡呼。 */
    data object Finish : Act {
        override val hit = 0
        override val end = 900
    }
}

/** 畫面上這一刻的樣子；[at] 是 [act] 演到第幾毫秒。 */
internal class ArenaScene(val state: Battle.State, val boss: Boolean, val act: Act?, val at: Float, val field: Element)

private const val CUT = 1000

/** 絕招特寫還在畫面上。 */
internal fun cuttingIn(act: Act?, at: Float): Boolean = act is Act.Hit && act.move.move == Battle.ULTIMATE && at < CUT + 120

/** 腳底在角色圖的多高。 */
private const val FOOT = 0.915f
private const val TAU = (2 * PI).toFloat()

private fun rnd(i: Int, k: Int = 0): Float {
    val v = sin(i * 12.9898 + k * 78.233) * 43758.5453
    return (v - floor(v)).toFloat()
}

private fun clamp(v: Float): Float = v.coerceIn(0f, 1f)
private fun mix(a: Float, b: Float, t: Float): Float = a + (b - a) * t
private fun ease(t: Float): Float = 1 - (1 - t).pow(3)
private fun hump(t: Float): Float = sin(t * PI).toFloat()

/** 演到第幾格：過了幾個時間點。 */
private fun step(ms: Float, vararg marks: Int): Int = marks.count { ms >= it }

internal class Spot(val x: Float, val foot: Float, val size: PixelSize, cell: Float) {
    val s = size.cells * cell
    val y = foot - s * 0.4f
    val at get() = Offset(x, y)
}

/** 兩隻面對面站在哪裡、多大，單位都是 dp；[cell] 是一格多大。 */
internal class ArenaSpots(val cell: Float, val me: Spot, val foe: Spot)

internal fun arenaSpots(w: Float, h: Float, boss: Boolean, density: Float): ArenaSpots {
    // 一格多大：場地要鋪滿、角色大約半個畫面寬，再對齊螢幕的實際像素。
    val c = (maxOf(minOf(w, h * 0.8f) / 128, w / 184, h * 0.42f / 72, h * 0.58f / 100) * density).roundToInt().coerceAtLeast(1) / density
    // 放不下就用小一號的圖；關主比平常大一號。
    val fits = PixelSize.BIG.cells * c <= minOf(w * 0.64f, h * 0.6f)
    val usual = if (fits) PixelSize.BIG else PixelSize.SMALL
    val boosted = if (fits) PixelSize.CUT else PixelSize.BIG
    // 頭上要留位置放體力和下一招；寬螢幕的標題在中間，可以放得比較高。
    val room = h * 0.79f - if (w < 600) 128 else 96
    val rival = listOf(PixelSize.CUT, PixelSize.BIG, PixelSize.SMALL).dropWhile { it != if (boss) boosted else usual }
        .firstOrNull { it.cells * c * 0.76f <= room } ?: PixelSize.SMALL
    val far = minOf(w * 0.25f, PixelSize.BIG.cells * c)
    return ArenaSpots(c, Spot(w / 2 - far, h * 0.86f, usual, c), Spot(w / 2 + far, h * 0.79f, rival, c))
}

private fun poly(x: Float, y: Float, r: Float, n: Int, turn: Float, rough: Float = 0f, seed: Int = 0) = List(n) { i ->
    val a = turn + i.toFloat() / n * TAU
    val q = r * (1 - rough * rnd(seed, i))
    Offset(x + q * cos(a), y + q * sin(a))
}

private fun starry(x: Float, y: Float, r: Float, n: Int, inner: Float, turn: Float) = List(n * 2) { i ->
    val a = turn + i / (n * 2f) * TAU
    val q = if (i % 2 == 1) r * inner else r
    Offset(x + q * cos(a), y + q * sin(a))
}

private val LeafShape = listOf(-1f to 0f, -0.45f to -0.42f, 0.25f to -0.4f, 1f to 0f, 0.25f to 0.4f, -0.45f to 0.42f)
private fun leaf(x: Float, y: Float, r: Float, a: Float) =
    LeafShape.map { (u, v) -> Offset(x + r * (u * cos(a) - v * sin(a)), y + r * (u * sin(a) + v * cos(a))) }

/** 基本圖形。 */
private class Pen(private val d: DrawScope) {
    /** 直接畫圖用。 */
    val on get() = d

    fun dot(x: Float, y: Float, r: Float, color: Color, alpha: Float) {
        if (r > 0 && alpha > 0) d.drawCircle(color, r, Offset(x, y), clamp(alpha))
    }

    fun glow(x: Float, y: Float, r: Float, color: Color, alpha: Float) {
        if (r <= 0 || alpha <= 0) return
        val at = Offset(x, y)
        d.drawCircle(Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), at, r), r, at, clamp(alpha))
    }

    fun ring(x: Float, y: Float, r: Float, width: Float, color: Color, alpha: Float, squash: Float = 1f) {
        if (r <= 0 || width <= 0 || alpha <= 0) return
        d.drawOval(color, Offset(x - r, y - r * squash), Size(r * 2, r * 2 * squash), clamp(alpha), Stroke(width))
    }

    fun shape(points: List<Offset>, color: Color, alpha: Float) {
        if (alpha > 0) d.drawPath(path(points, close = true), color, clamp(alpha))
    }

    fun line(points: List<Offset>, width: Float, color: Color, alpha: Float) {
        if (alpha <= 0 || width <= 0) return
        d.drawPath(path(points, close = false), color, clamp(alpha), Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    fun line(x1: Float, y1: Float, x2: Float, y2: Float, width: Float, color: Color, alpha: Float) {
        if (alpha > 0 && width > 0) d.drawLine(color, Offset(x1, y1), Offset(x2, y2), width, StrokeCap.Round, alpha = clamp(alpha))
    }
}

private fun path(points: List<Offset>, close: Boolean) = Path().apply {
    points.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
    if (close) close()
}

// ---- 招式特效。p 從 0 到 1 是飛過去，u 從 0 到 1 是打中之後，big 是絕招的倍數 ----

private fun Pen.effect(element: Element?, from: Spot, to: Spot, s: Float, p: Float, u: Float, big: Int) = when (element) {
    null -> thump(to, s, u)
    Element.FIRE -> fire(from, to, s, p, u, big)
    Element.WATER -> water(from, to, s, p, u, big)
    Element.GRASS -> grass(from, to, s, p, u, big)
    Element.EARTH -> earth(to, s, p, u, big)
    Element.BOLT -> bolt(from, to, s, p, u, big)
}

private fun Pen.thump(to: Spot, s: Float, u: Float) {
    if (u <= 0) return
    shape(starry(to.x, to.y, s * 0.62f * ease(u), 9, 0.45f, 0.2f), Plain.main, (1 - u) * 0.95f)
    shape(starry(to.x, to.y, s * 0.4f * ease(u), 9, 0.45f, 0.5f), Plain.light, 1 - u)
}

private fun Pen.fire(from: Spot, to: Spot, s: Float, p: Float, u: Float, big: Int) {
    val c = Fire
    if (p > 0 && u <= 0) for (i in 0 until 34 * big) {
        val q = p - i * 0.013f
        if (q < 0) continue
        val wave = sin(q * 9 + i) * s * 0.07f
        val x = mix(from.x, to.x, q) + wave
        val y = mix(from.y, to.y, q) - hump(q) * s * 0.35f + wave
        val k = 1 - i / (34f * big)
        glow(x, y, s * (0.1f + 0.2f * k), if (i < 3) c.light else if (i < 14) c.main else c.deep, 0.12f + 0.3f * k)
    }
    if (u > 0) {
        glow(to.x, to.y, s * (0.5f + ease(u) * 0.7f), c.deep, (1 - u) * 0.8f)
        for (i in 0 until 46 * big) {
            val a = rnd(i, 1) * TAU
            val far = s * (0.15f + 0.6f * rnd(i, 2)) * ease(u)
            val x = to.x + cos(a) * far
            val y = to.y + sin(a) * far * 0.7f - u * u * s * (0.3f + 0.7f * rnd(i, 3))
            glow(x, y, s * 0.2f * (1 - u) * (0.5f + rnd(i, 4)), c[if (i % 5 == 0) 0 else 1 + i % 2], (1 - u) * 0.6f)
        }
        ring(to.x, to.y, s * 0.85f * ease(u), s * 0.07f * (1 - u), c.light, 1 - u)
    }
}

private fun Pen.water(from: Spot, to: Spot, s: Float, p: Float, u: Float, big: Int) {
    val c = Water
    if (p > 0 && u <= 0) for (k in 0 until 2) for (i in 0 until 30 * big) {
        val q = p - i * 0.016f
        if (q < 0) continue
        val side = sin(q * 13 + k * PI.toFloat()) * s * 0.13f
        val x = mix(from.x, to.x, q) + side
        val y = mix(from.y, to.y, q) - hump(q) * s * 0.18f + side * 0.6f
        glow(x, y, s * 0.13f, c.deep, 0.5f)
        dot(x, y, s * 0.05f * (1 - i / (40f * big)), if (i % 4 != 0) c.main else c.light, 0.95f)
    }
    if (u > 0) {
        for (k in 0 until 3) {
            ring(
                to.x, to.y + s * 0.2f, s * (0.35f + k * 0.28f) * ease(clamp(u * 1.4f - k * 0.15f)),
                s * 0.055f * (1 - u), if (k > 0) c.main else c.light, 1 - u, 0.42f,
            )
        }
        for (i in 0 until 40 * big) {
            val a = -TAU / 4 + (rnd(i, 1) - 0.5f) * 2.4f
            val v = s * (0.7f + 1.1f * rnd(i, 2))
            val x = to.x + cos(a) * v * u
            val y = to.y + s * 0.15f + sin(a) * v * u + s * 1.7f * u * u
            dot(x, y, s * 0.055f * (1 - u * 0.6f) * (0.4f + rnd(i, 3)), c[i % 2], 1 - u * u)
        }
        glow(to.x, to.y, s * 0.8f, c.main, (1 - u) * 0.6f)
    }
}

private fun Pen.grass(from: Spot, to: Spot, s: Float, p: Float, u: Float, big: Int) {
    val c = Grass
    if (p > 0 && u <= 0) for (i in 0 until 16 * big) {
        val q = clamp(p * 1.25f - rnd(i, 1) * 0.25f)
        val a = q * 11 + i * 1.7f
        val x = mix(from.x, to.x, q) + cos(a) * s * 0.2f
        val y = mix(from.y, to.y, q) + sin(a) * s * 0.2f
        val dx = cos(a + 1) * s * 0.09f
        val dy = sin(a + 1) * s * 0.09f
        shape(leaf(x, y, s * 0.11f, a + 1), c[1 + i % 2], 0.95f)
        line(x - dx, y - dy, x + dx, y + dy, s * 0.01f, c.light, 0.9f)
    }
    if (u > 0) {
        for (k in 0 until 3 * big) {
            val w = clamp(u * 2.2f - k * 0.22f)
            if (w <= 0 || w >= 1) continue
            val a = -0.7f + k % 3 * 0.75f
            val r = s * 0.72f
            val cut = listOf(-1f to 0f, 0f to -0.09f, 1f to 0f, 0f to 0.09f).map { (x, y) ->
                Offset(to.x + r * (x * cos(a) - y * sin(a) * (1 - w)), to.y + r * (x * sin(a) + y * cos(a) * (1 - w)))
            }
            shape(cut, c.light, 1 - w * w)
        }
        for (i in 0 until 26 * big) {
            val a = rnd(i, 1) * TAU
            val far = s * (0.3f + 0.8f * rnd(i, 2)) * ease(u)
            val at = leaf(to.x + cos(a) * far, to.y + sin(a) * far + u * u * s * 0.4f, s * 0.09f * (1.2f - u), a + u * 7)
            shape(at, c[1 + i % 2], 1 - u * u)
        }
        glow(to.x, to.y, s * 0.8f, c.main, (1 - u) * 0.7f)
    }
}

private fun Pen.earth(to: Spot, s: Float, p: Float, u: Float, big: Int) {
    val c = Earth
    if (p > 0 && u <= 0) for (i in 0 until 5 * big) {
        val q = clamp((p - rnd(i, 1) * 0.35f) / 0.65f)
        if (q <= 0) continue
        val x = to.x + (rnd(i, 2) - 0.5f) * s * 0.9f
        val y = mix(to.y - s * 2.1f, to.y + s * 0.15f, q * q)
        val r = s * (0.13f + 0.12f * rnd(i, 3))
        shape(poly(x, y, r, 7, q * 4 + i, 0.3f, i), c.deep, 1f)
        shape(poly(x - r * 0.15f, y - r * 0.2f, r * 0.62f, 7, q * 4 + i, 0.3f, i), c.main, 1f)
    }
    if (u > 0) {
        val ground = to.y + s * 0.42f
        for (i in 0 until 9) {
            val h = s * (0.3f + 0.4f * rnd(i, 5)) * hump(clamp(u * 1.3f))
            val x = to.x - cos(i / 9f * PI.toFloat()) * s * 0.72f
            val rock = listOf(Offset(x - s * 0.09f, ground), Offset(x + (rnd(i, 6) - 0.5f) * s * 0.12f, ground - h), Offset(x + s * 0.09f, ground))
            shape(rock, c[1 + i % 2], 1 - u * u)
        }
        for (i in 0 until 30 * big) {
            val a = -PI.toFloat() * rnd(i, 1)
            val v = s * (0.6f + 1.2f * rnd(i, 2))
            val x = to.x + cos(a) * v * u
            val y = ground + sin(a) * v * u + s * 1.5f * u * u
            shape(poly(x, y, s * 0.06f * (0.5f + rnd(i, 3)), 5, u * 8 + i, 0.3f, i), c[i % 3], 1 - u * u)
        }
        ring(to.x, ground, s * 1.05f * ease(u), s * 0.12f * (1 - u), c.light, (1 - u) * 0.8f, 0.3f)
    }
}

private fun Pen.bolt(from: Spot, to: Spot, s: Float, p: Float, u: Float, big: Int) {
    val c = Bolt
    if (p > 0 && u <= 0) {
        ring(from.x, from.y, s * 0.7f * (1 - p), s * 0.035f, c.main, p)
        for (i in 0 until 14 * big) {
            val a = rnd(i, 1) * TAU
            val far = s * 0.75f * (1 - clamp(p * 1.3f - rnd(i, 2) * 0.3f))
            line(
                from.x + cos(a) * far, from.y + sin(a) * far, from.x + cos(a) * far * 0.75f, from.y + sin(a) * far * 0.75f,
                s * 0.025f, c[i % 3], 0.9f,
            )
        }
    }
    if (u > 0) {
        val frame = (u * 9).toInt()
        if (u < 0.6f) for (k in 0 until 2 * big) {
            val top = to.x + (rnd(k, frame) - 0.5f) * s * if (k > 0) 1.9f else 0.5f
            val foot = to.x + if (k > 0) (rnd(k, 9) - 0.5f) * s * 0.6f else 0f
            val zigzag = List(10) { i ->
                val shake = if (i in 1..8) (rnd(i + k * 10, frame + 3) - 0.5f) * s * 0.34f else 0f
                Offset(mix(top, foot, i / 9f) + shake, mix(to.y - s * 2.6f, to.y + s * 0.35f, i / 9f))
            }
            line(zigzag, s * 0.15f / sqrt(big.toFloat()), c.deep, 0.5f * (1 - u))
            line(zigzag, s * 0.06f / big, c.main, 0.8f * (1 - u))
            line(zigzag, s * 0.025f / big, c.light, 1f)
        }
        for (i in 0 until 22 * big) {
            val a = rnd(i, 1) * TAU
            val near = s * (0.2f + 0.6f * rnd(i, 2)) * ease(u)
            val bend = a + (rnd(i, 4) - 0.5f) * 1.2f
            val x = to.x + cos(a) * near
            val y = to.y + sin(a) * near
            val spark = listOf(
                Offset(x, y), Offset(x + cos(bend) * s * 0.13f, y + sin(bend) * s * 0.13f), Offset(x + cos(a) * s * 0.24f, y + sin(a) * s * 0.24f),
            )
            line(spark, s * 0.025f, c[i % 3], 1 - u)
        }
        glow(to.x, to.y, s * 0.95f, c.deep, (1 - u) * 0.8f)
        ring(to.x, to.y + s * 0.35f, s * 0.9f * ease(u), s * 0.05f * (1 - u), c.main, 1 - u, 0.35f)
    }
}

/** 輔助技能與道具：在自己身上亮起來。[heal] 冒十字，其他冒星星。 */
private fun Pen.aura(c: Tones, heal: Boolean, at: Spot, u: Float) {
    if (u <= 0 || u >= 1) return
    val s = at.s
    glow(at.x, at.y, s * 0.9f, c.main, hump(u) * 0.7f)
    for (k in 0 until 2) {
        ring(at.x, at.y + s * 0.42f - s * 0.9f * clamp(u * 1.3f - k * 0.25f), s * 0.55f, s * 0.035f, c[k], hump(u), 0.3f)
    }
    for (i in 0 until 20) {
        val x = at.x + (rnd(i, 1) - 0.5f) * s * 1.1f
        val y = at.y + s * 0.45f - s * (0.5f + rnd(i, 2)) * u
        val r = s * 0.06f * (0.5f + rnd(i, 3))
        val a = hump(clamp(u * 1.2f - rnd(i, 4) * 0.2f))
        if (heal) {
            line(x - r, y, x + r, y, r * 0.6f, c.light, a)
            line(x, y - r, x, y + r, r * 0.6f, c.light, a)
        } else {
            shape(starry(x, y, r, 4, 0.35f, 0f), c[i % 2], a)
        }
    }
}

private fun tonesOf(trait: Trait) = when (trait) {
    Trait.HEAL -> Grass
    Trait.FOCUS -> Fire
    Trait.GUARD -> Water
    Trait.NUMB -> Bolt
}

private fun tonesOf(item: Item) = when (item) {
    Item.ORANGE -> Grass
    Item.CHILI -> Fire
    Item.BUBBLE -> Water
    Item.TEA -> Bolt
}

// ---- 場地 ----

/** 一個場地：地景、雲、圓台的面／亮邊／側面／影子，和飄在空中的東西；[rise] 是往上飄。 */
private class Field(val land: Int, val cloud: Int, val pad: List<Color>, val bits: List<Color>, val rise: Boolean)

private fun fieldOf(element: Element) = when (element) {
    Element.GRASS -> GrassField
    Element.FIRE -> FireField
    Element.WATER -> WaterField
    Element.EARTH -> EarthField
    Element.BOLT -> BoltField
}

/** 這個屬性的場地要先讀的圖。 */
internal fun fieldImages(element: Element): List<Int> = fieldOf(element).let { listOf(it.land, it.cloud) }

private fun colors(vararg rgb: Long) = rgb.map { Color(0xFF000000 or it) }

private val GrassField = Field(
    MascotR.drawable.field_grass, MascotR.drawable.field_grass_cloud,
    colors(0xA8E878, 0xD4FA9C, 0x5C9C44, 0x3E7A34), colors(0xFFFFFF, 0xD4FA9C, 0xFFB8D0), rise = false,
)
private val FireField = Field(
    MascotR.drawable.field_fire, MascotR.drawable.field_fire_cloud,
    colors(0x8C5450, 0xC07C68, 0x4A2230, 0x2A1020), colors(0xFFD24A, 0xFF8A2A, 0xFF5A24), rise = true,
)
private val WaterField = Field(
    MascotR.drawable.field_water, MascotR.drawable.field_water_cloud,
    colors(0xFFF0C4, 0xFFFFFF, 0xD0AC70, 0xA88450), colors(0xFFFFFF, 0xC4F2F8, 0x8CE0F0), rise = true,
)
private val EarthField = Field(
    MascotR.drawable.field_earth, MascotR.drawable.field_earth_cloud,
    colors(0xF0C080, 0xFFE0A8, 0xAC7440, 0x7C4C2C), colors(0xFFE8B8, 0xF0C080, 0xC88C50), rise = false,
)
private val BoltField = Field(
    MascotR.drawable.field_bolt, MascotR.drawable.field_bolt_cloud,
    colors(0x7460B8, 0xA890E8, 0x32265E, 0x1A1238), colors(0xFFF6B0, 0xFFD83D, 0xC8A0FF), rise = true,
)

/** 地景圖多寬、地平線在第幾列。 */
private const val LAND = 200
private const val HORIZON = 80

/** 畫面晃動時邊緣多留幾格。 */
private const val MARGIN = 8

/** 一列一列疊出來的圓台，[c] 是一格多大。 */
private fun DrawScope.platform(at: Spot, c: Float, tones: List<Color>) {
    val cx = (at.x / c).roundToInt()
    val cy = (at.foot / c).roundToInt()
    val rx = (at.s * 0.44f / c).roundToInt()
    val ry = (at.s * 0.1f / c).roundToInt()
    fun oval(down: Int, grow: Int, color: Color) {
        for (y in -ry - grow..ry + grow) {
            val half = ((rx + grow) * sqrt(maxOf(0f, 1 - (y / (ry + grow + 0.5f)).pow(2)))).roundToInt()
            drawRect(color, Offset((cx - half) * c, (cy + y + down) * c), Size(half * 2 * c, c))
        }
    }
    val (face, light, side, dark) = tones
    oval(5, 1, dark)
    for (d in 4 downTo 1) oval(d, 0, side)
    oval(0, 0, light)
    oval(1, -1, face)
}

private val Bayer = listOf(listOf(0, 8, 2, 10), listOf(12, 4, 14, 6), listOf(3, 11, 1, 9), listOf(15, 7, 13, 5)).map { row -> row.map { it / 16f }.toFloatArray() }

/**
 * 像素特效用的小畫布，一格一點，放大時不平滑。
 * 畫面要等這一輪畫完才真的送出去，所以同一輪和前幾輪用過的不能馬上重用，輪流拿。
 */
private class PixelLayers {
    private val ring = arrayOfNulls<Bitmap>(RING)
    private var turn = 0
    private val scope = CanvasDrawScope()
    private var px = IntArray(0)

    private fun next(cols: Int, rows: Int): Bitmap {
        turn = (turn + 1) % RING
        val old = ring[turn]
        if (old != null && old.width == cols && old.height == rows) return old
        return Bitmap.createBitmap(cols, rows, Bitmap.Config.ARGB_8888).also { ring[turn] = it }
    }

    private fun buffer(size: Int): IntArray {
        if (px.size != size) px = IntArray(size)
        return px
    }

    /** 用平常的單位畫；[soft] 時透明度收成三階，中間用網點過渡，邊緣才會是一格一格的。 */
    fun DrawScope.paint(w: Float, h: Float, c: Float, soft: Boolean, draw: DrawScope.() -> Unit) {
        val bitmap = next(ceil(w / c).toInt() + MARGIN * 2, ceil(h / c).toInt() + MARGIN * 2)
        bitmap.eraseColor(0)
        scope.draw(Density(1f), LayoutDirection.Ltr, Canvas(bitmap.asImageBitmap()), Size(bitmap.width.toFloat(), bitmap.height.toFloat())) {
            withTransform({
                translate(MARGIN.toFloat(), MARGIN.toFloat())
                scale(1 / c, 1 / c, Offset.Zero)
            }) { draw() }
        }
        if (!soft) return blow(bitmap, c)
        val all = buffer(bitmap.width * bitmap.height)
        bitmap.getPixels(all, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        for (i in all.indices) {
            val alpha = all[i] ushr 24
            if (alpha == 0) continue
            val level = (alpha / 255f * 2 + Bayer[i / bitmap.width % 4][i % bitmap.width % 4]).toInt()
            all[i] = (all[i] and 0xFFFFFF) or (minOf(255, level * 128) shl 24)
        }
        bitmap.setPixels(all, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        blow(bitmap, c)
    }

    /** 直接一格一格填色。 */
    fun DrawScope.plot(w: Float, h: Float, c: Float, fill: (IntArray, cols: Int, rows: Int) -> Unit) {
        val bitmap = next(ceil(w / c).toInt() + MARGIN * 2, ceil(h / c).toInt() + MARGIN * 2)
        val all = buffer(bitmap.width * bitmap.height)
        all.fill(0)
        fill(all, bitmap.width, bitmap.height)
        bitmap.setPixels(all, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        blow(bitmap, c)
    }

    private fun DrawScope.blow(bitmap: Bitmap, c: Float) = pixelImage(bitmap.asImageBitmap(), -MARGIN * c, -MARGIN * c, c)

    private companion object {
        const val RING = 32
    }
}

/** 一格放大成 [c]，不平滑。 */
private fun DrawScope.pixelImage(image: ImageBitmap, left: Float, top: Float, c: Float) = withTransform({
    translate(left, top)
    scale(c, c, Offset.Zero)
}) { drawImage(image, dstSize = IntSize(image.width, image.height), filterQuality = FilterQuality.None) }

/** [images] 是讀好的圖；[style] 是跳出來的大字用的字型。 */
internal class ArenaPainter(private val images: Map<Int, ImageBitmap>, private val measurer: TextMeasurer, private val style: TextStyle) {

    private val layers = PixelLayers()

    /** 像素場地：天空、地景、慢慢飄的雲、兩個圓台和空中的小點。 */
    private fun DrawScope.ground(w: Float, h: Float, c: Float, ms: Float, field: Field, spots: List<Spot>) {
        val left = floor((w / c - LAND) / 2)
        val top = (h * 0.42f / c).roundToInt() - HORIZON.toFloat()
        images[field.land]?.let { land ->
            // 天空不夠高時，最上面一列往上補滿。
            if (top > -MARGIN) {
                withTransform({
                    translate(left * c, -MARGIN * c)
                    scale(c, c, Offset.Zero)
                }) {
                    val rows = (top + MARGIN).toInt() + 1
                    drawImage(land, srcSize = IntSize(LAND, 1), dstSize = IntSize(LAND, rows), filterQuality = FilterQuality.None)
                }
            }
            pixelImage(land, left * c, top * c, c)
        }
        images[field.cloud]?.let { cloud ->
            val x = (left - floor(ms / 260) % LAND) % LAND
            for (k in 0..2) pixelImage(cloud, (x + k * LAND) * c, (top + 6) * c, c)
        }
        spots.forEach { platform(it, c, field.pad) }
        val cols = w / c
        val rows = h / c
        for (i in 0 until 18) {
            val t = (rnd(i, 1) + ms / (6000 + 5000 * rnd(i, 2))) % 1
            val x = (cols * rnd(i, 3) + sin(ms / 900 + i) * 3).roundToInt()
            val y = (rows * if (field.rise) 1 - t * 0.75f else 0.25f + t * 0.75f).roundToInt()
            drawRect(field.bits[i % 3], Offset(x * c, y * c), Size(if (i % 4 == 0) c * 2 else c, c))
        }
    }

    private fun DrawScope.pixels(w: Float, h: Float, c: Float, soft: Boolean = true, draw: Pen.() -> Unit) =
        with(layers) { paint(w, h, c, soft) { Pen(this).draw() } }

    /** 畫一格。[ms] 是一直往前走的時間，[calm] 是使用者關掉動態效果。 */
    fun DrawScope.arena(scene: ArenaScene, ms: Float, calm: Boolean) = scale(density, density, Offset.Zero) {
        val w = size.width / density
        val h = size.height / density
        val act = scene.act
        val at = scene.at
        val state = scene.state
        val spots = arenaSpots(w, h, scene.boss, density)
        val c = spots.cell
        val mySpot = spots.me
        val foeSpot = spots.foe
        val move = (act as? Act.Hit)?.move
        val attack = move != null && !(move.move == Battle.HELP && move.damage == 0 && !move.blocked)
        val ult = move?.move == Battle.ULTIMATE
        val after = if (act == null) 0f else at - act.hit
        val landed = attack && after >= 0

        var dx = 0f
        var dy = 0f
        if (landed && move != null && !calm) {
            val power = floatArrayOf(5f, 9f, 4f, 22f)[move.move] * (if (move.crit) 1.6f else 1f) * maxOf(0f, 1 - after / 420)
            val k = (at / 30).toInt()
            dx = (rnd(k, 1) - 0.5f) * power * 2
            dy = (rnd(k, 2) - 0.5f) * power * 2
        }
        translate(dx, dy) {
            ground(w, h, c, if (calm) 0f else ms, fieldOf(scene.field), listOf(foeSpot, mySpot))
            fighter(scene, false, foeSpot, mySpot, move, attack, after, ms, calm, w, h, c)
            fighter(scene, true, mySpot, foeSpot, move, attack, after, ms, calm, w, h, c)
            if (move != null) {
                val from = if (move.byMe) mySpot else foeSpot
                val to = if (move.byMe) foeSpot else mySpot
                strike(state, move, act, attack, from, to, at, after, w, h, c, calm)
                if (after >= 0) number(move, from, to, after)
            }
            if (act is Act.Use) {
                val item = act.used.item
                pixels(w, h, c) { aura(tonesOf(item), item == Item.ORANGE, mySpot, clamp(at / 800)) }
                if (after >= 0 && act.used.heal > 0) popup("+${act.used.heal}", mySpot, HealGreen, 30f, after)
            }
        }
        if (ult && move != null && at < CUT + 120 && !calm) cutIn(w, h, c, at, if (move.byMe) state.me.pet else state.foe.pet, move)
    }

    /** 一隻：姿勢、位移、受傷閃白、身上的狀態。 */
    private fun DrawScope.fighter(
        scene: ArenaScene, mine: Boolean, p: Spot, other: Spot, move: Battle.Move?, attack: Boolean, after: Float, ms: Float, calm: Boolean,
        w: Float, h: Float, c: Float,
    ) {
        val f = if (mine) scene.state.me else scene.state.foe
        val act = scene.act
        val at = scene.at
        val toward = if (mine) 1 else -1
        val drawn = hasBattleArt(f.pet)
        val element = Battle.fighter(f.pet).element
        var pose = BattlePose.IDLE
        var n = 0
        var dx = 0f
        var dy = 0f
        var tilt = 0f
        var fade = 1f
        var white = 0f
        var sy = if (calm) 1f else 1 + 0.018f * sin(ms / 420 + if (mine) 0 else 2)
        if (move != null && act != null && move.byMe == mine) {
            val ult = move.move == Battle.ULTIMATE
            if (move.move == Battle.BASIC || (move.move == Battle.HELP && attack)) {
                // 往後縮、撲過去、彈回來。
                val q = when {
                    at < 140 -> -0.12f * (at / 140)
                    at < act.hit -> mix(-0.12f, 0.72f, ((at - 140) / (act.hit - 140)).pow(2))
                    else -> 0.72f * (1 - ease(clamp(after / 380)))
                }
                dx = (other.x - p.x) * q
                dy = (other.foot - p.foot) * q - maxOf(0f, q) * p.s * 0.12f
                if (if (drawn) after < 380 else at > 90 && after < 260) pose = BattlePose.ATTACK
                n = step(at, 140, act.hit - 40, act.hit + 180)
            } else if (after < 420 && (!ult || at > CUT)) {
                pose = if (move.move == Battle.HELP) BattlePose.HELP else BattlePose.CAST
                n = when {
                    ult -> step(at, CUT + 130, CUT + 300, act.hit + 330)
                    move.move == Battle.HELP -> step(at, 500) * 3
                    else -> step(at, 100, 230, act.hit + 260)
                }
                val q = clamp((at - if (ult) CUT else 0) / 260)
                dy = -hump(q) * p.s * 0.14f
                sy *= 1 + 0.06f * sin(q * TAU)
                pixels(w, h, c) { glow(p.x, p.y, p.s * 0.75f, tones(element).main, 0.6f * q * clamp(1 - after / 420)) }
            }
        }
        if (attack && after >= 0 && move != null && move.byMe != mine && move.damage > 0) {
            val q = clamp(after / 450)
            dx -= toward * p.s * 0.16f * hump(q) * if (move.move == Battle.ULTIMATE) 1.6f else 1f
            if (!calm) dx += sin(at / 16) * p.s * 0.03f * (1 - q)
            // 圖裡已經往後倒的，轉少一點。
            tilt = -toward * 0.13f * hump(q) * if (drawn) 0.4f else 1f
            white = if (after < 90) 0.9f else if (after < 260 && (after / 45).toInt() % 2 == 1) 0.6f else 0f
            if (after < if (drawn) 700 else 520) pose = BattlePose.HURT
            n = step(after, 70, 240, 440)
        }
        val over = scene.state.won != null
        if (f.hp <= 0 && act == Act.Finish) {
            val q = clamp(at / 600)
            pose = BattlePose.DOWN
            n = step(at, 170, 360, 560)
            if (!drawn) dy = -hump(q) * p.s * 0.1f
            fade = 1 - (if (drawn) 0.15f else 0.35f) * q
        } else if (f.hp <= 0 && act !is Act.Hit) {
            pose = BattlePose.DOWN
            n = 3
            fade = if (drawn) 0.85f else 0.65f
        } else if (over && f.hp > 0 && (act == null || act == Act.Finish)) {
            pose = BattlePose.WIN
            if (!calm) dy = -abs(sin(ms / 210)) * p.s * 0.1f
        }
        if (act is Act.Change && act.byMe == mine) {
            val q = if (at < act.hit) (at / act.hit).pow(2) else 1 - ease(clamp(after / 360))
            dx = -toward * w * 0.55f * q
            if (at >= act.hit && !calm) dy = -hump(clamp(after / 360)) * p.s * 0.22f
        }
        if (f.focus > 0 && !calm) pixels(w, h, c) {
            for (i in 0 until 10) {
                val q = (rnd(i, 1) + ms / 900) % 1
                dot(p.x + dx + (rnd(i, 2) - 0.5f) * p.s * 0.8f, p.foot + dy - q * p.s * 0.95f, p.s * 0.06f * (1 - q), Fire[1 + i % 2], 1f)
            }
        }
        // 和場地畫在同樣大小的格子上，移動也是一格一格的。
        pixels(w, h, c, soft = false) {
            on.withTransform({
                translate(((p.x + dx) / c).roundToInt() * c, ((p.foot + dy) / c).roundToInt() * c)
                rotate(tilt * 360 / TAU, Offset.Zero)
                // 圖都朝左，我方翻過來朝右。
                scale(if (mine) -1f else 1f, 1f, Offset.Zero)
                scale(2 - sy, sy, Offset.Zero)
            }) {
                stamp(f.pet, battleFrame(f.pet, pose, n), p.size, -p.s / 2, -(p.s * FOOT / c).roundToInt() * c, c, fade, white)
            }
        }
        val x = p.x + dx
        val y = p.y + dy
        if (f.guard || f.bubble) pixels(w, h, c) {
            val tones = if (f.bubble) Water else Earth
            val r = p.s * 0.52f
            val pulse = 0.65f + if (calm) 0f else 0.25f * sin(ms / 300)
            if (f.bubble) {
                dot(x, y, r, tones.main, 0.16f)
                ring(x, y, r, 2.5f, tones.light, pulse)
            } else {
                val hex = poly(x, y, r, 6, TAU / 12)
                shape(hex, tones.main, 0.16f)
                line(hex + hex.first(), 2.5f, tones.light, pulse)
            }
        }
        if (f.numb > 0) pixels(w, h, c) {
            for (i in 0 until 4) {
                val k = (ms / 130).toInt() % 1000 + i * 7
                if (!calm && rnd(k, 3) < 0.45f) continue
                val sx = x + (rnd(k, 1) - 0.5f) * p.s * 0.8f
                val st = y + (rnd(k, 2) - 0.5f) * p.s * 0.8f
                val spark = listOf(
                    Offset(sx, st), Offset(sx + p.s * 0.05f, st + p.s * 0.05f), Offset(sx, st + p.s * 0.08f), Offset(sx + p.s * 0.06f, st + p.s * 0.14f),
                )
                line(spark, 2.5f, Bolt.main, 0.95f)
            }
        }
    }

    /** 蓋上一張像素圖；[white] 是受傷時閃白的程度。 */
    private fun DrawScope.stamp(pet: Mascot, frame: Int, size: PixelSize, left: Float, top: Float, c: Float, alpha: Float, white: Float = 0f) {
        val sheet = images[pixelSheet(pet)] ?: return
        val from = IntOffset(frame * size.cells, size.top)
        val whole = IntSize(size.cells, size.cells)
        withTransform({
            translate(left, top)
            scale(c, c, Offset.Zero)
        }) {
            drawImage(sheet, from, whole, dstSize = whole, alpha = alpha, filterQuality = FilterQuality.None)
            if (white > 0) {
                drawImage(sheet, from, whole, dstSize = whole, alpha = white, colorFilter = ColorFilter.tint(Color.White), filterQuality = FilterQuality.None)
            }
        }
    }

    private fun DrawScope.strike(
        state: Battle.State, move: Battle.Move, act: Act, attack: Boolean, from: Spot, to: Spot, at: Float, after: Float,
        w: Float, h: Float, c: Float, calm: Boolean,
    ) {
        val f = Battle.fighter(if (move.byMe) state.me.pet else state.foe.pet)
        val ult = move.move == Battle.ULTIMATE
        val start = if (ult) CUT + 200 else 160
        val u = clamp(after / (act.end - act.hit))
        val whole = Size(w + 80, h + 80)
        if (attack) {
            val element = f.element.takeIf { move.move == Battle.ELEMENTAL || ult }
            if (ult && !calm) drawRect(Night, Offset(-40f, -40f), whole, 0.5f * clamp((at - CUT) / 200) * clamp(1 - after / 500))
            pixels(w, h, c) {
                effect(element, from, to, to.s * if (move.ult == Battle.Ult.FINAL) 2.3f else if (ult) 1.7f else 1f, clamp((at - start) / (act.hit - start)), u, if (ult) 2 else 1)
                if (after >= 0 && move.match > 1) for (i in 0 until 16) {
                    val a = i / 16f * TAU
                    val r = to.s * (0.5f + 0.7f * ease(u))
                    line(to.x + cos(a) * r, to.y + sin(a) * r, to.x + cos(a) * r * 1.25f, to.y + sin(a) * r * 1.25f, 3f, Color.White, 1 - u)
                }
            }
            if (after >= 0 && after < 130 && !calm) {
                val flash = if (ult) 0.85f else if (move.move == Battle.ELEMENTAL) 0.35f else 0.15f
                drawRect(Color.White, Offset(-40f, -40f), whole, flash * (1 - after / 130))
            }
        }
        if (move.move == Battle.HELP) pixels(w, h, c) { aura(tonesOf(f.trait), f.trait == Trait.HEAL, from, clamp((at - 120) / (act.end - 320))) }
    }

    /** 跳出來的數字：傷害、回復、擋下。 */
    private fun DrawScope.number(move: Battle.Move, from: Spot, to: Spot, after: Float) {
        val ult = move.move == Battle.ULTIMATE
        if (move.heal > 0) popup("+${move.heal}", from, HealGreen, 30f, after)
        if (move.blocked) {
            popup("擋下了", to, Color(0xFF9BE3FF), 26f, after)
        } else if (move.damage > 0) {
            popup("${move.damage}", to, if (move.crit) Gold else Color.White, if (ult) 52f else if (move.crit) 42f else 34f, after)
            val words = if (move.crit) "會心一擊" else if (move.match > 1) "效果絕佳" else if (move.match < 1) "效果不好" else return
            popup(words, to, if (move.match < 1 && !move.crit) Color(0xFFB9B4D0) else Gold, 19f, after, up = if (ult) 44f else 34f)
        }
    }

    private fun DrawScope.popup(words: String, p: Spot, color: Color, size: Float, after: Float, up: Float = 0f) {
        val q = clamp(after / 680)
        val pop = if (q < 0.18f) mix(0.4f, 1.25f, q / 0.18f) else if (q < 0.3f) mix(1.25f, 1f, (q - 0.18f) / 0.12f) else 1f
        text(words, p.x, p.y - p.s * (0.16f * ease(q) - 0.02f) - up, size, color, if (q < 0.75f) 1f else 1 - (q - 0.75f) / 0.25f, pop)
    }

    private fun DrawScope.text(words: String, x: Float, y: Float, size: Float, color: Color, alpha: Float, pop: Float = 1f) {
        if (alpha <= 0) return
        // 畫布已經放大成 dp，字就用 1 倍密度量。
        // 像素字用 6 的倍數才不會糊。
        val px = maxOf(6, (size / 6).roundToInt() * 6).sp
        val layout = measurer.measure(words, style.copy(fontSize = px, lineHeight = px), softWrap = false, density = Density(1f))
        withTransform({
            translate(x, y)
            scale(pop, pop, Offset.Zero)
        }) {
            val at = Offset(-layout.size.width / 2f, -layout.size.height / 2f)
            drawText(layout, Color(0xFF120D26), at, clamp(alpha), drawStyle = Stroke(size * 0.22f, join = StrokeJoin.Round))
            // 上一行的描邊會留在同一份排版裡，要明講填滿。
            drawText(layout, color, at, clamp(alpha), drawStyle = Fill)
        }
    }

    /** 絕招特寫：階梯狀的斜色帶、速度線、角色滑進來。 */
    private fun DrawScope.cutIn(w: Float, h: Float, c: Float, at: Float, pet: Mascot, move: Battle.Move) {
        val mine = move.byMe
        // 必殺技是金色的。
        val tones = if (move.ult == Battle.Ult.FINAL) FinalTones else tones(Battle.fighter(pet).element)
        val open = ease(clamp(at / 180)) * (1 - clamp((at - 900) / 200).pow(2))
        if (open <= 0) return
        drawRect(Night, Offset.Zero, Size(w, h), 0.72f * open)
        val dir = if (mine) 1 else -1
        val mid = h * 0.48f
        val tall = h * 0.25f * open
        val lean = h * 0.09f * dir
        with(layers) {
            plot(w, h, c) { px, cols, rows ->
                val light = tones.light.toArgb()
                val main = tones.main.toArgb()
                val deep = tones.deep.toArgb()
                fun put(x: Int, y: Int, color: Int) {
                    if (x in 0 until cols && y in 0 until rows) px[y * cols + x] = color
                }
                for (x in 0 until cols) {
                    val t = (x - MARGIN).toFloat() / (cols - MARGIN * 2)
                    val top = ((mid - tall + lean * (1 - 2 * t)) / c).roundToInt() + MARGIN
                    val long = (tall * 2 / c).roundToInt()
                    val shade = if (mine) t else 1 - t
                    for (y in -2 until long + 2) {
                        val edge = y < 0 || y >= long
                        // 深色到亮色用網點過渡。
                        put(x, top + y, if (edge) light else if (shade > 0.25f + 0.6f * Bayer[y % 4][x % 4]) main else deep)
                    }
                }
                // 速度線只畫在色帶上。
                for (i in 0 until 22) {
                    val y = ((mid - tall * 1.3f + rnd(i, 1) * tall * 2.6f) / c).roundToInt() + MARGIN
                    val run = ((rnd(i, 2) + at / 260 * (0.6f + rnd(i, 3))) % 1.6f - 0.3f) * cols
                    val x = (if (mine) cols - run else run).roundToInt()
                    for (dy in 0..if (i % 3 == 0) 1 else 0) for (dx in 0 until (cols * (0.12f + 0.25f * rnd(i, 4))).roundToInt()) {
                        if (x + dx in 0 until cols && y + dy in 0 until rows && px[(y + dy) * cols + x + dx] != 0) put(x + dx, y + dy, light)
                    }
                }
            }
        }
        val s = PixelSize.CUT.cells * c
        val slide = when {
            at < 220 -> mix(0.9f, 0f, ease(at / 220))
            at < 820 -> -0.05f * ((at - 220) / 600)
            else -> -0.05f - 1.2f * ((at - 820) / 200).pow(2)
        }
        withTransform({
            translate(((w * (if (mine) 0.27f else 0.73f) - dir * slide * w) / c).roundToInt() * c, ((mid + s * 0.1f) / c).roundToInt() * c)
            scale(-dir.toFloat(), 1f, Offset.Zero)
        }) { stamp(pet, battleFrame(pet, BattlePose.CAST, if (at < 320) 1 else 2), PixelSize.CUT, -s / 2, -s / 2, c, 1f) }
        val q = ease(clamp((at - 120) / 200))
        val name = move.name
        val x = w * (if (mine) 0.68f else 0.32f) + dir * (1 - q) * w * 0.6f
        text(name, x, mid + tall * 0.3f, minOf(w * 0.44f / name.length * 1.12f, 46f), Color.White, q)
    }
}

private val FinalTones = Tones(Color.White, Color(0xFFFFC81E), Color(0xFFD86A00))
internal val Gold = Color(0xFFFFD83D)
private val HealGreen = Color(0xFF8DF08A)
