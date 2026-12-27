package app.fitbite.feature.profile

import android.app.Activity
import android.content.Context
import android.graphics.BitmapFactory
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fitbite.core.data.MascotPreference
import app.fitbite.core.data.MascotRepository
import app.fitbite.core.data.RewardStore
import app.fitbite.core.designsystem.component.FitIcon
import app.fitbite.core.designsystem.component.FitIcons
import app.fitbite.core.designsystem.theme.FusionPixel
import app.fitbite.core.domain.Battle
import app.fitbite.core.domain.Rewards
import app.fitbite.core.mascot.pixelSheet
import app.fitbite.core.model.DayClock
import app.fitbite.core.model.Mascot
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 對戰畫面的底色。 */
val ArenaBackground = Color(0xFF221A3A)

private val Outline = Color(0xFF1A1230)
private val Cream = Color(0xFFFFF3D9)
private val Card = Color(0xFFEFE0C0)
private val Brown = Color(0xFF33241C)
private val Danger = Color(0xFFE0402F)

private fun pixelText(size: Int, line: Int) =
    TextStyle(fontFamily = FusionPixel, fontSize = size.sp, lineHeight = line.sp, fontSynthesis = FontSynthesis.None)

private val Small = pixelText(12, 15)
private val Normal = pixelText(18, 22)
private val Large = pixelText(24, 26)

/** 像素外框：四邊各推出一條線，四個角自然缺一格；裡面上緣亮、下緣暗。 */
private fun Modifier.pixelBox(fill: Color, line: Color = Outline, shade: Dp = 3.dp) = drawBehind {
    val p = 3.dp.toPx()
    drawRect(line, Offset(0f, -p), Size(size.width, size.height + p * 2))
    drawRect(line, Offset(-p, 0f), Size(size.width + p * 2, size.height))
    drawRect(fill)
    drawRect(Color.White, size = Size(size.width, p), alpha = 0.5f)
    drawRect(Color.Black, Offset(0f, size.height - shade.toPx()), Size(size.width, shade.toPx()), alpha = 0.18f)
}

/** 對戰。[rival] 是朋友的夥伴時是練習賽，不算關卡。 */
@Composable
fun ArenaRoute(stage: Int, rival: Battle.Rival?, onBack: () -> Unit, onNext: () -> Unit) {
    val context = LocalContext.current
    val store = remember { RewardStore.getInstance(context) }
    val state by store.state.collectAsStateWithLifecycle()
    val preference by remember { MascotRepository.getInstance(context).preference }
        .collectAsStateWithLifecycle<MascotPreference?>(initialValue = null)
    val pet = state.fighterOr((preference ?: return).mascot)
    DarkBars()
    ArenaScreen(
        pet = pet,
        foe = rival?.entrant ?: Battle.stageFoe(stage),
        foeName = rival?.let { "${it.name}的${it.pet.nameZh}" },
        stage = stage,
        practice = rival != null,
        rewards = state,
        today = DayClock.today().toEpochDay(),
        onSpend = { item -> store.update { it.spend(item) } },
        onWin = {
            val before = store.state.value
            // 同一關只算一次。
            if (rival == null && before.stage == stage - 1) store.update { it.clearStage(DayClock.today().toEpochDay()) }
            store.state.value.bonus - before.bonus
        },
        onBack = onBack,
        onNext = onNext,
    )
}

/** 對戰時整個畫面是深色，上下的系統列換成白色圖示。 */
@Composable
private fun DarkBars() {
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
private class Result(val win: Boolean, val points: Int)

/** 一場對戰演到哪裡：[battle] 是真正的狀態，[shown] 是畫面上已經演到的狀態。 */
@Stable
private class Stage(private val pet: Mascot, private val foe: Battle.Entrant, private val foeName: String) {
    private fun begin(rewards: Rewards.State) =
        Battle.start(Battle.Entrant(pet, rewards.stats.hp, rewards.stats.atk), foe, Random.nextInt(), rewards.worn)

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
    suspend fun play(turn: Pair<Battle.State, List<Battle.Event>>, onHit: (Battle.Move) -> Unit, onOver: (Boolean) -> Result) {
        busy = true
        for (event in turn.second) {
            val now = when (event) {
                is Battle.NextTurn -> {
                    shown = event.after
                    continue
                }
                is Battle.Move -> Act.Hit(event)
                is Battle.Used -> Act.Use(event)
            }
            line = say(event)
            at = 0f
            act = now
            run(0f, now.hit)
            shown = event.after
            if (event is Battle.Move && event.damage > 0) onHit(event)
            run(now.hit.toFloat(), now.end)
            act = null
        }
        battle = turn.first
        val won = turn.first.won
        if (won != null) {
            at = 0f
            act = Act.Finish
            run(0f, Act.Finish.end)
            act = null
            result = onOver(won)
        } else {
            line = if (turn.first.itemThisTurn) "還可以出招" else "換你出招"
        }
        busy = false
    }

    private fun say(event: Battle.Event): String = when (event) {
        is Battle.Used -> "使用${event.item.nameZh}"
        is Battle.Move -> (if (event.byMe) pet.nameZh else foeName) + "使出" + Battle.fighter(if (event.byMe) pet else foe.pet).moves[event.move]
        is Battle.NextTurn -> ""
    }
}

@Composable
fun ArenaScreen(
    pet: Mascot,
    foe: Battle.Entrant,
    stage: Int,
    rewards: Rewards.State,
    today: Long,
    foeName: String? = null,
    practice: Boolean = false,
    onSpend: (Battle.Item) -> Unit = {},
    onWin: () -> Int = { 0 },
    onBack: () -> Unit = {},
    onNext: () -> Unit = {},
) {
    val name = foeName ?: foe.pet.nameZh
    val fight = remember { Stage(pet, foe, name).also { it.reset(rewards, "${name}出現了") } }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var bag by remember { mutableStateOf(false) }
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
                onOver = { won -> Result(won, if (won) onWin() else 0) },
            )
        }
    }

    val element = Battle.fighter(pet).element
    val edge = Battle.matchup(element, Battle.fighter(foe.pet).element)
    val power = if (edge > 1) "剋對手" else if (edge < 1) "效果較差" else "${element.nameZh}屬性"
    fun attack(move: Int) {
        if (!fight.busy) play(Battle.takeTurn(battle, move))
    }
    CompositionLocalProvider(LocalContentColor provides Color.White, LocalTextStyle provides Normal) {
        Column(Modifier.fillMaxSize().background(ArenaBackground)) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val foeSpot = arenaSpots(maxWidth.value, maxHeight.value, foe.boss, LocalDensity.current.density).foe
                ArenaCanvas({ ArenaScene(fight.shown ?: shown, foe.boss, fight.act, fight.at) }, pet, foe.pet, Modifier.fillMaxSize())
                // 天空很亮的場地，上面的白字也要看得清楚。
                Box(Modifier.fillMaxWidth().height(60.dp).background(Brush.verticalGradient(listOf(ArenaBackground.copy(alpha = 0.75f), Color.Transparent))))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        IconButton(onClick = onBack) { FitIcon(FitIcons.ArrowLeft, description = "離開對戰") }
                        Text(if (practice) "練習賽" else "第 $stage 關")
                        if (foe.boss) Text("關主", style = Small, color = Brown, modifier = Modifier.pixelBox(Gold).padding(horizontal = 8.dp, vertical = 5.dp))
                    }
                    Row(
                        Modifier.align(Alignment.CenterHorizontally).widthIn(max = 640.dp).fillMaxWidth().padding(start = 13.dp, end = 13.dp, top = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Plate(shown.me, pet.nameZh, mine = true)
                        Column(Modifier.pixelBox(Gold).padding(horizontal = 7.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("回合", style = Small, color = Brown)
                            Text("${shown.turn}", style = Large, color = Brown)
                        }
                        Plate(shown.foe, name, mine = false)
                    }
                }
                if (fight.result == null && !fight.busy) Intent(foe.pet, battle.next, foeSpot)
            }
            Box(Modifier.fillMaxWidth().height(6.dp).drawBehind {
                drawRect(Outline)
                drawRect(Color(0xFF4A3A78), Offset(0f, size.height / 2))
            })
            // 固定高度，打完換成結果時畫面不會跳。
            Box(Modifier.align(Alignment.CenterHorizontally).widthIn(max = 560.dp).fillMaxWidth().padding(15.dp)) {
                val result = fight.result
                Column(
                    Modifier.alpha(if (result == null) 1f else 0f).then(if (result == null) Modifier else Modifier.clearAndSetSemantics {}),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        fight.line, color = Brown,
                        modifier = Modifier.fillMaxWidth().pixelBox(Cream).padding(horizontal = 12.dp, vertical = 10.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    )
                    if (bag) {
                        mine.chunked(2).forEach { pair ->
                            Keys {
                                pair.forEach { item ->
                                    PixelKey(enabled = !fight.busy, onClick = {
                                        if (!fight.busy) {
                                            onSpend(item)
                                            play(Battle.useItem(battle, item))
                                        }
                                    }) { KeyFace(itemIcon(item), "${item.nameZh} ×${rewards.items[item]}", item.text) }
                                }
                                if (pair.size == 1) Box(Modifier.weight(1f))
                            }
                        }
                    } else {
                        Keys {
                            for (i in Battle.BASIC..Battle.HELP) {
                                val own = i == Battle.ELEMENTAL
                                PixelKey(enabled = !fight.busy && battle.canUse(i), fill = if (own) tones(element).deep else Card, onClick = { attack(i) }) {
                                    KeyFace(
                                        moveIcon(pet, i), Battle.fighter(pet).moves[i],
                                        if (own) power else if (i == Battle.BASIC) "回復能量" else Battle.fighter(pet).trait.short, cost = Battle.cost(pet, i),
                                    )
                                }
                            }
                        }
                    }
                    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        if (!practice) PixelKey(
                            enabled = !fight.busy && battle.canItem && mine.isNotEmpty(), fill = if (bag) Gold else Card,
                            modifier = Modifier.width(66.dp).fillMaxHeight(), onClick = { bag = !bag },
                        ) {
                            FitIcon(FitIcons.BackpackFill, Modifier.size(24.dp))
                            Text(if (bag) "收起" else "道具", style = Small, maxLines = 1)
                        }
                        Finisher(
                            Battle.fighter(pet).moves[Battle.ULTIMATE], "絕招 · $power", shown.me.energy, tones(element).deep,
                            enabled = !fight.busy && battle.canUse(Battle.ULTIMATE), Modifier.weight(1f).fillMaxHeight(),
                        ) { attack(Battle.ULTIMATE) }
                    }
                }
                if (result != null) {
                    ResultPanel(
                        result, practice, more = rewards.chances(today) > 0, onBack = onBack, onNext = onNext,
                        onAgain = { fight.reset(rewards, "再來一次") },
                    )
                }
            }
        }
    }
}

/** 場地。[scene] 在畫的時候才讀，換格不會重新排版。 */
@Composable
internal fun ArenaCanvas(scene: () -> ArenaScene, me: Mascot, foe: Mascot, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val calm = remember { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
    var images by remember { mutableStateOf(emptyMap<Int, ImageBitmap>()) }
    var ms by remember { mutableFloatStateOf(0f) }
    val measurer = rememberTextMeasurer(cacheSize = 16)
    val painter = remember(images) { ArenaPainter(images, measurer, Large) }
    LaunchedEffect(me, foe) {
        val all = setOf(pixelSheet(me), pixelSheet(foe)) + fieldImages(Battle.fighter(foe).element)
        images = withContext(Dispatchers.Default) { all.associateWith { decode(context, it) } }
    }
    LaunchedEffect(Unit) {
        val start = withInfiniteAnimationFrameNanos { it }
        while (true) withInfiniteAnimationFrameNanos { ms = (it - start) / 1e6f }
    }
    Canvas(modifier.clipToBounds()) { with(painter) { arena(scene(), ms, calm) } }
}

private fun decode(context: Context, res: Int): ImageBitmap =
    BitmapFactory.decodeResource(context.resources, res, BitmapFactory.Options().apply { inScaled = false }).asImageBitmap()

/** 名字、屬性、體力與能量；對手那邊左右相反。 */
@Composable
private fun RowScope.Plate(side: Battle.Side, name: String, mine: Boolean) {
    val element = Battle.fighter(side.pet).element
    Column(Modifier.weight(1f).pixelBox(Cream).padding(horizontal = 10.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            val badge: @Composable () -> Unit = {
                Box(Modifier.size(20.dp).background(tones(element).deep), contentAlignment = Alignment.Center) {
                    FitIcon(elementIcon(element), Modifier.size(14.dp), tint = Color.White, description = "${element.nameZh}屬性")
                }
            }
            if (mine) badge()
            Text(
                name, color = Brown, maxLines = 1, overflow = TextOverflow.Ellipsis,
                textAlign = if (mine) TextAlign.Start else TextAlign.End, modifier = Modifier.weight(1f),
            )
            if (!mine) badge()
        }
        val left = side.hp.toFloat() / side.max
        val hp by animateFloatAsState(left, tween(250), label = "體力")
        // 白色的慢一拍，看得出這次扣了多少。
        val ghost by animateFloatAsState(left, tween(500, delayMillis = 350), label = "剛扣的體力")
        val (light, dark) = when {
            left > 0.5f -> Color(0xFFA6F08C) to Color(0xFF4FB85A)
            left > 0.2f -> Color(0xFFFFE88A) to Color(0xFFEFB01E)
            else -> Color(0xFFFF9C84) to Danger
        }
        Canvas(Modifier.fillMaxWidth().height(12.dp).semantics { contentDescription = "體力 ${side.hp}，最多 ${side.max}" }) {
            val p = 3.dp.toPx()
            val room = size.width - p * 2
            fun bar(part: Float, color: Color, top: Float, tall: Float) {
                if (part > 0) drawRect(color, Offset(if (mine) p else size.width - p - room * part, top), Size(room * part, tall))
            }
            drawRect(Brown)
            bar(ghost, Color.White, p, p * 2)
            bar(hp, light, p, p)
            bar(hp, dark, p * 2, p)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Gems(side.energy, Battle.MAX_ENERGY, Modifier.semantics { contentDescription = "能量 ${side.energy}" })
            Text("${side.hp}", color = Brown, textAlign = TextAlign.End, maxLines = 1, softWrap = false, modifier = Modifier.weight(1f))
        }
    }
}

/** 一格一格的能量，[on] 格是亮的。 */
@Composable
private fun Gems(on: Int, all: Int, modifier: Modifier = Modifier, wide: Dp = 9.dp, tall: Dp = 9.dp) {
    if (all == 0) return
    Canvas(modifier.size(width = wide * all + 3.dp * (all - 1), height = tall)) {
        val band = Size(wide.toPx(), size.height / 3)
        for (i in 0 until all) {
            val x = i * (wide + 3.dp).toPx()
            if (i < on) {
                listOf(Color(0xFFFFF3A8), Color(0xFFFFC81E), Color(0xFFD98A00)).forEachIndexed { k, color -> drawRect(color, Offset(x, band.height * k), band) }
            } else {
                drawRect(Color.Black, Offset(x, 0f), Size(band.width, size.height), alpha = 0.22f)
            }
        }
    }
}

/** 對手頭上的泡泡，先說下一招；要放絕招時變紅。頭上放不下就放到兩隻中間。 */
@Composable
private fun Intent(pet: Mascot, move: Int, spot: Spot) {
    val danger = move == Battle.ULTIMATE
    val fill = if (danger) Danger else Cream
    val head = spot.foot - spot.s * 0.76f
    val above = head > 200
    Column(
        Modifier
            .layout { measurable, limits ->
                val it = measurable.measure(limits.copy(minWidth = 0, minHeight = 0))
                val x = if (above) spot.x.dp.roundToPx() - it.width / 2 else (limits.maxWidth - it.width) / 2
                val y = if (above) (head - 14).dp.roundToPx() - it.height else 140.dp.roundToPx()
                layout(limits.maxWidth, limits.maxHeight) { it.place(x.coerceIn(0, maxOf(0, limits.maxWidth - it.width - 6.dp.roundToPx())), y) }
            }
            .pixelBox(fill)
            .drawBehind {
                if (!above) return@drawBehind
                val p = 3.dp.toPx()
                val x = size.width / 2 - p * 2
                drawRect(Outline, Offset(x - p, size.height), Size(p * 6, p * 2))
                drawRect(fill, Offset(x, size.height), Size(p * 4, p * 2))
                drawRect(Outline, Offset(x, size.height + p * 2), Size(p * 4, p))
            }
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        val color = if (danger) Color.White else Brown
        Text("下一招", style = Small, color = color)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            FitIcon(moveIcon(pet, move), Modifier.size(18.dp), tint = color)
            Text(Battle.fighter(pet).moves[move], color = color, maxLines = 1, softWrap = false)
        }
    }
}

/** 一排一樣寬、一樣高的按鍵。 */
@Composable
private fun Keys(content: @Composable RowScope.() -> Unit) =
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(14.dp), content = content)

@Composable
private fun RowScope.PixelKey(enabled: Boolean, onClick: () -> Unit, fill: Color = Card, content: @Composable ColumnScope.() -> Unit) =
    PixelKey(enabled, onClick, Modifier.weight(1f).fillMaxHeight(), fill, content)

@Composable
private fun PixelKey(enabled: Boolean, onClick: () -> Unit, modifier: Modifier, fill: Color = Card, content: @Composable ColumnScope.() -> Unit) {
    CompositionLocalProvider(LocalContentColor provides if (fill == Card || fill == Gold) Brown else Color.White) {
        Column(
            modifier
                .dimmed(!enabled)
                .pixelBox(fill, shade = 6.dp)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .heightIn(min = 54.dp)
                .padding(start = 6.dp, end = 6.dp, top = 10.dp, bottom = 13.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically),
            content = content,
        )
    }
}

/** 還不能按的時候蓋暗。 */
private fun Modifier.dimmed(on: Boolean) = drawWithContent {
    drawContent()
    val p = 3.dp.toPx()
    if (on) drawRect(ArenaBackground, Offset(-p, -p), Size(size.width + p * 2, size.height + p * 2), alpha = 0.55f)
}

@Composable
private fun ColumnScope.KeyFace(icon: Int, title: String, text: String, cost: Int = 0) {
    FitIcon(icon, Modifier.size(28.dp))
    Text(title, textAlign = TextAlign.Center)
    Text(text, style = Small, textAlign = TextAlign.Center)
    Gems(cost, cost, Modifier.semantics { contentDescription = "能量 $cost" })
}

/** 絕招：能量集滿才能放，可以放的時候外框閃金色。 */
@Composable
private fun Finisher(name: String, text: String, energy: Int, fill: Color, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    var lit by remember { mutableStateOf(false) }
    LaunchedEffect(enabled) {
        lit = enabled
        if (enabled) {
            val start = withInfiniteAnimationFrameNanos { it }
            while (true) withInfiniteAnimationFrameNanos { lit = (it - start) / 450_000_000L % 2 == 0L }
        }
    }
    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Row(
            modifier
                .dimmed(!enabled)
                .pixelBox(fill, line = if (lit) Gold else Outline, shade = 6.dp)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FitIcon(FitIcons.CrownSimpleFill, Modifier.size(28.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(name)
                Text(text, style = Small)
            }
            Gems(energy, Battle.MAX_ENERGY, Modifier.semantics { contentDescription = "能量 $energy" }, wide = 10.dp, tall = 18.dp)
        }
    }
}

@Composable
private fun BoxScope.ResultPanel(result: Result, practice: Boolean, more: Boolean, onBack: () -> Unit, onNext: () -> Unit, onAgain: () -> Unit) {
    val slam = remember { Animatable(2.4f) }
    LaunchedEffect(Unit) { slam.animateTo(1f, tween(350, easing = FastOutSlowInEasing)) }
    Column(
        Modifier.matchParentSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
    ) {
        Text(
            if (result.win) "勝利" else "再接再厲", style = pixelText(48, 54),
            color = if (result.win) Gold else Color.White, modifier = Modifier.scale(slam.value),
        )
        Text(
            when {
                result.win && result.points > 0 -> "拿到 ${result.points} 點"
                result.win -> if (practice) "贏了練習賽" else "這關過了"
                practice -> "換個屬性再試試看"
                else -> "輸了不扣次數。換個屬性，或帶點道具再來"
            },
            textAlign = TextAlign.Center,
        )
        // 外框畫在按鍵外面，留一點邊才不會被捲動的範圍切掉。
        Row(Modifier.padding(3.dp).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            when {
                !result.win || practice -> PixelKey(true, onAgain, Gold) { Text("再打一次") }
                more -> PixelKey(true, onNext, Gold) { Text("下一關") }
            }
            PixelKey(true, onBack, if (result.win && !practice && !more) Gold else Card) { Text("回大廳") }
        }
    }
}
