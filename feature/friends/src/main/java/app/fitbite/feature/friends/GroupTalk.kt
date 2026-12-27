package app.fitbite.feature.friends

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fitbite.core.data.MascotRepository
import app.fitbite.core.data.SocialStats
import app.fitbite.core.designsystem.component.FitIcon
import app.fitbite.core.designsystem.component.FitIcons
import app.fitbite.core.designsystem.component.GroupCard
import app.fitbite.core.designsystem.component.PillButton
import app.fitbite.core.designsystem.component.PrimaryButton
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.designsystem.component.TextBox
import app.fitbite.core.domain.ChatSticker
import app.fitbite.core.domain.FriendStatus
import app.fitbite.core.model.Mascot
import kotlinx.coroutines.launch

/** 群組裡一個人的名字：好友用現在的名字（或暱稱），不是好友的用加入時的。 */
internal fun FriendGroup.memberName(uid: String, friends: List<FriendStatus>, myUid: String?): String =
    if (uid == myUid) "我" else friends.firstOrNull { it.uid == uid }?.name ?: names[uid] ?: "已離開的成員"

/** 打開群組聊天。 */
@Composable
internal fun GroupTalkSheet(
    group: FriendGroup,
    friends: List<FriendStatus>,
    myUid: String?,
    onBack: () -> Unit,
    onDetails: () -> Unit,
    onError: (String) -> Unit,
    notice: @Composable () -> Unit = {},
) {
    val context = LocalContext.current
    val repo = remember { FriendsRepository.getInstance(context) }
    val messages by remember(group.id) { repo.messages(group.id) }.collectAsStateWithLifecycle(initialValue = null)
    val reads by remember(group.id) { repo.reads(group.id) }.collectAsStateWithLifecycle(initialValue = emptyMap())
    val myPet by remember { MascotRepository.getInstance(context).preference }.collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()
    var sending by remember { mutableStateOf(false) }
    // 留言送出去了才清空輸入框，失敗時字還在。
    var text by rememberSaveable(group.id) { mutableStateOf("") }
    LaunchedEffect(group.id, messages?.lastOrNull()?.id) { ChatReadState.markRead(context, group.id) }
    MarkSeen(group.id, messages?.lastOrNull { !it.mine }?.createdAtMillis)

    TalkSheet(onBack, notice) {
        GroupTalk(
            group = group,
            friends = friends,
            myUid = myUid,
            messages = messages,
            reads = reads,
            text = text,
            onText = { text = it },
            onBack = onBack,
            onDetails = onDetails,
            onSay = { body ->
                if (!sending && body.isNotBlank()) {
                    sending = true
                    scope.launch {
                        try {
                            repo.sendMessage(group.id, body)
                            if (ChatSticker.parse(body) != null) SocialStats.recordSent(context, "STICKER")
                            if (body == text) text = ""
                        } catch (e: FriendError) {
                            onError(e.message ?: "送出失敗")
                        } catch (_: Exception) {
                            onError("連線失敗，請稍後再試")
                        } finally {
                            sending = false
                        }
                    }
                }
            },
            onUnsend = { m ->
                scope.launch {
                    try {
                        repo.unsendMessage(group.id, m.id)
                    } catch (_: Exception) {
                        onError("收回失敗，請稍後再試")
                    }
                }
            },
            myMascot = myPet?.mascot ?: Mascot.KAKA,
            sending = sending,
        )
    }
}

/** 群組的對話；[messages] 是 null 表示還在載入，[reads] 是每個人看到什麼時候。 */
@Composable
fun GroupTalk(
    group: FriendGroup,
    friends: List<FriendStatus>,
    myUid: String?,
    messages: List<ChatMessage>?,
    reads: Map<String, Long>,
    text: String,
    onText: (String) -> Unit,
    onBack: () -> Unit,
    onDetails: () -> Unit,
    onSay: (String) -> Unit,
    onUnsend: (ChatMessage) -> Unit,
    modifier: Modifier = Modifier,
    myMascot: Mascot = Mascot.KAKA,
    sending: Boolean = false,
) {
    val others = group.members.filter { it != myUid }
    val actions = FriendTalkActions(onBack = onBack, onDetails = onDetails, onSay = onSay, onUnsend = onUnsend)
    TalkFrame(
        items = remember(messages) { messages?.map { TalkItem.Said(it) } },
        header = {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { FitIcon(FitIcons.ArrowLeft, description = "返回") }
                GroupAvatar(size = 44.dp, modifier = Modifier.padding(horizontal = 4.dp))
                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                    Text(group.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        others.joinToString("、") { group.memberName(it, friends, myUid) }.ifEmpty { "只剩你一個人" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onDetails) { FitIcon(FitIcons.DotsThree, description = "群組成員與設定") }
            }
        },
        emptyMascot = myMascot,
        emptyText = "群組建好了，跟大家打個招呼吧",
        onUnsend = onUnsend,
        onDeleteInbox = {},
        modifier = modifier,
        bubble = { item, onLongPress ->
            val from = (item as? TalkItem.Said)?.message?.from.orEmpty()
            val seen = others.count { (reads[it] ?: 0L) >= item.atMillis }
            TalkBubble(
                item = item,
                mascot = mascotOf(friends.firstOrNull { it.uid == from }?.mascot),
                myMascot = myMascot,
                busy = false,
                actions = actions,
                readText = if (seen > 0) "已讀 $seen" else null,
                onLongPress = onLongPress,
                senderName = group.memberName(from, friends, myUid),
            )
        },
        composer = {
            Composer(
                friend = null, today = 0, hour = 0, text = text, onText = onText, actions = actions, suggestions = emptyList(),
                myMascot = myMascot, busy = false, sending = sending, sentToday = { false }, startWithPanel = false,
            )
        },
    )
}

/** 建立群組：取名字（可以不取）、勾選好友。 */
@Composable
fun NewGroup(friends: List<FriendStatus>, busy: Boolean, onCreate: (String, List<FriendStatus>) -> Unit, modifier: Modifier = Modifier) {
    var name by rememberSaveable { mutableStateOf("") }
    var picked by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val max = FriendGroup.MAX - 1
    Column(modifier.padding(start = 20.dp, end = 20.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("建立群組", style = MaterialTheme.typography.headlineSmall)
        TextBox(value = name, onValueChange = { name = it.take(FriendGroup.NAME_MAX) }, placeholder = "群組名稱，不填就用大家的名字")
        SectionLabel("選好友，最多 $max 位")
        GroupCard {
            Column(Modifier.padding(vertical = 4.dp)) {
                friends.forEachIndexed { i, f ->
                    if (i > 0) PersonDivider()
                    val on = f.uid in picked
                    PickRow(f, on, enabled = on || picked.size < max) { picked = if (on) picked - f.uid else picked + f.uid }
                }
            }
        }
        PrimaryButton(
            text = if (picked.isEmpty()) "先選好友" else "建立（連你 ${picked.size + 1} 人）",
            enabled = !busy && picked.isNotEmpty(),
            onClick = { onCreate(name, friends.filter { it.uid in picked }) },
        )
    }
}

/** 群組的名稱、成員、加人和退出。 */
@Composable
fun GroupDetails(
    group: FriendGroup,
    friends: List<FriendStatus>,
    myUid: String?,
    busy: Boolean,
    onRename: (String) -> Unit,
    onAdd: (FriendStatus) -> Unit,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier,
    myMascot: Mascot = Mascot.KAKA,
) {
    var name by rememberSaveable(group.name) { mutableStateOf(group.name) }
    var leaving by remember { mutableStateOf(false) }
    if (leaving) {
        AlertDialog(
            onDismissRequest = { leaving = false },
            title = { Text("退出「${group.name}」？") },
            text = {
                Text(
                    if (group.members.size > 1) "你會看不到這個群組，之前說的話會留著。想回來要請群組裡的好友再加你。"
                    else "你是最後一個人，整段聊天會一起刪掉。",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    leaving = false
                    onLeave()
                }) { Text("退出") }
            },
            dismissButton = { TextButton(onClick = { leaving = false }) { Text("取消") } },
        )
    }
    val outside = friends.filter { it.uid !in group.members }
    Column(modifier.padding(start = 20.dp, end = 20.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("群組設定", style = MaterialTheme.typography.headlineSmall)
        TextBox(value = name, onValueChange = { name = it.take(FriendGroup.NAME_MAX) }, placeholder = "群組名稱")
        if (name.isNotBlank() && name.trim() != group.name) {
            PrimaryButton(text = "儲存名稱", enabled = !busy, onClick = { onRename(name) })
        }
        SectionLabel("成員（${group.members.size}）")
        GroupCard {
            Column(Modifier.padding(vertical = 4.dp)) {
                group.members.forEachIndexed { i, uid ->
                    if (i > 0) PersonDivider()
                    MemberRow(group.memberName(uid, friends, myUid), if (uid == myUid) myMascot else mascotOf(friends.firstOrNull { it.uid == uid }?.mascot))
                }
            }
        }
        if (outside.isNotEmpty() && group.members.size < FriendGroup.MAX) {
            SectionLabel("加好友進來")
            GroupCard {
                Column(Modifier.padding(vertical = 4.dp)) {
                    outside.forEachIndexed { i, f ->
                        if (i > 0) PersonDivider()
                        MemberRow(f.name, mascotOf(f.mascot)) { PillButton("加入", { onAdd(f) }, enabled = !busy) }
                    }
                }
            }
            Text("新成員看得到以前的留言。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TextButton(onClick = { leaving = true }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
            Text("退出群組", color = MaterialTheme.colorScheme.error)
        }
    }
}
