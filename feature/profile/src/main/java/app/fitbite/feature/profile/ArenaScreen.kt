package app.fitbite.feature.profile

import android.app.Activity
import android.content.Context
import android.graphics.BitmapFactory
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fitbite.core.data.DiaryRepository
import app.fitbite.core.data.MascotPreference
import app.fitbite.core.data.MascotRepository
import app.fitbite.core.data.OutfitStore
import app.fitbite.core.data.RewardStore
import app.fitbite.core.designsystem.theme.FusionPixel
import app.fitbite.core.domain.Battle
import app.fitbite.core.domain.PetEvent
import app.fitbite.core.domain.Battle.Element
import app.fitbite.core.domain.PetGrowth
import app.fitbite.core.domain.Rewards
import app.fitbite.core.mascot.BattlePose
import app.fitbite.core.mascot.PixelSize
import app.fitbite.core.mascot.R
import app.fitbite.core.mascot.battleFrame
import app.fitbite.core.mascot.pixelSheet
import app.fitbite.core.model.Coat
import app.fitbite.core.model.Mascot
import app.fitbite.core.model.Outfit
import app.fitbite.core.model.nameIn
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 對戰畫面的底色。 */
val ArenaBackground = Color(0xFF1C1230)

internal val Frame = Color(0xFFE8C070)
internal val Cocoa = Color(0xFF2A1A10)
internal val Butter = Color(0xFFFFE8B0)
private val Violet = Color(0xFF3A2E5C)
private val Danger = Color(0xFFD8301F)

private fun pixelText(size: Int, line: Int) =
    TextStyle(fontFamily = FusionPixel, fontSize = size.sp, lineHeight = line.sp, fontSynthesis = FontSynthesis.None)

internal val Small = pixelText(12, 18)
internal val Normal = pixelText(18, 22)
internal val Large = pixelText(24, 30)

/** 深、金、深三層外框，畫在元件外面 9dp。 */
internal fun Modifier.framed(fill: Color, gold: Color = Frame) = drawBehind {
    listOf(9.dp to ArenaBackground, 6.dp to gold, 3.dp to ArenaBackground, 0.dp to fill).forEach { (out, color) ->
        val p = out.toPx()
        drawRect(color, Offset(-p, -p), Size(size.width + p * 2, size.height + p * 2))
    }
}

/** 對戰用的像素圖示，照順序排在 battle_icons 裡。和網頁版的 PIXEL_ICONS 一致。 */
internal enum class PixelIcon { PAW, FIRE, WATER, GRASS, EARTH, BOLT, GUARD, HEAL, FOCUS, NUMB, ORANGE, TEA, CHILI, BUBBLE, BAG, GEM, CLOSE, STAR, LOCK, BACK }

private fun movePixel(pet: Mascot, move: Int): PixelIcon = when (move) {
    Battle.BASIC -> PixelIcon.PAW
    Battle.HELP -> PixelIcon.valueOf(Battle.fighter(pet).trait.name)
    else -> PixelIcon.valueOf(Battle.fighter(pet).element.name)
}

/** 圖示一格的邊長。 */
private const val ICON = 18

internal val LocalPixels = staticCompositionLocalOf<Map<Int, ImageBitmap>> { emptyMap() }

/** 自己的夥伴換上的異色；對手一律是原本的樣子。 */
val LocalCoats = compositionLocalOf<Set<Coat>> { emptySet() }

/** 讀目前的裝扮，裡面的畫面用 [LocalCoats] 拿。 */
@Composable
internal fun WithCoats(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val outfit by remember { OutfitStore.getInstance(context) }.outfit.collectAsStateWithLifecycle()
    CompositionLocalProvider(LocalCoats provides outfit.coats, content = content)
}

/** 在背景讀像素圖，讀好才有。 */
@Composable
internal fun rememberPixels(all: Set<Int>): Map<Int, ImageBitmap> {
    val context = LocalContext.current
    var images by remember { mutableStateOf(emptyMap<Int, ImageBitmap>()) }
    LaunchedEffect(all) { images = withContext(Dispatchers.Default) { all.associateWith { decode(context, it) } } }
    return images
}

/** 把像素圖的一塊放大畫滿，邊緣保持一格一格。 */
internal fun DrawScope.pixels(image: ImageBitmap, x: Int, y: Int, w: Int, h: Int, filter: ColorFilter? = null) = drawImage(
    image, IntOffset(x, y), IntSize(w, h), dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
    colorFilter = filter, filterQuality = FilterQuality.None,
)

/** 用掉的能量變成灰色。 */
internal val Spent = ColorFilter.colorMatrix(ColorMatrix().apply {
    setToSaturation(0f)
    timesAssign(ColorMatrix().apply { setToScale(0.42f, 0.42f, 0.42f, 1f) })
})

@Composable
internal fun Pixel(icon: PixelIcon, modifier: Modifier = Modifier, size: Dp = ICON.dp, filter: ColorFilter? = null) {
    val sheet = LocalPixels.current[R.drawable.battle_icons]
    Canvas(modifier.size(size)) { if (sheet != null) pixels(sheet, icon.ordinal * ICON, 0, ICON, ICON, filter) }
}

/** 有深色外框的字，壓在場地上也看得清楚。 */
@Composable
internal fun Lined(text: String, modifier: Modifier = Modifier, style: TextStyle = Normal, color: Color = Color.White, align: TextAlign? = null) = Box(modifier) {
    val width = with(LocalDensity.current) { 4.dp.toPx() }
    Text(
        text, Modifier.matchParentSize().clearAndSetSemantics {}, ArenaBackground, textAlign = align, maxLines = 1, overflow = TextOverflow.Ellipsis,
        style = style.copy(drawStyle = Stroke(width, join = StrokeJoin.Miter)),
    )
    Text(text, Modifier.then(if (align == null) Modifier else Modifier.fillMaxWidth()), color, textAlign = align, maxLines = 1, overflow = TextOverflow.Ellipsis, style = style)
}

/** 對戰。[rival] 是朋友的夥伴時是練習賽，不算關卡；[team] 大於 0 是三對三的第幾隊；[event] 是打活動的大魔王。 */
@Composable
fun ArenaRoute(stage: Int, team: Int, rival: Battle.Rival?, event: PetEvent?, onLeave: () -> Unit, onNext: () -> Unit) {
    val context = LocalContext.current
    val store = remember { RewardStore.getInstance(context) }
    val state by store.state.collectAsStateWithLifecycle()
    val preference by remember { MascotRepository.getInstance(context).preference }
        .collectAsStateWithLifecycle<MascotPreference?>(initialValue = null)
    val single = state.fighterOr((preference ?: return).mascot)
    val mine = if (team > 0) state.teamOr(single) else listOf(single)
    DarkBars()
    val level = rememberPetLevel() ?: return
    WithCoats {
        ArenaScreen(
            pets = mine,
            ults = mine.map { state.ultOf(it, level) },
            foes = if (team > 0) Battle.teamFoes(team) else listOf(rival?.entrant ?: event?.let { Battle.eventFoe(it.pet, state.stage) } ?: Battle.stageFoe(stage)),
            team = team,
            foeName = rival?.let { "${it.name}的${it.pet.nameZh}" },
            stage = stage,
            practice = rival != null,
            event = event != null,
            prize = event?.hat,
            rewards = state,
            onSpend = { item -> store.update { it.spend(item) } },
            onWin = { stars ->
                val before = store.state.value.bonus
                if (rival == null) store.update { if (event != null) it.beat(event) else if (team > 0) it.clearTeam(team) else it.clearStage(stage, stars) }
                store.state.value.bonus - before
            },
            onBack = onLeave,
            onNext = onNext,
        )
    }
}

/** 對戰時整個畫面是深色，上下的系統列換成白色圖示。 */
@Composable
internal fun DarkBars() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window ?: return@DisposableEffect onDispose {}
        val bars = WindowCompat.getInsetsController(window, view)
        val before = bars.isAppearanceLightStatusBars to bars.isAppearanceLightNavigationBars
        bars.isAppearanceLightStatusBars = false
        bars.isAppearanceLightNavigationBars = false
        onDispose {
            bars.isAppearanceLightStatusBars = before.first
            bars.isAppearanceLightNavigationBars = before.second
        }
    }
}

/** 打完的結果；[points] 是這場拿到的點數。 */
private class Result(val win: Boolean, val points: Int, val stars: List<Boolean>, val late: Boolean)

/** 一場對戰演到哪裡：[battle] 是真正的狀態，[shown] 是畫面上已經演到的狀態。 */
@Stable
private class Stage(
    private val pets: List<Mascot>, private val ults: List<Battle.Ult>, private val foes: List<Battle.Entrant>, private val rule: Battle.Rule?, private val foeName: (Mascot) -> String,
    private val myName: (Mascot) -> String,
) {
    private fun begin(rewards: Rewards.State): Battle.State {
        val mine = pets.mapIndexed { i, pet -> Battle.Entrant(pet, rewards.stats.hp, rewards.stats.atk, ult = ults[i]) }
        val seed = Random.nextInt()
        return if (mine.size > 1) Battle.startTeams(mine, foes, seed, rewards.worn) else Battle.start(mine[0], foes[0], seed, rewards.worn, rule)
    }

    var battle by mutableStateOf<Battle.State?>(null)
    var shown by mutableStateOf<Battle.State?>(null)
    var act by mutableStateOf<Act?>(null)
    var at by mutableFloatStateOf(0f)
    var busy by mutableStateOf(false)
    var line by mutableStateOf("")
    var result by mutableStateOf<Result?>(null)

    fun reset(rewards: Rewards.State, words: String) {
        battle = begin(rewards)
        shown = battle
        act = null
        result = null
        line = words
    }

    /** 自己數時間；系統動畫速度調成 0 時也看得到每一招。 */
    private suspend fun run(from: Float, until: Int) {
        val start = withFrameNanos { it }
        do {
            val now = withFrameNanos { from + (it - start) / 1e6f }
            at = minOf(now, until.toFloat())
        } while (now < until)
    }

    /** 一件一件演：打到的那一刻才扣血。 */
    suspend fun play(turn: Pair<Battle.State, List<Battle.Event>>, onHit: (Battle.Move) -> Unit, onOver: (Battle.State) -> Result) {
        busy = true
        for (event in turn.second) {
            val now = when (event) {
                is Battle.NextTurn -> {
                    shown = event.after
                    continue
                }
                is Battle.Move -> Act.Hit(event)
                is Battle.Used -> Act.Use(event)
                is Battle.Swap -> Act.Change(event.byMe)
            }
            line = say(event)
            at = 0f
            act = now
            run(0f, now.hit)
            shown = event.after
            if (event is Battle.Move && event.damage > 0) onHit(event)
            run(now.hit.toFloat(), now.end)
            act = null
            // 三對三有人倒下，但還沒打完：先演倒下。
            if (event is Battle.Move && turn.first.won == null && (event.after.me.hp <= 0 || event.after.foe.hp <= 0)) {
                at = 0f
                act = Act.Finish
                run(0f, 700)
                act = null
            }
        }
        battle = turn.first
        val won = turn.first.won
        if (won != null) {
            at = 0f
            act = Act.Finish
            run(0f, Act.Finish.end)
            act = null
            result = onOver(turn.first)
        } else {
            line = when {
                turn.first.me.hp <= 0 -> "換誰上場？"
                turn.first.itemThisTurn || turn.first.swapped -> "還可以出招"
                else -> "換你出招"
            }
        }
        busy = false
    }

    private fun say(event: Battle.Event): String = when (event) {
        is Battle.Used -> "使用${event.item.nameZh}"
        is Battle.Move -> who(event.byMe, event.after) + "使出" + event.name
        is Battle.Swap -> who(event.byMe, event.after) + "上場"
        is Battle.NextTurn -> ""
    }

    private fun who(byMe: Boolean, state: Battle.State) = if (byMe) myName(state.me.pet) else foeName(state.foe.pet)
}

/** [pets] 一隻是一對一，三隻是三對三；[ults] 是牠們各自帶的絕招。 */
@Composable
fun ArenaScreen(
    pets: List<Mascot>,
    foes: List<Battle.Entrant>,
    stage: Int,
    rewards: Rewards.State,
    ults: List<Battle.Ult> = pets.map { Battle.Ult.BLAST },
    team: Int = 0,
    foeName: String? = null,
    practice: Boolean = false,
    event: Boolean = false,
    prize: Outfit.Hat? = null,
    onSpend: (Battle.Item) -> Unit = {},
    onWin: (List<Boolean>) -> Int = { 0 },
    onBack: () -> Unit = {},
    onNext: () -> Unit = {},
) {
    fun nameOf(foe: Mascot) = foeName ?: foe.nameZh
    val coats = LocalCoats.current
    val boss = foes[0].boss
    val rule = if (practice || event || team > 0) null else Battle.stageRule(stage)
    val field = if (team > 0) Battle.teamField(team) else if (practice || event) Battle.fighter(foes[0].pet).element else Battle.stageField(stage)
    val fight = remember {
        Stage(pets, ults, foes, rule, ::nameOf, { it.nameIn(coats) }).also { it.reset(rewards, rule?.text ?: if (team > 0) "${Battle.teamAt(team).name}來了" else "${nameOf(foes[0].pet)}出現了") }
    }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var bag by remember { mutableStateOf(false) }
    var played by remember { mutableStateOf<Int?>(null) }
    val battle = fight.battle ?: return
    val shown = fight.shown ?: return
    val mine = rewards.items.filterValues { it > 0 }.keys.sorted()

    fun play(turn: Pair<Battle.State, List<Battle.Event>>) {
        bag = false
        fight.busy = true
        scope.launch {
            fight.play(
                turn,
                onHit = { haptic.performHapticFeedback(if (it.move == Battle.ULTIMATE || it.crit) HapticFeedbackType.LongPress else HapticFeedbackType.ContextClick) },
                onOver = { end ->
                    val won = end.won == true
                    val stars = Battle.starsOf(end)
                    Result(won, if (won) onWin(stars) else 0, stars, late = !won && end.me.hp > 0)
                },
            )
            played = null
        }
    }

    // 手牌跟著真正在場上的那隻。
    val pet = battle.me.pet
    val down = !fight.busy && battle.won == null && battle.me.hp <= 0
    val element = Battle.fighter(pet).element
    val edge = Battle.matchup(element, Battle.fighter(battle.foe.pet).element)
    val power = if (edge > 1) "剋對手" else if (edge < 1) "效果較差" else "${element.nameZh}屬性"
    fun attack(move: Int) {
        if (fight.busy) return
        played = move
        play(Battle.takeTurn(battle, move))
    }
    fun swap(i: Int) {
        if (!fight.busy && battle.canSwap(i)) play(Battle.swapIn(battle, i))
    }
    val lands = remember { Element.entries.associateWith { fieldImages(it).first() } }
    val images = rememberCardArt(pets)
    val hideLife by remember { derivedStateOf { cuttingIn(fight.act, fight.at) } }
    CompositionLocalProvider(LocalContentColor provides Color.White, LocalTextStyle provides Normal, LocalPixels provides images) {
        BoxWithConstraints(Modifier.fillMaxSize().background(ArenaBackground)) {
            // 卡片上一格像素多大：四張剛好排滿，矮的螢幕小一點。
            val unit = minOf((maxWidth - 26.dp) / 124, maxHeight * 0.0065f).coerceIn(2.3.dp, 3.6.dp)
            val short = maxHeight < 640.dp
            Column {
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    val spot = arenaSpots(maxWidth.value, maxHeight.value, boss, LocalDensity.current.density).foe
                    val wide = (maxWidth * 0.36f).coerceIn(120.dp, 190.dp)
                    ArenaCanvas({ ArenaScene(fight.shown ?: shown, boss, fight.act, fight.at, field) }, pets + foes.map { it.pet }, field, Modifier.fillMaxSize())
                    // 上下都融進深色，字才看得清楚。
                    Canvas(Modifier.fillMaxSize()) {
                        drawRect(Brush.verticalGradient(listOf(ArenaBackground.copy(alpha = 0.8f), Color.Transparent), endY = 110.dp.toPx()))
                        drawRect(Brush.verticalGradient(listOf(Color.Transparent, ArenaBackground), startY = size.height - 96.dp.toPx()))
                    }
                    Header(if (practice) "練習賽" else if (event) "限時大魔王" else if (team > 0) Battle.teamAt(team).name else stageName(stage), boss, "第 ${shown.turn}${if (rule == Battle.Rule.LIMIT) " / 10" else ""} 回合", short, onBack) {
                        if (practice) return@Header
                        val ready = !fight.busy && battle.canItem && mine.isNotEmpty()
                        Box(
                            Modifier.size(48.dp).background(if (bag) Gold else Color.Transparent)
                                .clickable(remember { MutableInteractionSource() }, indication = null, enabled = ready, role = Role.Button) { bag = !bag }
                                .alpha(if (ready) 1f else 0.4f).semantics { contentDescription = if (bag) "收起道具" else "道具" },
                            contentAlignment = Alignment.Center,
                        ) { Pixel(PixelIcon.BAG, size = 36.dp) }
                    }
                    if (!hideLife) {
                        if (team > 0) {
                            Row(Modifier.padding(start = 16.dp, top = 66.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                shown.bench.forEachIndexed { i, side -> Mate(side, enabled = !fight.busy && fight.result == null && battle.canSwap(i)) { swap(i) } }
                            }
                        }
                        val top = if (maxWidth >= 600.dp) 96.dp else if (short) 128.dp else 152.dp
                        Column(
                            Modifier.align(Alignment.BottomEnd)
                                .padding(
                                    end = maxOf(18.dp, maxWidth - spot.x.dp - wide / 2),
                                    bottom = minOf(maxHeight - (spot.foot - spot.s * 0.76f).dp + 8.dp, maxHeight - top).coerceAtLeast(0.dp),
                                ).width(wide),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            if (team > 0) Pips((shown.foes + shown.foe).count { it.hp > 0 })
                            Life(shown.foe, nameOf(shown.foe.pet))
                            Plan(battle.foe, battle.next, visible = fight.result == null && !fight.busy && !down)
                        }
                        Box(Modifier.align(Alignment.BottomStart).padding(start = 18.dp, bottom = 12.dp).width(wide)) { Life(shown.me, shown.me.pet.nameIn(coats)) }
                        Row(
                            Modifier.align(Alignment.BottomEnd).padding(end = 11.dp, bottom = 6.dp)
                                .semantics { contentDescription = "能量 ${shown.me.energy}，最多 ${Battle.MAX_ENERGY}" },
                            horizontalArrangement = Arrangement.spacedBy((-4).dp),
                        ) { repeat(Battle.MAX_ENERGY) { Pixel(PixelIcon.GEM, size = 36.dp, filter = if (it < shown.me.energy) null else Spent) } }
                    }
                }
                // 固定高度，打完換成結果時畫面不會跳。
                Box(Modifier.align(Alignment.CenterHorizontally).widthIn(max = 640.dp).fillMaxWidth().height(unit * 47 + 74.dp)) {
                    val result = fight.result
                    if (result != null) {
                        ResultPanel(
                            result, practice, event, prize, team > 0, more = if (event) false else if (team > 0) team < Battle.LAST_TEAM else stage < Battle.LAST_STAGE, onBack = onBack, onNext = onNext,
                            onAgain = { fight.reset(rewards, "再來一次") },
                        )
                    } else {
                        Text(
                            fight.line, color = Butter, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp).semantics { liveRegion = LiveRegionMode.Polite },
                        )
                        key(bag, down, pet) {
                            Hand(fight.busy, Modifier.align(Alignment.BottomCenter).padding(bottom = 30.dp), unit) {
                                if (down) {
                                    battle.bench.forEachIndexed { i, side ->
                                        val own = Battle.fighter(side.pet).element
                                        if (side.hp > 0) BattleCard(unit, i - 0.5f, lands.getValue(own), PixelIcon.valueOf(own.name), side.pet.nameIn(coats), "體力 ${side.hp}", cost = null, pet = side.pet) { swap(i) }
                                    }
                                } else if (bag) {
                                    mine.forEachIndexed { i, item ->
                                        BattleCard(unit, i - (mine.size - 1) / 2f, lands.getValue(Element.GRASS), PixelIcon.valueOf(item.name), item.nameZh, item.short, count = rewards.items[item]) {
                                            if (!fight.busy) {
                                                onSpend(item)
                                                play(Battle.useItem(battle, item))
                                            }
                                        }
                                    }
                                } else {
                                    for (i in Battle.BASIC..Battle.ULTIMATE) {
                                        val plain = if (i == Battle.BASIC) Element.EARTH else Element.GRASS
                                        val land = if (i == Battle.ELEMENTAL || i == Battle.ULTIMATE) element else if (element == plain) Element.WATER else plain
                                        BattleCard(
                                            unit, i - 1.5f, lands.getValue(land), movePixel(pet, i), battle.me.moveName(i),
                                            if (i == Battle.BASIC) "回復能量" else if (i == Battle.HELP) Battle.fighter(pet).trait.short else power,
                                            cost = battle.me.cost(i), pet = pet.takeIf { i == Battle.ULTIMATE }, ult = battle.me.ult,
                                            enabled = battle.canUse(i), away = fight.busy && played != i, played = played == i,
                                        ) { attack(i) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 上面一排：離開、第幾關、道具。 */
@Composable
private fun Header(title: String, boss: Boolean, turn: String, short: Boolean, onBack: () -> Unit, end: @Composable () -> Unit) = Box(Modifier.fillMaxWidth().padding(8.dp)) {
    Box(Modifier.size(48.dp).clickable(role = Role.Button, onClick = onBack).semantics { contentDescription = "離開對戰" }, contentAlignment = Alignment.Center) {
        Pixel(PixelIcon.CLOSE, size = 36.dp)
    }
    Column(Modifier.align(Alignment.TopCenter).padding(top = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Lined(title, style = Large, color = Butter)
        if (boss) Lined("關主", style = Small, color = Color(0xFFFF9C84))
        if (!short) Lined(turn, style = Small, color = Color(0xFFD8C8FF))
    }
    Box(Modifier.align(Alignment.TopEnd)) { end() }
}

/** 手牌：從下面發上來；演招式的時候往下退。 */
@Composable
private fun Hand(busy: Boolean, modifier: Modifier, unit: Dp, content: @Composable RowScope.() -> Unit) {
    val deal = remember { Animatable(60f) }
    LaunchedEffect(Unit) { deal.animateTo(0f, tween(250)) }
    val away by animateFloatAsState(if (busy) 18f else 0f, tween(200), label = "手牌退後")
    Row(modifier.graphicsLayer { translationY = (deal.value + away).dp.toPx() }, horizontalArrangement = Arrangement.spacedBy(unit * 2), content = content)
}

/** 夥伴等級，只看記錄了幾天；還在讀就是 null。 */
@Composable
internal fun rememberPetLevel(): Int? {
    val context = LocalContext.current
    val days by remember { DiaryRepository.getInstance(context).loggedDays(0) }.collectAsStateWithLifecycle<Set<Long>?>(initialValue = null)
    return days?.let { PetGrowth.of(it.size).level }
}

/** 卡片要用的圖：五個場地、圖示和 [pets]。 */
@Composable
private fun rememberCardArt(pets: List<Mascot>, coats: Set<Coat> = LocalCoats.current): Map<Int, ImageBitmap> =
    rememberPixels(remember(pets, coats) { Element.entries.map { fieldImages(it).first() }.toSet() + R.drawable.battle_icons + pets.map { pixelSheet(it, coats) } })

/** 一張手牌：場地當底圖，中間是圖示，絕招是 [pet] 的特寫。左上角的水晶是要花的能量，道具是剩幾個。[mid] 是離正中間幾張。 */
@Composable
private fun BattleCard(
    unit: Dp, mid: Float, land: Int, icon: PixelIcon, name: String, text: String,
    cost: Int? = 0, count: Int? = null, pet: Mascot? = null, ult: Battle.Ult = Battle.Ult.BLAST, enabled: Boolean = true, away: Boolean = false, played: Boolean = false,
    chosen: Boolean? = null, locked: Boolean = false, onClick: () -> Unit,
) {
    val images = LocalPixels.current
    val coats = LocalCoats.current
    val fly = remember { Animatable(0f) }
    LaunchedEffect(played) { if (played) fly.animateTo(1f, tween(450, easing = FastOutLinearInEasing)) else fly.snapTo(0f) }
    var lit by remember { mutableStateOf(false) }
    val ready = pet != null && enabled && chosen == null
    LaunchedEffect(ready) {
        lit = false
        if (ready) {
            val start = withInfiniteAnimationFrameNanos { it }
            while (true) withInfiniteAnimationFrameNanos { lit = (it - start) / 450_000_000L % 2 == 1L }
        }
    }
    // 卡片大小固定，字也跟著卡片，不跟系統字級放大。
    @Composable
    fun fixed(size: Float, line: Float) = with(LocalDensity.current) {
        TextStyle(fontFamily = FusionPixel, fontSize = (unit * size).toSp(), lineHeight = (unit * line).toSp(), fontSynthesis = FontSynthesis.None, textAlign = TextAlign.Center)
    }
    Box(
        Modifier
            .zIndex(if (played) 1f else 0f)
            .graphicsLayer {
                val t = fly.value
                val up = if (t < 0.4f) -60 * t / 0.4f else -60 - 110 * (t - 0.4f) / 0.6f
                translationY = (mid * mid * 2 + up).dp.toPx() - if (ready || chosen == true) unit.toPx() * 4 else 0f
                rotationZ = mid * 2 * (1 - (t / 0.4f).coerceAtMost(1f))
                val grow = if (t < 0.4f) 1 + 0.45f * t else 1.18f - 0.68f * (t - 0.4f) / 0.6f
                scaleX = grow
                scaleY = grow
                alpha = if (t < 0.4f) 1f else 1 - (t - 0.4f) / 0.6f
            }
            .size(unit * 29, unit * 46)
            .drawBehind {
                if (!lit && chosen != true) return@drawBehind
                val p = 12.dp.toPx()
                drawRect(Color(0xFFFF8A1E), Offset(-p, -p), Size(size.width + p * 2, size.height + p * 2))
            }
            .framed(ArenaBackground, if (lit) Color(0xFFFFF3A8) else if (pet != null && chosen != false) Gold else Frame)
            .drawWithContent {
                drawContent()
                val dark = if (away) 0.5f else if (!enabled || locked) 0.42f else return@drawWithContent
                val p = 9.dp.toPx()
                drawRect(ArenaBackground, Offset(-p, -p), Size(size.width + p * 2, size.height + p * 2), dark)
            }
            .then(if (chosen == null) Modifier else Modifier.semantics { selected = chosen })
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
    ) {
        Canvas(Modifier.size(unit * 29, unit * 30)) {
            if (pet != null && ult == Battle.Ult.FINAL) {
                drawRect(Color(0xFFFFC81E))
                clipRect {
                    val r = size.maxDimension
                    for (i in 0 until 12) drawArc(Color(0xFFFF8A1E), i * 30f, 15f, true, center - Offset(r, r), Size(r * 2, r * 2))
                }
            } else {
                images[land]?.let { pixels(it, 85, 58, 29, 30) }
            }
            if (pet != null) images[pixelSheet(pet, coats)]?.let {
                // 圖裡的角色朝左，翻成朝右。
                scale(-1f, 1f) { pixels(it, ultFrame(ult) * PixelSize.CUT.cells + 22, if (ult == Battle.Ult.PIERCE) 24 else 9, 29, 30) }
            }
        }
        // 補血和快攻的卡片右下角多一個記號。
        val mark = if (ult == Battle.Ult.DRAIN) PixelIcon.HEAL else if (ult == Battle.Ult.PIERCE) PixelIcon.FOCUS else null
        if (pet != null && mark != null) Pixel(mark, Modifier.offset(unit * 29 - 38.dp, unit * 30 - 38.dp), size = 36.dp)
        if (pet == null) Pixel(icon, Modifier.align(Alignment.TopCenter).padding(top = (unit * 30 - 54.dp) / 2), size = 54.dp)
        Box(Modifier.offset(y = unit * 30).size(unit * 29, unit * 8).background(if (pet != null && chosen != false) Gold else Frame), contentAlignment = Alignment.Center) {
            Text(name, color = Cocoa, maxLines = 1, softWrap = false, overflow = TextOverflow.Visible, style = fixed(if (name.length > 4) 5.4f else 6f, 8f))
        }
        Box(Modifier.offset(y = unit * 38).size(unit * 29, unit * 8), contentAlignment = Alignment.Center) {
            Text(text, color = Color(0xFFF4E4C8), maxLines = 1, softWrap = false, overflow = TextOverflow.Visible, style = fixed(maxOf(4f, 11.dp / unit), 8f))
        }
        val corner = Modifier.offset(unit * -4.5f, unit * -4.5f)
        val number = with(LocalDensity.current) { fixed(6f, 8f).copy(fontSize = 18.dp.toSp(), lineHeight = 20.dp.toSp()) }
        if (count != null) {
            Box(corner.drawBehind {
                val p = 3.dp.toPx()
                drawRect(ArenaBackground, Offset(-p, -p), Size(size.width + p * 2, size.height + p * 2))
                drawRect(Gold)
            }.padding(horizontal = 8.dp, vertical = 2.dp)) { Text("$count", color = Cocoa, style = number, modifier = Modifier.semantics { contentDescription = "有 $count 個" }) }
        } else if (cost != null) {
            Box(corner.size(36.dp).semantics { contentDescription = "能量 $cost" }, contentAlignment = Alignment.Center) {
                Pixel(PixelIcon.GEM, size = 36.dp)
                Box(Modifier.clearAndSetSemantics {}) { Lined("$cost", style = number) }
            }
        }
    }
}

/** 場地。[scene] 在畫的時候才讀，換格不會重新排版。 */
@Composable
internal fun ArenaCanvas(scene: () -> ArenaScene, pets: List<Mascot>, field: Element, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val coats = LocalCoats.current
    val calm = remember { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
    val images = rememberPixels(remember(pets, field, coats) { pets.flatMap { listOf(pixelSheet(it), pixelSheet(it, coats)) }.toSet() + fieldImages(field) })
    var ms by remember { mutableFloatStateOf(0f) }
    val measurer = rememberTextMeasurer(cacheSize = 16)
    val painter = remember(images) { ArenaPainter(images, coats, measurer, Large) }
    LaunchedEffect(Unit) {
        val start = withInfiniteAnimationFrameNanos { it }
        while (true) withInfiniteAnimationFrameNanos { ms = (it - start) / 1e6f }
    }
    Canvas(modifier.clipToBounds()) { with(painter) { arena(scene(), ms, calm) } }
}

private fun decode(context: Context, res: Int): ImageBitmap =
    BitmapFactory.decodeResource(context.resources, res, BitmapFactory.Options().apply { inScaled = false }).asImageBitmap()

/** 在旁邊等的夥伴，點了就換上場；下面一條是體力。 */
@Composable
private fun Mate(side: Battle.Side, enabled: Boolean, onClick: () -> Unit) {
    val out = side.hp <= 0
    val name = side.pet.nameIn(LocalCoats.current)
    Box(
        Modifier.size(50.dp).framed(Violet, if (enabled) Frame else Far)
            .drawWithContent {
                drawContent()
                if (!enabled) drawRect(ArenaBackground, alpha = if (out) 0.6f else 0.25f)
            }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "換${name}上場，體力 ${side.hp}" },
    ) {
        Box(Modifier.size(50.dp, 43.dp).clipToBounds()) { Sprite(side.pet, Modifier.align(Alignment.TopCenter).requiredSize(64.dp).offset(y = 6.dp), mirror = true, dark = out) }
        Pixel(PixelIcon.valueOf(Battle.fighter(side.pet).element.name), Modifier.offset((-5).dp, (-5).dp))
        Canvas(Modifier.align(Alignment.BottomStart).size(50.dp, 8.dp)) {
            val p = 2.dp.toPx()
            drawRect(ArenaBackground)
            drawRect(Color(0xFF5CD86A), Offset(0f, p), Size(size.width * side.hp / side.max, size.height - p))
        }
    }
}

/** 對手還剩幾隻。 */
@Composable
private fun Pips(left: Int) = Row(
    Modifier.fillMaxWidth().padding(end = 9.dp, bottom = 3.dp).semantics { contentDescription = "對手還有 $left 隻" }, horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.End),
) {
    repeat(Battle.TEAM_SIZE) { i ->
        Canvas(Modifier.size(12.dp)) {
            val p = 2.dp.toPx()
            drawRect(ArenaBackground)
            drawRect(if (i < left) Gold else Color(0xFF4A3F6B), Offset(p, p), Size(size.width - p * 2, size.height - p * 2))
        }
    }
}

/** 名字、屬性和體力。 */
@Composable
private fun Life(side: Battle.Side, name: String) = Column(Modifier.fillMaxWidth()) {
    val element = Battle.fighter(side.pet).element
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Pixel(PixelIcon.valueOf(element.name), Modifier.semantics { contentDescription = "${element.nameZh}屬性" })
        Lined(name, Modifier.weight(1f), align = TextAlign.Start)
        Lined("${side.hp}")
    }
    val left = side.hp.toFloat() / side.max
    val hp by animateFloatAsState(left, tween(250), label = "體力")
    // 白色的慢一拍，看得出這次扣了多少。
    val ghost by animateFloatAsState(left, tween(500, delayMillis = 350), label = "剛扣的體力")
    val tones = when {
        left > 0.5f -> listOf(0xFFC8FFB0, 0xFF5CD86A, 0xFF2A9850)
        left > 0.2f -> listOf(0xFFFFF3A8, 0xFFFFC81E, 0xFFD98A00)
        else -> listOf(0xFFFFC0B0, 0xFFF04A38, 0xFFA82318)
    }.map { Color(it) }
    Canvas(
        Modifier.padding(start = 9.dp, end = 9.dp, top = 9.dp, bottom = 9.dp).fillMaxWidth().height(15.dp).framed(ArenaBackground)
            .semantics { contentDescription = "體力 ${side.hp}，最多 ${side.max}" },
    ) {
        val p = 3.dp.toPx()
        drawRect(Color.White, size = Size(size.width * ghost, size.height))
        listOf(0f to 1f, 1f to 2f, 3f to 2f).forEachIndexed { i, (top, tall) -> drawRect(tones[i], Offset(0f, top * p), Size(size.width * hp, tall * p)) }
        for (i in 1..(size.width / (p * 7)).toInt()) drawRect(ArenaBackground, Offset(i * p * 7 - p, 0f), Size(p, size.height), 0.5f)
    }
}

/** 對手先說下一招；要放絕招時變紅。演招式時先藏起來，位置留著才不會跳。 */
@Composable
private fun Plan(side: Battle.Side, move: Int, visible: Boolean) = Row(
    Modifier.wrapContentWidth(unbounded = true).then(if (visible) Modifier else Modifier.alpha(0f).clearAndSetSemantics {})
        .background(if (move == Battle.ULTIMATE) Danger else ArenaBackground.copy(alpha = 0.9f)).padding(start = 5.dp, end = 9.dp, top = 3.dp, bottom = 3.dp),
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
) {
    Pixel(movePixel(side.pet, move))
    Text("準備放${side.moveName(move)}", style = Small, maxLines = 1, softWrap = false)
}

@Composable
private fun RowScope.ResultKey(text: String, gold: Boolean, onClick: () -> Unit) = Box(
    Modifier.weight(1f).framed(if (gold) Gold else Violet).clickable(role = Role.Button, onClick = onClick).heightIn(min = 51.dp),
    contentAlignment = Alignment.Center,
) { Text(text, color = if (gold) Cocoa else Color.White) }

@Composable
private fun BoxScope.ResultPanel(result: Result, practice: Boolean, event: Boolean, prize: Outfit.Hat?, team: Boolean, more: Boolean, onBack: () -> Unit, onNext: () -> Unit, onAgain: () -> Unit) {
    val slam = remember { Animatable(2.4f) }
    LaunchedEffect(Unit) { slam.animateTo(1f, tween(350, easing = FastOutSlowInEasing)) }
    Column(
        Modifier.align(Alignment.TopCenter).widthIn(max = 440.dp).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                if (result.win) "勝利" else if (result.late) "時間到" else "再接再厲", style = pixelText(48, 54),
                color = if (result.win) Gold else Color.White, modifier = Modifier.scale(slam.value).padding(end = 12.dp),
            )
            if (result.win && !practice && !event && !team) StarRow(result.stars, 36.dp)
        }
        Text(
            when {
                result.win && event -> if (result.points > 0) "打贏大魔王，拿到 ${result.points} 點" + prize?.let { "和${it.labelZh}" }.orEmpty() else "又打贏大魔王了"
                result.win && result.points > 0 -> "第一次過關，拿到 ${result.points} 點"
                result.win -> if (practice) "贏了練習賽" else if (team) "贏了這一隊" else "這關過了"
                team -> "換個隊伍或順序，再來一次"
                practice -> "換個屬性再試試看"
                else -> "換個屬性或絕招，再來一次"
            },
            textAlign = TextAlign.Center,
        )
        // 外框畫在按鍵外面，留一點邊才不會被捲動的範圍切掉。
        Row(Modifier.padding(9.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            when {
                !result.win || practice || !more -> ResultKey("再打一次", gold = true, onAgain)
                else -> ResultKey("下一關", gold = true, onNext)
            }
            ResultKey(if (practice) "回大廳" else if (event) "離開" else if (team) "換隊伍" else "回地圖", gold = false, onBack)
        }
    }
}

/** 絕招卡上的動作，每種打法不一樣。和網頁版的 castStyle 一致。 */
private fun ultFrame(ult: Battle.Ult): Int = when (ult) {
    Battle.Ult.DRAIN -> battleFrame(BattlePose.WIN)
    Battle.Ult.PIERCE -> battleFrame(BattlePose.ATTACK)
    else -> battleFrame(BattlePose.CAST, 2)
}

/** 大廳的四張絕招卡，點一張就帶上；還沒學會的看得到要幾級。放在和對戰一樣的深色桌面上。 */
@Composable
internal fun UltDeck(pet: Mascot, worn: Battle.Ult, known: List<Battle.Ult>, onEquip: (Battle.Ult) -> Unit) {
    var look by remember(pet) { mutableStateOf<Battle.Ult?>(null) }
    val now = look ?: worn
    val names = Battle.fighter(pet).ults
    val land = fieldImages(Battle.fighter(pet).element).first()
    CompositionLocalProvider(LocalPixels provides rememberCardArt(remember(pet) { listOf(pet) }), LocalContentColor provides Color.White, LocalTextStyle provides Normal) {
        BoxWithConstraints(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(ArenaBackground)) {
            val unit = ((maxWidth - 44.dp) / 124).coerceIn(2.1.dp, 3.4.dp)
            Column(Modifier.fillMaxWidth().padding(top = 34.dp, bottom = 18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(30.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(unit * 2)) {
                    Battle.Ult.entries.forEachIndexed { i, ult ->
                        val locked = ult !in known
                        BattleCard(
                            unit, i - 1.5f, land, PixelIcon.GEM, names[i],
                            if (locked) "Lv.${ult.level} 學會" else if (ult == worn) "帶著" else ult.short,
                            cost = ult.cost, pet = pet, ult = ult, chosen = ult == now, locked = locked,
                        ) {
                            look = ult
                            if (!locked) onEquip(ult)
                        }
                    }
                }
                Column(Modifier.padding(horizontal = 20.dp).heightIn(min = 66.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(names[now.ordinal], color = Gold)
                    Text(now.text + if (now !in known) "。夥伴 Lv.${now.level} 或闖關 ${now.stars} 顆星就會" else "", textAlign = TextAlign.Center)
                }
            }
        }
    }
}
