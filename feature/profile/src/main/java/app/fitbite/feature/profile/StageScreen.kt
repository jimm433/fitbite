package app.fitbite.feature.profile

import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fitbite.core.data.MascotPreference
import app.fitbite.core.data.MascotRepository
import app.fitbite.core.data.RewardStore
import app.fitbite.core.domain.Battle
import app.fitbite.core.domain.Rewards
import app.fitbite.core.mascot.BattlePose
import app.fitbite.core.mascot.PixelSize
import app.fitbite.core.mascot.R
import app.fitbite.core.mascot.battleFrame
import app.fitbite.core.mascot.pixelSheet
import app.fitbite.core.model.Mascot
import kotlin.math.roundToInt

/** 第幾關的名字，例如「青青草原 1-3」。 */
internal fun stageName(stage: Int): String {
    val (world, at, hard) = Battle.placeOf(stage)
    return "${if (hard) "困難" else Battle.WORLDS[world].nameZh} ${world + 1}-${at + 1}"
}

/** 十關在地圖上的位置（百分比），從左下繞到上面的關主。和網頁版的 ROAD 一致。 */
private val ROAD = listOf(14 to 92, 40 to 90, 66 to 92, 88 to 76, 62 to 70, 34 to 72, 12 to 56, 36 to 48, 66 to 50, 50 to 28)
internal val Far = Color(0xFF7D6FA6)

/** 闖關地圖。[at] 是一開始停在第幾關，0 是還沒過的那一關。 */
@Composable
fun StagesRoute(at: Int, onBack: () -> Unit, onFight: (Int) -> Unit) {
    val context = LocalContext.current
    val store = remember { RewardStore.getInstance(context) }
    val state by store.state.collectAsStateWithLifecycle()
    val preference by remember { MascotRepository.getInstance(context).preference }
        .collectAsStateWithLifecycle<MascotPreference?>(initialValue = null)
    DarkBars()
    val me = state.fighterOr((preference ?: return).mascot)
    WithCoats { StagesScreen(state, me, at, onBack, onFight) }
}

@Composable
fun StagesScreen(state: Rewards.State, me: Mascot, at: Int = 0, onBack: () -> Unit = {}, onFight: (Int) -> Unit = {}) {
    val now = minOf(state.stage + 1, Battle.LAST_STAGE)
    var pick by rememberSaveable { mutableIntStateOf(if (at > 0) at else now) }
    val page = (pick - 1) / Battle.PER_WORLD
    val first = page * Battle.PER_WORLD + 1
    val place = Battle.placeOf(pick)
    val world = Battle.WORLDS[place.world]
    val shut = first > now

    // 換世界時停在那裡能打的最後一關。
    fun turn(by: Int) {
        val start = first + by * Battle.PER_WORLD
        pick = now.coerceIn(start, start + Battle.PER_WORLD - 1)
    }
    val field = fieldImages(world.element).first()
    val coats = LocalCoats.current
    val images = rememberPixels(
        remember(me, page, coats) { (1..Battle.PER_WORLD).map { pixelSheet(Battle.stageFoe(page * Battle.PER_WORLD + it).pet) }.toSet() + pixelSheet(me, coats) + field + R.drawable.battle_icons },
    )
    CompositionLocalProvider(LocalContentColor provides Color.White, LocalTextStyle provides Normal, LocalPixels provides images) {
        BoxWithConstraints(Modifier.fillMaxSize().background(ArenaBackground)) {
            val short = maxHeight < 640.dp
            Column {
                Box(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                    FieldArt(field, Modifier.fillMaxSize(), top = 0.3f)
                    Canvas(Modifier.fillMaxSize()) {
                        drawRect(Brush.verticalGradient(listOf(ArenaBackground.copy(alpha = 0.9f), Color.Transparent), endY = 130.dp.toPx()))
                        drawRect(Brush.verticalGradient(listOf(Color.Transparent, ArenaBackground), startY = size.height - 40.dp.toPx()))
                        if (shut) drawRect(ArenaBackground, alpha = 0.65f)
                    }
                    BoxWithConstraints(
                        Modifier.align(Alignment.TopCenter).widthIn(max = 560.dp).fillMaxSize()
                            .padding(top = if (short) 64.dp else 72.dp, bottom = if (short) 20.dp else 26.dp),
                    ) {
                        val w = maxWidth
                        val h = maxHeight
                        fun spot(x: Float, y: Float) = Modifier.offset(w * (x / 100), h * (y / 100))
                        for (i in 1 until ROAD.size) for (k in 1..4) {
                            val (a, b) = ROAD[i - 1]
                            val (x, y) = ROAD[i]
                            Canvas(spot(a + (x - a) * k / 5f, b + (y - b) * k / 5f).offset((-6).dp, (-6).dp).size(12.dp)) {
                                val p = 3.dp.toPx()
                                drawRect(ArenaBackground)
                                drawRect(if (first + i - 1 < now) Color(0xFFFFF3D9) else Far, Offset(p, p), Size(p * 2, p * 2))
                            }
                        }
                        ROAD.forEachIndexed { i, (x, y) ->
                            val stage = first + i
                            Stop(stage, now, stage == pick, short, me, state.starsAt(stage), spot(x.toFloat(), y.toFloat())) { pick = stage }
                        }
                    }
                    MapHead(world.nameZh, (if (place.hard) "困難 " else ""), (first until first + Battle.PER_WORLD).sumOf { s -> state.starsAt(s).count { it } }, page, onBack, ::turn)
                }
                About(pick, me, state.starsAt(pick), shut, Modifier.align(Alignment.CenterHorizontally)) { onFight(pick) }
            }
        }
    }
}

@Composable
private fun BoxScope.MapHead(name: String, hard: String, stars: Int, page: Int, onBack: () -> Unit, turn: (Int) -> Unit) {
    Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Corner(PixelIcon.CLOSE, "回大廳", onClick = onBack)
        Corner(PixelIcon.BACK, "上一個世界", enabled = page > 0) { turn(-1) }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Lined(name, style = Large, color = Butter)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (hard.isNotEmpty()) Lined(hard)
                Pixel(PixelIcon.STAR)
                Lined("$stars / ${Battle.PER_WORLD * Battle.STARS.size}")
            }
        }
        Corner(PixelIcon.BACK, "下一個世界", Modifier.scale(-1f, 1f), enabled = (page + 1) * Battle.PER_WORLD < Battle.LAST_STAGE) { turn(1) }
        Box(Modifier.size(48.dp))
    }
}

@Composable
internal fun Corner(icon: PixelIcon, label: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) = Box(
    modifier.size(48.dp).alpha(if (enabled) 1f else 0.4f)
        .clickable(remember { MutableInteractionSource() }, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
        .semantics { contentDescription = label },
    contentAlignment = Alignment.Center,
) { Pixel(icon, size = 36.dp) }

/** 路上的一塊石頭：關主站在上面，輪到的那一關站的是自己的夥伴。 */
@Composable
private fun Stop(stage: Int, now: Int, chosen: Boolean, short: Boolean, me: Mascot, stars: List<Boolean>, modifier: Modifier, onClick: () -> Unit) {
    val foe = Battle.stageFoe(stage)
    val at = Battle.placeOf(stage).at
    val open = stage <= now
    val here = stage == now
    val side = (if (foe.boss) 54.dp else 42.dp) * if (short) 0.7f else 1f
    var up by remember { mutableStateOf(false) }
    LaunchedEffect(here) {
        if (here) {
            val start = withInfiniteAnimationFrameNanos { it }
            while (true) withInfiniteAnimationFrameNanos { up = (it - start) / 400_000_000L % 2 == 1L }
        }
    }
    val label = "第 ${at + 1} 關${if (foe.boss) "，關主" else ""}${if (open) "，${stars.count { it }} 顆星" else "，還沒開"}"
    Box(
        modifier.zIndex(if (here || foe.boss) 2f else 1f).offset(-side / 2, -side / 2).size(side)
            .framed(
                if (here) Color(0xFFD86A00) else if (open) Color(0xFF2A9850) else Color(0xFF2A2048),
                if (chosen) Color.White else if (here) Gold else if (open) Frame else Far,
            )
            .semantics { contentDescription = label; selected = chosen }
            .clickable(enabled = open, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val cell = (if (!foe.boss) 1f else if (at == Battle.PER_WORLD - 1) 2f else 1.5f) * if (short && foe.boss) 0.7f else 1f
        val tall = PixelSize.BIG.cells.dp * cell
        // 腳踩在石頭中間。
        val stand = Modifier.requiredSize(tall).offset(y = -tall / 2 + tall * 0.085f - if (up) 6.dp else 0.dp)
        when {
            foe.boss -> Sprite(foe.pet, stand, dark = !open)
            here -> Sprite(me, stand, mirror = true)
            else -> Text("${at + 1}", color = if (open) Color.White else Color(0xFFA99CD0))
        }
        if (stage < now) Box(Modifier.align(Alignment.BottomCenter).requiredSize(54.dp, 18.dp).offset(y = 17.dp)) { StarRow(stars, 18.dp) }
    }
}

/** 下面的說明：對手是誰、這關的規則、三顆星怎麼拿。 */
@Composable
private fun About(stage: Int, me: Mascot, stars: List<Boolean>, shut: Boolean, modifier: Modifier, onFight: () -> Unit) {
    val foe = Battle.stageFoe(stage)
    val rule = Battle.stageRule(stage)
    val (world, at) = Battle.placeOf(stage)
    val edge = Battle.matchup(Battle.fighter(me).element, Battle.fighter(foe.pet).element)
    Column(modifier.widthIn(max = 640.dp).fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 23.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Row(Modifier.heightIn(min = 126.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            Box(Modifier.padding(9.dp).framed(ArenaBackground).size(96.dp, 108.dp).clipToBounds()) {
                FieldArt(fieldImages(Battle.WORLDS[world].element).first(), Modifier.fillMaxSize(), zoom = 2f)
                Sprite(foe.pet, Modifier.align(Alignment.BottomCenter).requiredSize(128.dp).offset(y = 6.dp))
                Text(foe.pet.nameZh, Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Frame).padding(vertical = 1.dp), Cocoa, textAlign = TextAlign.Center)
            }
            Column {
                Text("${world + 1}-${at + 1} ${rule?.nameZh ?: if (foe.boss) "關主登場" else "小試身手"}", color = Gold, style = Large)
                Text(
                    if (shut) "先打贏上一個世界的關主" else rule?.text ?: if (edge > 1) "你的屬性有利" else if (edge < 1) "你的屬性不利，可以換夥伴" else "正面對決",
                )
                Column(Modifier.padding(top = 5.dp)) {
                    Battle.STARS.forEachIndexed { i, text ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Pixel(PixelIcon.STAR, filter = if (stars[i]) null else Spent)
                            Text(text, color = Color(0xFFD8C8FF), style = Small)
                        }
                    }
                }
            }
        }
        Box(
            Modifier.fillMaxWidth().alpha(if (shut) 0.5f else 1f).framed(Gold).clickable(enabled = !shut, role = Role.Button, onClick = onFight).heightIn(min = 51.dp),
            contentAlignment = Alignment.Center,
        ) { Text(if (shut) "還沒開" else "開始對戰", color = Cocoa) }
    }
}

/** 三顆星，沒拿到的是灰的。 */
@Composable
internal fun StarRow(stars: List<Boolean>, size: Dp) = Row(Modifier.semantics { contentDescription = "${stars.count { it }} 顆星" }) {
    stars.forEach { Pixel(PixelIcon.STAR, size = size, filter = if (it) null else Spent) }
}

private val Shade = ColorFilter.colorMatrix(ColorMatrix().apply { setToScale(0.35f, 0.35f, 0.35f, 1f) })

/** 站著的像素夥伴；[mirror] 是朝右，[mine] 是自己的，會換上毛色。 */
@Composable
internal fun Sprite(pet: Mascot, modifier: Modifier, mirror: Boolean = false, dark: Boolean = false, mine: Boolean = mirror) {
    val sheet = LocalPixels.current[if (mine) pixelSheet(pet, LocalCoats.current) else pixelSheet(pet)] ?: return
    val cells = PixelSize.BIG.cells
    Canvas(modifier.graphicsLayer { scaleX = if (mirror) -1f else 1f }) {
        pixels(sheet, battleFrame(BattlePose.IDLE) * cells, PixelSize.BIG.top, cells, cells, if (dark) Shade else null)
    }
}

/** 場地鋪滿整塊；[zoom] 是一格放大幾倍，0 是剛好鋪滿，[top] 是上下多出來的部分從哪裡開始。 */
@Composable
internal fun FieldArt(field: Int, modifier: Modifier, zoom: Float = 0f, top: Float = 0.5f) {
    val image = LocalPixels.current[field]
    Canvas(modifier) {
        if (image == null) return@Canvas
        val k = if (zoom > 0) zoom * density else maxOf(size.width / image.width, size.height / image.height)
        val w = (image.width * k).roundToInt()
        val h = (image.height * k).roundToInt()
        drawImage(
            image, IntOffset.Zero, IntSize(image.width, image.height),
            IntOffset(((size.width - w) / 2).roundToInt(), ((size.height - h) * top).roundToInt()), IntSize(w, h), filterQuality = FilterQuality.None,
        )
    }
}
