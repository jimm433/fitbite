package app.fitbite.feature.profile

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fitbite.core.data.MascotRepository
import app.fitbite.core.data.OutfitStore
import app.fitbite.core.data.RewardStore
import app.fitbite.core.designsystem.component.BackHeader
import app.fitbite.core.designsystem.component.FitIcons
import app.fitbite.core.designsystem.component.GroupCard
import app.fitbite.core.designsystem.component.IconRow
import app.fitbite.core.designsystem.component.NoticeHost
import app.fitbite.core.designsystem.component.PillButton
import app.fitbite.core.designsystem.component.PrimaryButton
import app.fitbite.core.designsystem.component.RowDivider
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.designsystem.component.cardShadow
import app.fitbite.core.designsystem.component.heroBackground
import app.fitbite.core.designsystem.theme.LocalBrandPalette
import app.fitbite.core.domain.Battle
import app.fitbite.core.domain.Rewards
import app.fitbite.core.mascot.EggIdle
import app.fitbite.core.mascot.MascotAnimation
import app.fitbite.core.mascot.mascotPortrait
import app.fitbite.core.model.Coat
import app.fitbite.core.model.DayClock
import app.fitbite.core.model.Mascot
import app.fitbite.core.model.MascotAction
import app.fitbite.core.model.Outfit
import kotlinx.coroutines.launch
import java.util.Locale

/** 「道具商店」：小任務和對戰拿到的點數在這裡用。 */
@Composable
fun ShopRoute(onBack: () -> Unit, onHatch: (Mascot) -> Unit = {}, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val store = remember { RewardStore.getInstance(context) }
    val state by store.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val wardrobe = remember { OutfitStore.getInstance(context) }
    var drawn by rememberSaveable { mutableStateOf<Coat?>(null) }
    fun buy(name: String, change: (Rewards.State) -> Rewards.State) {
        store.update(change)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar("買好${name}了")
        }
    }
    Box(modifier.fillMaxSize()) {
        ShopScreen(
            state = state,
            today = DayClock.today().toEpochDay(),
            onBack = onBack,
            onBuyItem = { item -> buy(item.nameZh) { it.buy(item) } },
            onBuyGear = { gear -> buy(gear.nameZh) { it.buy(gear) } },
            onWear = { gear -> store.update { it.wear(gear) } },
            onBuyEgg = {
                val before = store.state.value.eggs
                store.update { it.buyEgg() }
                (store.state.value.eggs - before).firstOrNull()?.let(onHatch)
            },
            onHatch = { store.state.value.eggs.firstOrNull()?.let(onHatch) },
            onDraw = {
                val before = store.state.value.coats
                store.update { it.draw() }
                drawn = (store.state.value.coats - before).firstOrNull()
            },
        )
        NoticeHost(snackbar)
        drawn?.let { coat ->
            NewCoat(coat, onClose = { drawn = null }) {
                drawn = null
                wardrobe.wear(wardrobe.outfit.value.with(coat.pet, coat))
                store.update { it.copy(fighter = coat.pet) }
                scope.launch { MascotRepository.getInstance(context).setMascot(coat.pet) }
            }
        }
    }
}

@Composable
fun ShopScreen(
    state: Rewards.State,
    today: Long,
    onBack: () -> Unit = {},
    onBuyItem: (Battle.Item) -> Unit = {},
    onBuyGear: (Battle.Gear) -> Unit = {},
    onWear: (Battle.Gear?) -> Unit = {},
    onDraw: () -> Unit = {},
    onBuyEgg: () -> Unit = {},
    onHatch: () -> Unit = {},
    pool: Set<Mascot> = Rewards.EGG_POOL,
) {
    Column(Modifier.fillMaxSize()) {
        BackHeader("道具商店", onBack)
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            PointsHero(state.points, state.earnedOn(today), state.perQuest(today))
            if (pool.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel("驚喜蛋")
                    EggShop(state, pool, onBuyEgg, onHatch)
                    Hint("孵出來才知道是誰，孵過的不會再出現。每隻能力一樣，只能用點數換，不用花錢。")
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("抽異色")
                CoatDraw(state, onDraw)
                Hint("每隻機會一樣，抽過的不會再出現。只能用點數抽，不用花錢。")
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("對戰道具")
                GroupCard {
                    Column {
                        Battle.Item.entries.forEachIndexed { i, item ->
                            if (i > 0) RowDivider()
                            val have = state.items[item] ?: 0
                            val full = have >= Rewards.BAG_MAX
                            Goods(
                                icon = itemIcon(item),
                                title = item.nameZh,
                                text = item.text + if (have > 0) "，有 $have 個" else "",
                                button = if (full) "帶滿了" else "${item.price} 點",
                                label = "買${item.nameZh}，${item.price} 點",
                                enabled = !full && item.price <= state.points,
                                filled = true,
                                onClick = { onBuyItem(item) },
                            )
                        }
                    }
                }
                Hint("每場對戰最多用 ${Battle.ITEMS_PER_BATTLE} 個，三對三 ${Battle.TEAM_ITEMS} 個，用了還能出招。")
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("裝備")
                GroupCard {
                    Column {
                        Battle.Gear.entries.forEachIndexed { i, gear ->
                            if (i > 0) RowDivider()
                            val mine = gear in state.gear
                            val worn = gear == state.worn
                            val verb = if (worn) "拿下" else if (mine) "戴上" else "買"
                            Goods(
                                icon = gearIcon(gear),
                                title = gear.nameZh,
                                text = gear.text + if (worn) "，戴著" else "",
                                button = if (mine) verb else "${gear.price} 點",
                                label = verb + gear.nameZh + if (mine) "" else "，${gear.price} 點",
                                enabled = mine || gear.price <= state.points,
                                filled = !mine,
                                onClick = { if (mine) onWear(if (worn) null else gear) else onBuyGear(gear) },
                            )
                        }
                    }
                }
                Hint("裝備買一次就一直有，一次戴一件。")
            }
        }
    }
}

/** 用點數換一顆不知道是誰的蛋；還沒孵的先孵。 */
@Composable
private fun EggShop(state: Rewards.State, pool: Set<Mascot>, onBuy: () -> Unit, onHatch: () -> Unit) = GroupCard {
    val odds = state.eggOdds(pool)
    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Image(painterResource(EggIdle.first().first), contentDescription = null, modifier = Modifier.size(120.dp))
        if (odds.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                odds.forEach { (rarity, chance) ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        RarityTag(rarity)
                        Text("%.1f".format(Locale.ROOT, chance).removeSuffix(".0") + "%", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            PrimaryButton("換一顆蛋，${Rewards.EGG_PRICE} 點", onBuy, enabled = state.canBuyEgg(pool))
        } else if (state.eggs.isEmpty()) {
            Hint("現在的夥伴都孵出來了，等新的加進來。")
        }
        if (state.eggs.isNotEmpty()) PillButton("還有 ${state.eggs.size} 顆蛋沒孵", onHatch, Modifier.fillMaxWidth())
    }
}

/** 還沒抽到的是影子。 */
@Composable
private fun CoatDraw(state: Rewards.State, onDraw: () -> Unit) = GroupCard {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row {
            Coat.entries.forEach { coat ->
                val mine = coat in state.coats
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Portrait(coat, mine, Modifier.size(68.dp))
                    Text(if (mine) coat.nameZh else "？", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
        }
        if (state.coats.size == Coat.entries.size) {
            Hint("都抽到了，在夥伴頁可以隨時換。")
        } else {
            PrimaryButton("抽一隻，${Rewards.COAT_PRICE} 點", onDraw, enabled = state.canDraw)
        }
    }
}

@Composable
private fun Portrait(coat: Coat, shown: Boolean, modifier: Modifier) = Image(
    painterResource(mascotPortrait(coat.pet, setOf(coat))),
    contentDescription = if (shown) null else "還沒抽到",
    modifier = modifier,
    colorFilter = if (shown) null else ColorFilter.tint(MaterialTheme.colorScheme.outline),
)

/** 抽到了：影子晃兩下，再看到是誰。 */
@Composable
fun NewCoat(coat: Coat, onClose: () -> Unit, onTake: () -> Unit) {
    var shown by rememberSaveable { mutableStateOf(false) }
    val shake = remember { Animatable(0f) }
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(Unit) {
        if (shown) return@LaunchedEffect
        listOf(-7f, 7f, -7f, 7f, 0f).forEach { shake.animateTo(it, tween(170)) }
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        shown = true
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(if (shown) "是${coat.nameZh}！" else "會是誰呢…", Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
        text = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (shown) {
                    MascotAnimation(coat.pet, MascotAction.CHEER, Modifier.size(200.dp), outfit = Outfit(coats = setOf(coat)))
                } else {
                    Portrait(coat, shown = false, Modifier.size(200.dp).rotate(shake.value))
                }
                Text("能力和原本的${if (shown) coat.pet.nameZh else "夥伴"}一樣，在夥伴頁可以隨時換回來。", textAlign = TextAlign.Center)
            }
        },
        confirmButton = { TextButton(onTake, enabled = shown) { Text("換上牠") } },
        dismissButton = { TextButton(onClose, enabled = shown) { Text("先不換") } },
    )
}

@Composable
private fun Goods(icon: Int, title: String, text: String, button: String, label: String, enabled: Boolean, filled: Boolean, onClick: () -> Unit) {
    IconRow(icon, title, subtitle = text) {
        PillButton(button, onClick, Modifier.semantics { contentDescription = label }, filled = filled, enabled = enabled)
    }
}

@Composable
private fun PointsHero(points: Int, earnedToday: Int, perQuest: Int) {
    val brand = LocalBrandPalette.current
    val shape = MaterialTheme.shapes.extraLarge
    Column(
        modifier = Modifier.fillMaxWidth().cardShadow(shape).heroBackground(shape).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("$points", style = MaterialTheme.typography.displaySmall, color = brand.onHero)
            Text(
                if (earnedToday > 0) " 點，今天拿到 $earnedToday 點" else " 點",
                style = MaterialTheme.typography.titleMedium,
                color = brand.onHero.copy(alpha = 0.78f),
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        Text(
            "完成一件小任務 $perQuest 點，當天全部完成再加 $perQuest 點，對戰過關也有。只看有沒有做到，不看吃多吃少。",
            style = MaterialTheme.typography.bodySmall,
            color = brand.onHero.copy(alpha = 0.78f),
        )
    }
}

private fun gearIcon(gear: Battle.Gear): Int = when (gear) {
    Battle.Gear.BRACELET -> FitIcons.HeartFill
    Battle.Gear.CLIP -> FitIcons.StarFill
    Battle.Gear.BELL -> FitIcons.BellFill
    Battle.Gear.CLOVER -> FitIcons.CloverFill
}
