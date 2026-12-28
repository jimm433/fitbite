package app.fitbite.feature.profile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.fitbite.core.data.MascotPreference
import app.fitbite.core.data.MascotRepository
import app.fitbite.core.data.OutfitStore
import app.fitbite.core.data.PetEventStore
import app.fitbite.core.data.RewardStore
import app.fitbite.core.designsystem.component.BackHeader
import app.fitbite.core.designsystem.component.FitIcon
import app.fitbite.core.designsystem.component.FitIcons
import app.fitbite.core.designsystem.component.GroupCard
import app.fitbite.core.designsystem.component.PillButton
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.domain.Battle
import app.fitbite.core.domain.PetEvent
import app.fitbite.core.domain.Rewards
import app.fitbite.core.mascot.EggIdle
import app.fitbite.core.mascot.mascotPortrait
import app.fitbite.core.model.Coat
import app.fitbite.core.model.DayClock
import app.fitbite.core.model.Mascot
import app.fitbite.core.mascot.BattlePose
import app.fitbite.core.mascot.PixelSize
import app.fitbite.core.mascot.battleFrame
import app.fitbite.core.mascot.pixelSheet
import app.fitbite.core.model.nameIn
import app.fitbite.core.model.rarity
import app.fitbite.core.model.of
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** 「寵物對戰」大廳：下一關是誰、派誰上場、招式和屬性相剋，朋友的夥伴可以拿來練習。 */
@Composable
fun BattleRoute(
    rivals: List<Battle.Rival>,
    onBack: () -> Unit,
    onFight: (Int) -> Unit,
    onOpenMap: () -> Unit,
    onOpenTeam: () -> Unit,
    onPractice: (Battle.Rival) -> Unit,
    onRaid: (PetEvent) -> Unit,
    onOpenShop: () -> Unit,
    onOpenEgg: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val store = remember { RewardStore.getInstance(context) }
    val state by store.state.collectAsStateWithLifecycle()
    val preference by remember { MascotRepository.getInstance(context).preference }.collectAsStateWithLifecycle(MascotPreference())
    val level = rememberPetLevel() ?: 1
    val events by remember { PetEventStore.getInstance(context) }.events.collectAsStateWithLifecycle()
    val today = DayClock.today().toEpochDay()
    val wardrobe = remember { OutfitStore.getInstance(context) }
    WithCoats { Box(modifier.fillMaxSize()) {
        BattleScreen(
            state = state,
            mascot = preference.mascot,
            level = level,
            onEquip = { pet, ult -> store.update { it.equip(pet, ult) } },
            rivals = rivals,
            onBack = onBack,
            onFight = { onFight(minOf(state.stage + 1, Battle.LAST_STAGE)) },
            onOpenMap = onOpenMap,
            onOpenTeam = onOpenTeam,
            onPractice = onPractice,
            raids = events.filter { it.kind == PetEvent.Kind.BOSS && it.on(today) },
            onRaid = onRaid,
            onChoose = { pet, coat ->
                store.update { it.copy(fighter = pet) }
                wardrobe.wear(wardrobe.outfit.value.with(pet, coat))
            },
            onOpenShop = onOpenShop,
            onOpenEgg = onOpenEgg,
        )
    } }
}

@Composable
fun BattleScreen(
    state: Rewards.State,
    mascot: Mascot,
    level: Int = 1,
    onEquip: (Mascot, Battle.Ult) -> Unit = { _, _ -> },
    rivals: List<Battle.Rival> = emptyList(),
    onBack: () -> Unit = {},
    onFight: () -> Unit = {},
    onOpenMap: () -> Unit = {},
    onOpenTeam: () -> Unit = {},
    onPractice: (Battle.Rival) -> Unit = {},
    raids: List<PetEvent> = emptyList(),
    onRaid: (PetEvent) -> Unit = {},
    onChoose: (Mascot, Coat?) -> Unit = { _, _ -> },
    onOpenShop: () -> Unit = {},
    onOpenEgg: () -> Unit = {},
) {
    val me = state.fighterOr(mascot)
    val stage = minOf(state.stage + 1, Battle.LAST_STAGE)
    Column(Modifier.fillMaxSize()) {
        BackHeader("寵物對戰", onBack) { PillButton("${state.points} 點", onOpenShop) }
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Versus(me, stage, cleared = state.stage >= Battle.LAST_STAGE, onFight, onOpenMap)
            raids.forEach { raid ->
                val won = raid.id in state.claimed
                Banner("限時大魔王", if (won) "打贏過了，活動期間還可以再打" else "打贏${raid.pet.nameZh}拿 ${raid.prizeZh}", { onRaid(raid) }) {
                    PixelPet(raid.pet, mine = false, Modifier.size(64.dp))
                }
            }
            Banner("三對三", "派三隻上場，隨時換人", onOpenTeam) {
                Row(horizontalArrangement = Arrangement.spacedBy((-26).dp)) {
                    state.teamOr(me).forEach { PixelPet(it, mine = true, Modifier.size(64.dp).scale(scaleX = -1f, scaleY = 1f)) }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("派誰上場")
                PetPicker(state, me, onChoose, onOpenEgg)
            }
            GroupCard {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row {
                        Stat("體力", state.stats.hp)
                        Stat("攻擊", state.stats.atk)
                    }
                    Hint("喝水達標每多一天，體力加 3。記錄三餐的小任務每完成 5 件，攻擊加 1。每隻夥伴共用。")
                    Moves(me)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("帶哪個絕招")
                UltDeck(me, state.ultOf(me, level), Battle.Ult.entries.filter { state.knows(it, level) }) { onEquip(me, it) }
                Hint("夥伴等級看你記錄了幾天，和吃多少沒有關係。")
            }
            GroupCard {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("屬性相剋", style = MaterialTheme.typography.titleMedium)
                    ElementRing()
                    Hint("箭頭指到的會被剋。剋到對手傷害多 40%，被剋的少 25%，只有屬性技和絕招會算。")
                }
            }
            if (rivals.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel("和朋友的夥伴練習")
                    GroupCard { Column { rivals.forEach { RivalRow(it) { onPractice(it) } } } }
                    Hint("練習不限次數，沒有點數，也不能用道具。朋友的夥伴由手機代打。")
                }
            }
        }
    }
}

@Composable
internal fun Hint(text: String) = Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

/** 下一關的對戰海報，左右兩色是兩邊的屬性。 */
@Composable
private fun Versus(me: Mascot, stage: Int, cleared: Boolean, onFight: () -> Unit, onOpenMap: () -> Unit) {
    val foe = remember(stage) { Battle.stageFoe(stage) }
    val a = tones(Battle.fighter(me).element).deep
    val b = tones(Battle.fighter(foe.pet).element).deep
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(b)
            .drawBehind {
                val lean = size.height * 0.2f
                val mid = size.width / 2
                val mine = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(mid + lean, 0f)
                    lineTo(mid - lean, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(mine, a)
                drawLine(Color.White, Offset(mid + lean, 0f), Offset(mid - lean, size.height), 3.dp.toPx())
                drawRect(Color(0xFF0B0A18), alpha = 0.5f)
            }
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stageName(stage), style = MaterialTheme.typography.titleLarge, color = Color.White)
            if (foe.boss) {
                Text(
                    "關主",
                    style = MaterialTheme.typography.labelLarge,
                    color = Ink,
                    modifier = Modifier.background(Gold, RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 2.dp),
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Contender(me, flip = true)
            Text("VS", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic)
            Contender(foe.pet, flip = false)
        }
        val attack = Battle.matchup(Battle.fighter(me).element, Battle.fighter(foe.pet).element)
        if (attack > 1) Text("屬性有利", style = MaterialTheme.typography.labelLarge, color = Color(0xFFB6FF9C))
        if (attack < 1) Text("屬性不利", style = MaterialTheme.typography.labelLarge, color = Color(0xFFFFC0B3))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ArenaButton("開始對戰", onFight, Modifier.weight(1f))
            ArenaButton("闖關地圖", onOpenMap, Modifier.weight(1f), fill = Ink, color = Color.White)
        }
        val rule = Battle.stageRule(stage)
        val note = when {
            rule != null -> "${rule.nameZh}：${rule.text}"
            cleared -> "全部過關了，可以再打一次拿星星"
            else -> "第一次過關拿 ${Battle.winPoints(stage)} 點"
        }
        Text(note, style = MaterialTheme.typography.bodyMedium, color = Color.White)
    }
}

/** 三對三和大魔王的入口，[pets] 是站在左邊的夥伴。 */
@Composable
private fun Banner(title: String, text: String, onClick: () -> Unit, pets: @Composable () -> Unit) = Row(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(ArenaBackground).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
) {
    pets()
    Column {
        Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
        Text(text, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFD8C8FF))
    }
}

@Composable
private fun RowScope.Contender(pet: Mascot, flip: Boolean) {
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        PixelPet(pet, mine = flip, Modifier.size(128.dp).scale(scaleX = if (flip) -1f else 1f, scaleY = 1f))
        Text(if (flip) pet.nameIn(LocalCoats.current) else pet.nameZh, style = MaterialTheme.typography.titleMedium, color = Color.White)
        ElementTag(Battle.fighter(pet).element)
    }
}

/** 站著的像素夥伴。 */
@Composable
private fun PixelPet(pet: Mascot, mine: Boolean, modifier: Modifier) {
    val sheet = ImageBitmap.imageResource(if (mine) pixelSheet(pet, LocalCoats.current) else pixelSheet(pet))
    val painter = remember(sheet) {
        val size = PixelSize.BIG
        BitmapPainter(sheet, IntOffset(battleFrame(BattlePose.IDLE) * size.cells, size.top), IntSize(size.cells, size.cells), FilterQuality.None)
    }
    Image(painter, contentDescription = null, modifier = modifier)
}

@Composable
internal fun ElementTag(element: Battle.Element) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier.background(tones(element).deep, RoundedCornerShape(10.dp)).padding(start = 6.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
    ) {
        FitIcon(elementIcon(element), Modifier.size(14.dp), tint = Color.White)
        Text(element.nameZh, style = MaterialTheme.typography.labelMedium, color = Color.White)
    }
}

/** 選夥伴的格子，異色排在原本那隻後面；領了蛋還沒孵時最後一格是蛋。 */
@Composable
private fun PetPicker(state: Rewards.State, chosen: Mascot, onChoose: (Mascot, Coat?) -> Unit, onOpenEgg: () -> Unit) {
    val shape = MaterialTheme.shapes.medium
    val worn = LocalCoats.current
    val cells: List<Pair<Mascot?, Coat?>> =
        state.pets.flatMap { pet -> listOf(pet to null) + state.coats.filter { it.pet == pet }.map { pet to it } } + if (state.eggs.isNotEmpty()) listOf(null to null) else emptyList()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        cells.chunked(3).forEach { row ->
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (pet, coat) ->
                    val on = pet == chosen && coat == worn.of(chosen)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(shape)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .border(2.dp, if (on) MaterialTheme.colorScheme.primary else Color.Transparent, shape)
                            .then(
                                if (pet == null) Modifier.clickable(onClick = onOpenEgg)
                                else Modifier.selectable(on, role = Role.RadioButton) { onChoose(pet, coat) },
                            )
                            .padding(vertical = 10.dp),
                    ) {
                        Image(painterResource(pet?.let { mascotPortrait(it, setOfNotNull(coat)) } ?: EggIdle.first().first), null, Modifier.size(60.dp))
                        Text(coat?.nameZh ?: pet?.nameZh ?: "還在蛋裡", style = MaterialTheme.typography.labelLarge)
                        if (pet != null) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                ElementTag(Battle.fighter(pet).element)
                                RarityTag(pet.rarity)
                            }
                        }
                    }
                }
                repeat(3 - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun RowScope.Stat(label: String, value: Int) {
    Column(Modifier.weight(1f)) {
        Hint(label)
        Text("$value", style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
private fun Moves(pet: Mascot) {
    val f = Battle.fighter(pet)
    Column {
        f.moves.forEachIndexed { i, name ->
            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            ) {
                val own = i == Battle.ELEMENTAL
                Box(
                    Modifier.size(36.dp).background(if (own) tones(f.element).deep else MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) { FitIcon(moveIcon(pet, i), Modifier.size(18.dp), tint = if (own) Color.White else MaterialTheme.colorScheme.onSurface) }
                Column(Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleMedium)
                    Hint(
                        when (i) {
                            Battle.BASIC -> "一般攻擊，多回復 1 格能量"
                            Battle.ELEMENTAL -> "${f.element.nameZh}屬性攻擊"
                            else -> f.trait.text
                        },
                    )
                }
                val cost = Battle.cost(pet, i)
                Hint(if (cost > 0) "能量 $cost" else "不用能量")
            }
        }
    }
}

/** 五個屬性排成一圈，照順序剋下一個。 */
@Composable
private fun ElementRing() {
    val line = MaterialTheme.colorScheme.onSurfaceVariant
    val all = Battle.Element.entries
    fun at(i: Int): Offset {
        val a = -PI / 2 + i * 2 * PI / all.size
        return Offset((130 + cos(a) * 82).toFloat(), (104 + sin(a) * 78).toFloat())
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(260.dp, 208.dp).clearAndSetSemantics {
                contentDescription = all.joinToString("，") { "${it.nameZh}剋${it.beats.nameZh}" }
            },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val k = density
                for (i in all.indices) {
                    val from = at(i)
                    val to = at(i + 1)
                    val way = (to - from) / (to - from).getDistance()
                    val end = (to - way * 30f) * k
                    drawLine(line, (from + way * 29f) * k, end, 3 * k)
                    val side = Offset(-way.y, way.x)
                    val tip = Path().apply {
                        val back = end - way * (9 * k)
                        moveTo((end + way * (3 * k)).x, (end + way * (3 * k)).y)
                        lineTo((back + side * (6 * k)).x, (back + side * (6 * k)).y)
                        lineTo((back - side * (6 * k)).x, (back - side * (6 * k)).y)
                        close()
                    }
                    drawPath(tip, line)
                }
            }
            all.forEachIndexed { i, element ->
                val p = at(i)
                Box(
                    Modifier.padding(start = (p.x - 24).dp, top = (p.y - 24).dp).size(48.dp).background(tones(element).deep, RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center,
                ) { Text(element.nameZh, style = MaterialTheme.typography.titleMedium, color = Color.White) }
            }
        }
    }
}

@Composable
private fun RivalRow(rival: Battle.Rival, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClickLabel = "練習", onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Image(painterResource(mascotPortrait(rival.pet)), contentDescription = null, modifier = Modifier.size(44.dp))
        Column(Modifier.weight(1f)) {
            Text(rival.name, style = MaterialTheme.typography.titleMedium)
            Hint("${rival.pet.nameZh} Lv.${rival.level}")
        }
        ElementTag(Battle.fighter(rival.pet).element)
        FitIcon(FitIcons.CaretRight, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** 對戰相關畫面的主要按鈕，不跟主題變色。 */
@Composable
internal fun ArenaButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, fill: Color = Gold, color: Color = Ink) {
    Box(
        modifier
            .clip(RoundedCornerShape(27.dp))
            .background(fill)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 15.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium, color = color, textAlign = TextAlign.Center)
    }
}

internal val Ink = Color(0xFF17181A)

internal fun elementIcon(element: Battle.Element): Int = when (element) {
    Battle.Element.FIRE -> FitIcons.FlameFill
    Battle.Element.WATER -> FitIcons.DropFill
    Battle.Element.GRASS -> FitIcons.LeafFill
    Battle.Element.EARTH -> FitIcons.MountainsFill
    Battle.Element.BOLT -> FitIcons.LightningFill
}

internal fun moveIcon(pet: Mascot, move: Int): Int = when (move) {
    Battle.BASIC -> FitIcons.PawPrint
    Battle.ELEMENTAL -> elementIcon(Battle.fighter(pet).element)
    Battle.HELP -> when (Battle.fighter(pet).trait) {
        Battle.Trait.GUARD -> FitIcons.ShieldFill
        Battle.Trait.HEAL -> FitIcons.HeartFill
        Battle.Trait.FOCUS -> FitIcons.SwordFill
        Battle.Trait.NUMB -> FitIcons.LightningSlashFill
    }
    else -> FitIcons.CrownSimpleFill
}

internal fun itemIcon(item: Battle.Item): Int = when (item) {
    Battle.Item.ORANGE -> FitIcons.OrangeFill
    Battle.Item.TEA -> FitIcons.CoffeeFill
    Battle.Item.CHILI -> FitIcons.PepperFill
    Battle.Item.BUBBLE -> FitIcons.ShieldFill
}
