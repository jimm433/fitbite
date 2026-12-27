package app.fitbite.feature.profile

import android.app.Activity
import android.content.Context
import android.graphics.BitmapFactory
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fitbite.core.data.MascotPreference
import app.fitbite.core.data.MascotRepository
import app.fitbite.core.data.RewardStore
import app.fitbite.core.designsystem.component.FitIcon
import app.fitbite.core.designsystem.component.FitIcons
import app.fitbite.core.designsystem.component.isLargeText
import app.fitbite.core.domain.Battle
import app.fitbite.core.domain.Rewards
import app.fitbite.core.mascot.battleFrames
import app.fitbite.core.model.DayClock
import app.fitbite.core.model.Mascot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

/** 對戰畫面的底色。 */
val ArenaBackground = Color(0xFF0B0A18)
private val Glass = Color(0xE014102A)
private val Edge = Color.White.copy(alpha = 0.18f)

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

    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Column(Modifier.fillMaxSize().background(ArenaBackground)) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                ArenaCanvas({ ArenaScene(fight.shown ?: shown, foe.boss, fight.act, fight.at) }, pet, foe.pet, Modifier.fillMaxSize())
                // 天空很亮的場地，上面的白字也要看得清楚。
                Box(Modifier.fillMaxWidth().height(72.dp).background(Brush.verticalGradient(listOf(ArenaBackground.copy(alpha = 0.7f), Color.Transparent))))
                Row(Modifier.fillMaxWidth().padding(end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { FitIcon(FitIcons.ArrowLeft, description = "離開對戰") }
                    Text(
                        if (practice) "練習賽" else "第 $stage 關" + if (foe.boss) "　關主" else "",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Text("第 ${shown.turn} 回合", style = MaterialTheme.typography.labelMedium)
                }
                Column(
                    Modifier.align(Alignment.TopStart).padding(start = 12.dp, top = 52.dp).fillMaxWidth(0.48f).widthIn(max = 230.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Plate(shown.foe, name)
                    if (fight.result == null) Intent(foe.pet, battle.next)
                }
                Box(
                    Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = 14.dp).fillMaxWidth(0.48f).widthIn(max = 230.dp),
                ) { Plate(shown.me, pet.nameZh) }
            }
            // 固定高度，打完換成結果時畫面不會跳。
            Box(Modifier.align(Alignment.CenterHorizontally).widthIn(max = 560.dp).fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 14.dp)) {
                val result = fight.result
                Column(
                    Modifier.alpha(if (result == null) 1f else 0f).then(if (result == null) Modifier else Modifier.clearAndSetSemantics {}),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(Modifier.heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            fight.line,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
                        )
                        if (!practice) BagButton(bag, enabled = !fight.busy && battle.canItem && mine.isNotEmpty()) { bag = !bag }
                    }
                    if (bag) {
                        Tiles(mine) { item ->
                            Tile(itemIcon(item), "${item.nameZh} ×${rewards.items[item]}", item.text, enabled = !fight.busy) {
                                if (!fight.busy) {
                                    onSpend(item)
                                    play(Battle.useItem(battle, item))
                                }
                            }
                        }
                    } else {
                        val f = Battle.fighter(pet)
                        val edge = Battle.matchup(f.element, Battle.fighter(foe.pet).element)
                        Tiles((0..3).toList()) { i ->
                            val own = i == Battle.ELEMENTAL || i == Battle.ULTIMATE
                            val text = when {
                                own && edge > 1 -> "剋對手"
                                own && edge < 1 -> "效果較差"
                                own -> "${f.element.nameZh}屬性"
                                i == Battle.BASIC -> "回復能量"
                                else -> f.trait.text
                            }
                            Tile(
                                moveIcon(pet, i), f.moves[i], text, enabled = !fight.busy && battle.canUse(i),
                                tones = if (own) tones(f.element) else null, cost = Battle.cost(pet, i), glowing = i == Battle.ULTIMATE,
                            ) { if (!fight.busy) play(Battle.takeTurn(battle, i)) }
                        }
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
    val style = MaterialTheme.typography.titleLarge
    val painter = remember(images, style) { ArenaPainter(images, measurer, style) }
    LaunchedEffect(me, foe) {
        val all = battleFrames(me) + battleFrames(foe) + fieldImages(Battle.fighter(foe).element)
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

/** 名字、屬性、體力與能量。 */
@Composable
private fun Plate(side: Battle.Side, name: String) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().background(Glass, shape).border(1.5.dp, Edge, shape).padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            ElementTag(Battle.fighter(side.pet).element)
        }
        val left = side.hp.toFloat() / side.max
        val hp by animateFloatAsState(left, tween(250), label = "體力")
        // 白色的慢一拍，看得出這次扣了多少。
        val ghost by animateFloatAsState(left, tween(500, delayMillis = 350), label = "剛扣的體力")
        val color by animateColorAsState(if (left > 0.5f) Color(0xFF6FE07A) else if (left > 0.2f) Gold else Color(0xFFFF5A4D), label = "體力顏色")
        Canvas(Modifier.fillMaxWidth().height(10.dp).semantics { contentDescription = "體力 ${side.hp}，最多 ${side.max}" }) {
            val r = CornerRadius(size.height / 2)
            drawRoundRect(Color.White.copy(alpha = 0.15f), cornerRadius = r)
            if (ghost > 0) drawRoundRect(Color.White, size = Size(size.width * ghost, size.height), cornerRadius = r)
            if (hp > 0) drawRoundRect(color, size = Size(size.width * hp, size.height), cornerRadius = r)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(width = 82.dp, height = 8.dp).semantics { contentDescription = "能量 ${side.energy}" }) {
                val lean = 2.dp.toPx()
                val cell = 13.dp.toPx()
                for (i in 0 until Battle.MAX_ENERGY) {
                    val x = i * 17.dp.toPx()
                    val bar = Path().apply {
                        moveTo(x + lean, 0f)
                        lineTo(x + cell, 0f)
                        lineTo(x + cell - lean, size.height)
                        lineTo(x, size.height)
                        close()
                    }
                    drawPath(bar, if (i < side.energy) Color(0xFFFFE14D) else Color.White.copy(alpha = 0.15f))
                }
            }
            Text("${side.hp} / ${side.max}", fontSize = 12.sp, textAlign = TextAlign.End, maxLines = 1, softWrap = false, modifier = Modifier.weight(1f))
        }
    }
}

/** 對手下一招會先亮出來；要放絕招時變紅。 */
@Composable
private fun Intent(pet: Mascot, move: Int) {
    Column(
        Modifier.background(if (move == Battle.ULTIMATE) Color(0xFFC62828) else Glass, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text("對手下一招", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            FitIcon(moveIcon(pet, move), Modifier.size(16.dp))
            Text(Battle.fighter(pet).moves[move], style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun BagButton(open: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.42f)
            .clip(CircleShape)
            .background(if (open) Color.White else Color.White.copy(alpha = 0.12f))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        val color = if (open) Ink else Color.White
        FitIcon(FitIcons.BackpackFill, Modifier.size(20.dp), tint = color)
        Text("道具", style = MaterialTheme.typography.labelLarge, color = color)
    }
}

/** 兩個一排的格子，同一排一樣高。 */
@Composable
private fun <T> Tiles(all: List<T>, tile: @Composable RowScope.(T) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        all.chunked(2).forEach { row ->
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { tile(it) }
                if (row.size == 1) Box(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun RowScope.Tile(
    icon: Int, title: String, text: String, enabled: Boolean, tones: Tones? = null, cost: Int = 0, glowing: Boolean = false, onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    val ready = glowing && enabled && tones != null
    Box(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .drawBehind {
                // 絕招可以放時，外圍亮起來。
                if (ready && tones != null) for (i in 1..4) {
                    val out = i * 2.5.dp.toPx()
                    drawRoundRect(tones.main, Offset(-out, -out), Size(size.width + out * 2, size.height + out * 2), CornerRadius(18.dp.toPx() + out), alpha = 0.16f)
                }
            }
            .alpha(if (enabled) 1f else 0.42f)
            .clip(shape)
            .background(tones?.deep ?: Color(0xFF2B2646))
            .border(if (ready) 2.5.dp else 1.5.dp, tones?.main ?: Edge, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 72.dp),
    ) {
        Column(
            Modifier.align(Alignment.CenterStart).padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                Modifier.padding(end = if (cost > 0) 20.dp else 0.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (!isLargeText()) FitIcon(icon, Modifier.size(20.dp))
                Text(title, style = MaterialTheme.typography.titleSmall)
            }
            Text(text, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.88f))
        }
        if (cost > 0) CostDot(cost)
    }
}

@Composable
private fun BoxScope.CostDot(cost: Int) {
    Box(
        Modifier.align(Alignment.TopEnd).padding(8.dp).size(22.dp).background(Color(0xFFFFE14D), CircleShape).semantics { contentDescription = "能量 $cost" },
        contentAlignment = Alignment.Center,
    ) { Text("$cost", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.clearAndSetSemantics {}) }
}

@Composable
private fun BoxScope.ResultPanel(result: Result, practice: Boolean, more: Boolean, onBack: () -> Unit, onNext: () -> Unit, onAgain: () -> Unit) {
    val slam = remember { Animatable(2.4f) }
    LaunchedEffect(Unit) { slam.animateTo(1f, tween(350, easing = FastOutSlowInEasing)) }
    Column(
        Modifier.matchParentSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Text(
            if (result.win) "勝利" else "再接再厲",
            fontSize = 44.sp, lineHeight = 48.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic,
            color = if (result.win) Gold else Color.White,
            modifier = Modifier.scale(slam.value),
        )
        Text(
            when {
                result.win && result.points > 0 -> "拿到 ${result.points} 點"
                result.win -> if (practice) "贏了練習賽" else "這關過了"
                practice -> "換個屬性再試試看"
                else -> "輸了不扣次數。換個屬性，或帶點道具再來"
            },
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            when {
                !result.win || practice -> ArenaButton("再打一次", onAgain, Modifier.weight(1f))
                more -> ArenaButton("下一關", onNext, Modifier.weight(1f))
            }
            ArenaButton("回大廳", onBack, Modifier.weight(1f), quiet = !result.win || practice || more)
        }
    }
}
