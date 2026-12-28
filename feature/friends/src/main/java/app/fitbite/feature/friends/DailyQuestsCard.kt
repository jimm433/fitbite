package app.fitbite.feature.friends

import app.fitbite.core.model.DayClock
import app.fitbite.core.designsystem.component.FitIcon
import app.fitbite.core.designsystem.component.FitIcons
import app.fitbite.core.designsystem.component.PillButton
import app.fitbite.core.designsystem.component.cardShadow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fitbite.core.data.DiaryRepository
import app.fitbite.core.data.MascotRepository
import app.fitbite.core.data.PetEventStore
import app.fitbite.core.data.ProfileRepository
import app.fitbite.core.data.RewardStore
import app.fitbite.core.data.SocialStats
import app.fitbite.core.data.WaterRepository
import app.fitbite.core.domain.DailyQuests
import app.fitbite.core.domain.Hydration
import app.fitbite.core.domain.Rewards
import app.fitbite.core.model.MealType
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf

/** 首頁的每日小任務：記錄早餐、記錄兩餐、喝水達標、幫朋友加油（有好友才出現）。完成一件拿 10 點，可以買對戰道具。藏起夥伴的人看不到點數。 */
@Composable
fun DailyQuestsCard(modifier: Modifier = Modifier, onOpenShop: () -> Unit = {}) {
    val context = LocalContext.current
    val today = DayClock.today().toEpochDay()
    val diary = remember { DiaryRepository.getInstance(context) }
    val water = remember { WaterRepository.getInstance(context) }
    val profile = remember { ProfileRepository.getInstance(context) }
    val friends = remember { FriendsRepository.getInstance(context) }
    val entries by remember(today) { diary.entriesFor(today) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val ml by remember(today) { water.mlFor(today) }.collectAsStateWithLifecycle(initialValue = 0)
    val settings by profile.profile.collectAsStateWithLifecycle(initialValue = null)
    val loadedFriends by remember { if (friends.available) friends.friendStatuses else flowOf(emptyList()) }
        .collectAsStateWithLifecycle(initialValue = null)
    val friendList = loadedFriends.orEmpty()
    // 好友還沒讀到時，先看以前有沒有過好友，才不會少算一件就當成全部完成。
    val hasFriends = loadedFriends?.isNotEmpty() ?: (friends.available && SocialStats.maxFriends(context) > 0)
    val store = remember { RewardStore.getInstance(context) }
    val rewards by store.state.collectAsStateWithLifecycle()
    val pet by remember { MascotRepository.getInstance(context).preference }.collectAsStateWithLifecycle(initialValue = null)
    val playing = pet?.visible == true
    // 送出互動後回到首頁會重組，直接讀本機紀錄即可。
    val sentAny = friends.available && friends.sentAnyToday()

    val quests = DailyQuests.of(
        loggedBreakfast = entries.any { it.mealType == MealType.BREAKFAST },
        loggedMeals = entries.map { it.mealType }.distinct().size,
        waterDone = ml >= Hydration.goalMl(settings?.weightKg ?: 60.0),
        sentFriendInteraction = sentAny,
        hasFriends = hasFriends,
    )
    val allDone = quests.all { it.done }
    // 體重還沒讀到時喝水目標不準，等讀到再給點數；給了就不收回。
    val ready = settings != null
    LaunchedEffect(ready, today) { if (ready) store.settleRecentDays(today) }
    LaunchedEffect(ready, quests, today) { if (ready) store.update { it.settle(today, quests) } }
    val events by remember { PetEventStore.getInstance(context) }.events.collectAsStateWithLifecycle()
    LaunchedEffect(events, today) { store.update { it.double(events, today) } }
    val each = rewards.perQuest(today)
    LaunchedEffect(allDone, today) {
        if (allDone) {
            SocialStats.recordQuestComplete(context, today)
            if (friends.available) runCatching { friends.publishQuestsDone(today) }
        }
    }
    val friendsDone = friendList.count { it.questsDoneOn(today) }
    LaunchedEffect(allDone, friendsDone, today) {
        if (allDone && friendsDone > 0) SocialStats.recordQuestsTogether(context, today)
    }
    // 平常只佔一行，點開才看每一項。
    var expanded by rememberSaveable { mutableStateOf(false) }
    Surface(
        onClick = { expanded = !expanded },
        modifier = modifier.cardShadow().fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(DailyQuests.headline(quests), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (playing) PointsPill(rewards.points, onOpenShop)
                FitIcon(
                    FitIcons.CaretDown,
                    modifier = Modifier.size(18.dp).rotate(if (expanded) 180f else 0f),
                    description = if (expanded) "收起" else "展開",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!expanded) return@Column
            DailyQuests.friendsDoneLine(friendsDone)?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val togetherDays = remember(allDone, friendsDone, today) {
                SocialStats.questsTogetherDays(context) + if (allDone && friendsDone > 0) setOf(today) else emptySet()
            }
            DailyQuests.togetherStreakLine(togetherDays, today)?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
            quests.forEach { q ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (q.done) "✓" else "○",
                        color = if (q.done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 10.dp),
                    )
                    Text(
                        q.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (q.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    if (playing) Text(
                        "+$each 點",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (q.done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (playing) Text(
                "全部完成再加 $each 點" + if (each > Rewards.PER_QUEST) "，今天點數加倍" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** 現在的點數，點了去商店；剛拿到點數時先顯示加了多少。 */
@Composable
private fun PointsPill(points: Int, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    var shown by remember { mutableIntStateOf(points) }
    val gained = points - shown
    LaunchedEffect(points) {
        if (points > shown) {
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            delay(2_500)
        }
        shown = points
    }
    PillButton(text = if (gained > 0) "+$gained 點" else "$points 點", onClick = onClick, filled = gained > 0)
}
