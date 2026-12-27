package app.fitbite.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fitbite.core.data.RewardStore
import app.fitbite.core.designsystem.component.BackHeader
import app.fitbite.core.designsystem.component.FitIcons
import app.fitbite.core.designsystem.component.GroupCard
import app.fitbite.core.designsystem.component.IconRow
import app.fitbite.core.designsystem.component.NoticeHost
import app.fitbite.core.designsystem.component.PillButton
import app.fitbite.core.designsystem.component.RowDivider
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.designsystem.component.cardShadow
import app.fitbite.core.designsystem.component.heroBackground
import app.fitbite.core.designsystem.theme.LocalBrandPalette
import app.fitbite.core.domain.Battle
import app.fitbite.core.domain.Rewards
import app.fitbite.core.model.DayClock
import kotlinx.coroutines.launch

/** 「道具商店」：小任務和對戰拿到的點數在這裡用。 */
@Composable
fun ShopRoute(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val store = remember { RewardStore.getInstance(context) }
    val state by store.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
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
        )
        NoticeHost(snackbar)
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
) {
    Column(Modifier.fillMaxSize()) {
        BackHeader("道具商店", onBack)
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            PointsHero(state.points, state.earnedOn(today))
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
                Hint("每場對戰最多用 ${Battle.ITEMS_PER_BATTLE} 個，用了還能出招。")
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

@Composable
private fun Goods(icon: Int, title: String, text: String, button: String, label: String, enabled: Boolean, filled: Boolean, onClick: () -> Unit) {
    IconRow(icon, title, subtitle = text) {
        PillButton(button, onClick, Modifier.semantics { contentDescription = label }, filled = filled, enabled = enabled)
    }
}

@Composable
private fun PointsHero(points: Int, earnedToday: Int) {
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
            "完成一件小任務 ${Rewards.PER_QUEST} 點，當天全部完成再加 ${Rewards.PER_QUEST} 點，對戰過關也有。只看有沒有做到，不看吃多吃少。",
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
