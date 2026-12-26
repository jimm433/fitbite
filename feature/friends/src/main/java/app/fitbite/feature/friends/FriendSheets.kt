package app.fitbite.feature.friends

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
    val onQuote: () -> Unit = {},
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

/** 一位好友的專屬頁面：上面是對方的夥伴和近況，下面是一起做的事和只有自己看得到的整理。 */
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
    quoteSent: Boolean = false,
    morningSent: Boolean = false,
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
        if (news.isNotEmpty()) {
            SectionLabel("近況")
            GroupCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    news.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }

        SectionLabel("一起做")
        val goal = friend.weekGoalOn(today)?.takeIf { it != myWeekGoal }
        val tiles = buildList<@Composable (Modifier) -> Unit> {
            add { ActionTile(FitIcons.Cookie, "送點心", actions.onSnack, it) }
            add { ActionTile(FitIcons.Megaphone, "送打氣句", actions.onQuote, it, enabled = !busy, state = if (quoteSent) "今天送過了" else null, done = quoteSent) }
            add { ActionTile(FitIcons.SunHorizon, "叫吃早餐", actions.onMorningCall, it, enabled = !busy, state = if (morningSent) "約好了" else "明天早上", done = morningSent) }
            add { ActionTile(FitIcons.ForkKnife, "推薦食物", actions.onRecommend, it) }
            if (!friend.paused) add { ActionTile(FitIcons.Trophy, "一起挑戰", actions.onChallenge, it) }
            // 對方這週有小目標、跟自己的不一樣：一鍵跟著設一樣的，順便幫對方加油。
            if (goal != null) add { ActionTile(FitIcons.Target, "跟著小目標", { actions.onJoinGoal(goal) }, it, enabled = !busy, state = goal.label) }
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            tiles.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.height(IntrinsicSize.Min)) {
                    row.forEach { tile -> tile(Modifier.weight(1f)) }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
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

/** 圖示在上、名稱在下的方塊按鈕；[state] 是第二行小字，[done] 是今天已經做過。 */
@Composable
private fun ActionTile(
    icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    state: String? = null,
    done: Boolean = false,
) {
    val on = enabled && !done
    Surface(
        onClick = onClick,
        enabled = on,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.fillMaxHeight().cardShadow(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 14.dp).alpha(if (on) 1f else 0.6f),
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
                SwitchRow(FitIcons.PauseCircle, "暫停分享", "好友只看得到名稱和夥伴", paused, { onSetPaused(!paused) }, enabled = !busy)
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
