package app.fitbite.feature.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fitbite.core.data.RewardStore
import app.fitbite.core.designsystem.component.BackHeader
import app.fitbite.core.designsystem.component.ChipGroup
import app.fitbite.core.designsystem.component.FormSheet
import app.fitbite.core.designsystem.component.GroupCard
import app.fitbite.core.designsystem.component.NoticeHost
import app.fitbite.core.designsystem.component.PillButton
import app.fitbite.core.designsystem.component.PillGrid
import app.fitbite.core.designsystem.component.PrimaryButton
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.designsystem.component.TextBox
import app.fitbite.core.designsystem.component.ThinBar
import app.fitbite.core.designsystem.component.cardShadow
import app.fitbite.core.designsystem.component.heroBackground
import app.fitbite.core.designsystem.theme.LocalBrandPalette
import app.fitbite.core.domain.Rewards
import app.fitbite.core.model.DayClock
import kotlinx.coroutines.launch
import java.time.LocalDate

/** 正在填的獎勵；[id] 是 null 代表新增。 */
private data class Draft(val id: Long?, val title: String, val cost: Int)

/** 「獎勵」：小任務拿到的點數，換自己訂的獎勵。 */
@Composable
fun RewardsRoute(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val store = remember { RewardStore.getInstance(context) }
    val state by store.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var draft by remember { mutableStateOf<Draft?>(null) }
    fun notify(message: String, undo: () -> Unit) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(message, actionLabel = "復原", duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) undo()
        }
    }

    Box(modifier.fillMaxSize()) {
        RewardsScreen(
            state = state,
            today = DayClock.today().toEpochDay(),
            onBack = onBack,
            onAdd = { draft = Draft(null, it, Rewards.COSTS.first()) },
            onEdit = { draft = Draft(it.id, it.title, it.cost) },
            onRedeem = { reward ->
                store.update { it.redeem(reward.id, DayClock.today().toEpochDay()) }
                // 剛換的那一筆；點數不夠時不會有新的。
                store.state.value.redeemed.lastOrNull()?.takeIf { it !in state.redeemed }?.let { done ->
                    notify("換好「${done.title}」了，好好享受吧") { store.update { it.undoRedeem(done.id) } }
                }
            },
        )
        NoticeHost(snackbar)
    }
    draft?.let { d ->
        RewardSheet(
            draft = d,
            onDismiss = { draft = null },
            onSave = { title, cost ->
                store.update { it.save(d.id, title, cost) }
                draft = null
            },
            onDelete = {
                val before = store.state.value.rewards
                store.update { it.remove(checkNotNull(d.id)) }
                draft = null
                notify("已刪除「${d.title}」") { store.update { it.copy(rewards = before) } }
            },
        )
    }
}

@Composable
fun RewardsScreen(
    state: Rewards.State,
    today: Long,
    onBack: () -> Unit = {},
    onAdd: (String) -> Unit = {},
    onEdit: (Rewards.Reward) -> Unit = {},
    onRedeem: (Rewards.Reward) -> Unit = {},
) {
    Column(modifier = Modifier.fillMaxSize()) {
        BackHeader("獎勵", onBack)
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            PointsHero(state.points, state.earnedOn(today))
            if (state.rewards.isEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("想給自己什麼獎勵？", style = MaterialTheme.typography.titleMedium)
                    PillGrid(Rewards.IDEAS, onClick = { onAdd(Rewards.IDEAS[it]) }, maxColumns = 2)
                    PrimaryButton("自己寫一個", onClick = { onAdd("") })
                }
            } else {
                GroupCard {
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        state.rewards.sortedBy { it.cost }.forEachIndexed { i, reward ->
                            if (i > 0) Line()
                            RewardRow(reward, state.points, onEdit = { onEdit(reward) }, onRedeem = { onRedeem(reward) })
                        }
                    }
                }
                PillButton("新增獎勵", onClick = { onAdd("") }, modifier = Modifier.fillMaxWidth())
            }
            if (state.redeemed.isNotEmpty()) History(state.redeemed)
        }
    }
}

@Composable
private fun Line() = HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))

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
            "完成一件小任務 ${Rewards.PER_QUEST} 點，當天全部完成再加 ${Rewards.PER_QUEST} 點。只看有沒有做到，不看吃多吃少。",
            style = MaterialTheme.typography.bodySmall,
            color = brand.onHero.copy(alpha = 0.78f),
        )
    }
}

/** 一個獎勵：點名稱可以改，夠點數就能兌換。 */
@Composable
private fun RewardRow(reward: Rewards.Reward, points: Int, onEdit: () -> Unit, onRedeem: () -> Unit) {
    val enough = points >= reward.cost
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClickLabel = "修改", onClick = onEdit).padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(reward.title, style = MaterialTheme.typography.titleMedium)
            ThinBar(points.toFloat() / reward.cost)
            Text(
                if (enough) "${reward.cost} 點" else "${reward.cost} 點，還差 ${reward.cost - points} 點",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (enough) PillButton("兌換", onClick = onRedeem, filled = true)
    }
}

@Composable
private fun History(redeemed: List<Rewards.Redeemed>) {
    var limit by rememberSaveable { mutableIntStateOf(5) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel("換過的獎勵")
        GroupCard {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                redeemed.asReversed().take(limit).forEachIndexed { i, item ->
                    if (i > 0) Line()
                    val date = LocalDate.ofEpochDay(item.day)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${date.monthValue} 月 ${date.dayOfMonth} 日",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text("${item.cost} 點", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        if (redeemed.size > limit) TextButton(onClick = { limit += 20 }) { Text("看更早的") }
    }
}

@Composable
private fun RewardSheet(draft: Draft, onDismiss: () -> Unit, onSave: (String, Int) -> Unit, onDelete: () -> Unit) {
    var title by rememberSaveable(draft) { mutableStateOf(draft.title) }
    var cost by rememberSaveable(draft) { mutableIntStateOf(draft.cost) }
    FormSheet(
        onDismiss = onDismiss,
        actions = {
            PrimaryButton("儲存", onClick = { onSave(title, cost) }, enabled = title.isNotBlank())
            if (draft.id != null) PillButton("刪除這個獎勵", onClick = onDelete, modifier = Modifier.fillMaxWidth())
        },
    ) {
        Text(if (draft.id == null) "新增獎勵" else "修改獎勵", style = MaterialTheme.typography.headlineSmall)
        TextBox(title, { title = it.take(Rewards.TITLE_MAX) }, "例如：看一場電影", Modifier.fillMaxWidth())
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel("要存幾點")
            ChipGroup(Rewards.COSTS.map { it to "$it 點" }, setOf(cost), { cost = it })
            Text(
                "每天都完成小任務的話，大約 ${Rewards.daysFor(cost)} 天。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
