package app.fitbite.feature.friends

import app.fitbite.core.domain.FriendInteraction
import app.fitbite.core.domain.FriendActions
import app.fitbite.core.designsystem.component.isLargeText
import app.fitbite.core.designsystem.component.SegmentedSelector
import app.fitbite.core.designsystem.component.PillButton
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.fitbite.core.designsystem.component.FitIcons
import app.fitbite.core.designsystem.component.GroupCard
import app.fitbite.core.designsystem.component.IconBadge
import app.fitbite.core.designsystem.component.IconRow
import app.fitbite.core.designsystem.component.LinkRow
import app.fitbite.core.designsystem.component.OnHero
import app.fitbite.core.designsystem.component.RowDivider
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.designsystem.component.cardShadow
import app.fitbite.core.designsystem.component.heroBackground
import app.fitbite.core.domain.FriendDays
import app.fitbite.core.domain.FriendPetAction
import app.fitbite.core.domain.FriendStatus
import app.fitbite.core.domain.WeekGoal
import app.fitbite.core.mascot.MascotAnimation
import app.fitbite.core.model.Mascot
import java.time.LocalTime

/** 從下面拉出來的整頁面板，內容太長時可以捲動。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FriendsSheet(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(Modifier.verticalScroll(rememberScrollState())) { content() }
    }
}

/** 好友頁面上能做的事；做完要不要關掉頁面由呼叫的人決定。 */
class FriendProfileActions(
    val onChat: () -> Unit = {},
    val onMemories: () -> Unit = {},
    val onSnack: () -> Unit = {},
    val onSend: (FriendInteraction) -> Unit = {},
    val onMorningCall: () -> Unit = {},
    val onChallenge: () -> Unit = {},
    val onRecommend: () -> Unit = {},
    val onJoinGoal: (WeekGoal) -> Unit = {},
    val onNickname: () -> Unit = {},
    val onNote: () -> Unit = {},
    val onGroup: () -> Unit = {},
    val onTogglePin: () -> Unit = {},
    val onToggleMute: () -> Unit = {},
    val onRemove: () -> Unit = {},
)

/** 一位好友的專屬頁面：上面是對方的夥伴和近況，接著是分成四類的互動，最下面是只有自己看得到的整理。 */
@Composable
fun FriendProfile(
    friend: FriendStatus,
    today: Long,
    actions: FriendProfileActions,
    modifier: Modifier = Modifier,
    busy: Boolean = false,
    unreadChat: Boolean = false,
    /** 近況，一行一件事。 */
    news: List<String> = emptyList(),
    duoStreak: Int = 0,
    hour: Int = LocalTime.now().hour,
    sentToday: (FriendInteraction) -> Boolean = { false },
    myWeekGoal: WeekGoal? = null,
    note: String? = null,
    group: String? = null,
    pinned: Boolean = false,
    muted: Boolean = false,
) {
    Column(
        modifier = modifier.padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ProfileHero(friend, today, duoStreak)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.height(IntrinsicSize.Min)) {
            ActionTile(FitIcons.ChatCircle, "聊天", actions.onChat, Modifier.weight(1f), state = if (unreadChat) "有新留言" else null)
            ActionTile(FitIcons.IdentificationCard, "我們的小檔案", actions.onMemories, Modifier.weight(1f))
        }
        SectionLabel("互動")
        InteractionPicker(friend, today, hour, actions, busy, sentToday)

        val goal = friend.weekGoalOn(today)?.takeIf { it != myWeekGoal }
        if (news.isNotEmpty() || goal != null) {
            SectionLabel("近況")
            GroupCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    news.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    // 對方這週有小目標、跟自己的不一樣：一鍵設一樣的，順便幫對方加油。
                    if (goal != null) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("這週的小目標：${goal.label}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            PillButton("我也要", { actions.onJoinGoal(goal) }, enabled = !busy)
                        }
                    }
                }
            }
        }

        SectionLabel("只有你看得到")
        GroupCard {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                LinkRow(FitIcons.Tag, "暱稱", friend.name, actions.onNickname)
                RowDivider()
                LinkRow(FitIcons.NotePencil, "備註", note?.takeIf { it.isNotBlank() } ?: "還沒寫", actions.onNote)
                RowDivider()
                LinkRow(FitIcons.FolderSimple, "分組", group ?: "還沒分組", actions.onGroup)
                RowDivider()
                SwitchRow(FitIcons.PushPin, "置頂", "排在好友清單最前面", pinned, actions.onTogglePin)
                RowDivider()
                SwitchRow(FitIcons.BellSlash, "靜音", "不收這位好友的通知", muted, actions.onToggleMute)
            }
        }
        // 不能復原的事放在最底下，按了還會再問一次。
        DangerButton("移除好友", actions.onRemove)
    }
}

/** 四類互動，一次只看一類的三個。 */
@Composable
private fun InteractionPicker(
    friend: FriendStatus,
    today: Long,
    hour: Int,
    actions: FriendProfileActions,
    busy: Boolean,
    sentToday: (FriendInteraction) -> Boolean,
) {
    var group by rememberSaveable { mutableStateOf(FriendActions.Group.CHEER) }
    SegmentedSelector(FriendActions.Group.entries.map { it to it.label }, group, { group = it })
    TileRow(group.actions) { action, modifier ->
        when (action) {
            FriendActions.Action.SNACK -> ActionTile(iconOf(action), "送點心", actions.onSnack, modifier)
            FriendActions.Action.RECOMMEND -> ActionTile(iconOf(action), "推薦食物", actions.onRecommend, modifier)
            FriendActions.Action.CHALLENGE ->
                ActionTile(iconOf(action), "一起挑戰", actions.onChallenge, modifier, enabled = !friend.paused, state = if (friend.paused) "休息中" else null)
            else -> {
                val type = when (action) {
                    FriendActions.Action.CHEER -> FriendInteraction.CHEER
                    FriendActions.Action.HUG -> FriendInteraction.HUG
                    FriendActions.Action.VISIT -> FriendInteraction.VISIT
                    FriendActions.Action.GREET -> FriendActions.greeting(hour)
                    FriendActions.Action.POKE -> FriendInteraction.POKE
                    FriendActions.Action.WATER -> FriendInteraction.WATER
                    FriendActions.Action.MEAL -> FriendActions.meal(hour)
                    FriendActions.Action.WALK -> FriendActions.walk(today, hour)
                    else -> FriendInteraction.STRETCH
                }
                val sent = sentToday(type)
                // 對方已經做到了就不用再提醒；暫停分享時看不到，也不提醒。
                val reminder = type == FriendInteraction.POKE || type == FriendInteraction.WATER
                val state = when {
                    sent -> "今天送過了"
                    reminder && friend.paused -> "休息中"
                    type == FriendInteraction.POKE && friend.loggedOn(today) -> "今天記了"
                    type == FriendInteraction.WATER && friend.waterDoneOn(today) -> "喝夠了"
                    else -> null
                }
                ActionTile(
                    iconOf(action),
                    if (type == FriendInteraction.MORNING) "約明天早餐" else type.label,
                    { if (type == FriendInteraction.MORNING) actions.onMorningCall() else actions.onSend(type) },
                    modifier,
                    enabled = !busy && state == null,
                    state = state,
                )
            }
        }
    }
}

private fun iconOf(action: FriendActions.Action): Int = when (action) {
    FriendActions.Action.CHEER -> FitIcons.Megaphone
    FriendActions.Action.HUG -> FitIcons.HandHeart
    FriendActions.Action.VISIT -> FitIcons.PawPrint
    FriendActions.Action.GREET -> FitIcons.HandWaving
    FriendActions.Action.POKE -> FitIcons.BellRinging
    FriendActions.Action.WATER -> FitIcons.Drop
    FriendActions.Action.MEAL -> FitIcons.ForkKnife
    FriendActions.Action.SNACK -> FitIcons.Cookie
    FriendActions.Action.RECOMMEND -> FitIcons.BowlFood
    FriendActions.Action.WALK -> FitIcons.PersonSimpleWalk
    FriendActions.Action.STRETCH -> FitIcons.PersonArmsSpread
    FriendActions.Action.CHALLENGE -> FitIcons.Trophy
}

/** 一排三個一樣大的方塊；字體放大時改成一排兩個，字才放得下。 */
@Composable
private fun <T> TileRow(items: List<T>, tile: @Composable (T, Modifier) -> Unit) {
    val columns = if (isLargeText()) 2 else 3
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.height(IntrinsicSize.Min)) {
                row.forEach { tile(it, Modifier.weight(1f)) }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** 對好幾位好友一起做的一件事；[uids] 是還可以送的人。 */
class TogetherAction(val action: FriendActions.Action, val label: String, val uids: List<String>, val onClick: (List<String>) -> Unit)

/** 一次跟大家（或某個分組）互動的面板。 */
@Composable
fun TogetherActions(groupName: String?, actions: List<TogetherAction>, modifier: Modifier = Modifier, busy: Boolean = false) {
    Column(
        modifier = modifier.padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(if (groupName == null) "一次跟大家互動" else "一次跟「$groupName」互動", style = MaterialTheme.typography.headlineSmall)
        TileRow(actions) { a, tile ->
            val any = a.uids.isNotEmpty()
            ActionTile(
                iconOf(a.action), a.label, { a.onClick(a.uids) }, tile,
                enabled = !busy && any,
                state = if (any) "${a.uids.size} 位" else "目前不用",
            )
        }
    }
}

@Composable
private fun ProfileHero(friend: FriendStatus, today: Long, duoStreak: Int) {
    val mascot = Mascot.entries.firstOrNull { it.name == friend.mascot } ?: Mascot.KAKA
    val shape = MaterialTheme.shapes.extraLarge
    Box(Modifier.fillMaxWidth().cardShadow(shape).heroBackground(shape)) {
        OnHero {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    MascotAnimation(mascot, FriendPetAction.of(friend, today, LocalTime.now().hour), modifier = Modifier.size(96.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(friend.name, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "${mascot.nameZh} Lv.${friend.petLevel}" + friend.seenSuffix(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(friend.summary(today), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Row {
                    if (!friend.paused) HeroStat("連續記錄", "${friend.streak} 天", Modifier.weight(1f))
                    HeroStat("一起記錄", "$duoStreak 天", Modifier.weight(1f))
                    FriendDays.daysTogether(friend.friendSinceDay, today)?.let { HeroStat("成為好友", "第 $it 天", Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun HeroStat(label: String, value: String, modifier: Modifier) {
    Column(modifier) {
        SectionLabel(label)
        Text(value, style = MaterialTheme.typography.titleLarge)
    }
}

/** 圖示在上、名稱在下的方塊按鈕；[state] 是第二行小字。 */
@Composable
private fun ActionTile(
    icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    state: String? = null,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.fillMaxHeight().cardShadow(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 14.dp).alpha(if (enabled) 1f else 0.6f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            IconBadge(icon)
            Text(label, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
            if (state != null) {
                Text(
                    state,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(icon: Int, title: String, subtitle: String, on: Boolean, onToggle: () -> Unit, enabled: Boolean = true) {
    IconRow(icon, title, subtitle = subtitle, onClick = if (enabled) onToggle else null) {
        Switch(checked = on, onCheckedChange = { onToggle() }, enabled = enabled)
    }
}

@Composable
private fun DangerButton(text: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(text, color = MaterialTheme.colorScheme.error)
    }
}

/** 自己的好友設定。 */
@Composable
fun MyFriendSettings(
    account: MyAccount?,
    onRename: () -> Unit,
    onBirthday: () -> Unit,
    onNotify: () -> Unit,
    onHelp: () -> Unit,
    onSetPaused: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    onDeleteCloud: () -> Unit,
    modifier: Modifier = Modifier,
    busy: Boolean = false,
) {
    val paused = account?.paused == true
    Column(
        modifier = modifier.padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("我的好友設定", style = MaterialTheme.typography.headlineSmall)
        GroupCard {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                LinkRow(FitIcons.PencilSimple, "名稱", account?.name.orEmpty(), onRename)
                RowDivider()
                LinkRow(FitIcons.Cake, "生日", account?.birthday?.replace("-", " / ") ?: "還沒設定", onBirthday)
                RowDivider()
                LinkRow(FitIcons.Bell, "好友通知", "選擇要收哪些通知", onNotify)
                RowDivider()
                SwitchRow(FitIcons.PauseCircle, "暫停分享", "好友只看得到名稱和夥伴，挑戰也不會打勾", paused, { onSetPaused(!paused) }, enabled = !busy)
                RowDivider()
                LinkRow(FitIcons.Question, "玩法說明", "好友可以一起做什麼", onHelp)
                RowDivider()
                IconRow(FitIcons.SignOut, "登出", subtitle = "資料會留著，下次登入就回來", onClick = onSignOut)
            }
        }
        DangerButton("刪除雲端好友資料", onDeleteCloud)
    }
}

/** 「 · 3 分鐘前」；暫停分享時不顯示。 */
internal fun FriendStatus.seenSuffix(): String = updatedAtMillis?.takeIf { !paused }?.let {
    " · " + DateUtils.getRelativeTimeSpanString(it, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)
}.orEmpty()
