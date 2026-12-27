package app.fitbite.feature.friends

import app.fitbite.core.designsystem.component.ThinBar
import app.fitbite.core.designsystem.component.TextBox
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.designsystem.component.SegmentedSelector
import app.fitbite.core.domain.Challenge
import app.fitbite.core.mascot.MascotAnimation
import app.fitbite.core.model.Mascot
import app.fitbite.core.model.MascotAction
import app.fitbite.core.domain.FriendStatus

@Composable
internal fun ChallengeCard(
    challenge: Challenge,
    today: Long,
    myUid: String?,
    onDelete: () -> Unit,
    /** 退出別人發起的挑戰。 */
    onLeave: () -> Unit,
    /** 可以送提醒的對象（必須是自己的好友）。 */
    remindable: List<String> = emptyList(),
    busy: Boolean = false,
    onRemind: (List<String>) -> Unit = {},
    /** 全員完成或剛結束時，可以一鍵擊掌的好友。 */
    highFivable: List<String> = emptyList(),
    onHighFive: (List<String>) -> Unit = {},
    /** 挑戰結束後「再約一次」；null 表示不顯示（例如成員都不是自己的好友）。 */
    onAgain: (() -> Unit)? = null,
    /** 不是自己發起的挑戰，結束後可以在這支手機上藏起來。 */
    onHide: (() -> Unit)? = null,
) {
    var confirm by remember { mutableStateOf(false) }
    var confirmHide by remember { mutableStateOf(false) }
    if (confirmHide && onHide != null) {
        AlertDialog(
            onDismissRequest = { confirmHide = false },
            title = { Text("不再顯示這個挑戰？") },
            text = { Text("只會在你的手機上藏起來，其他人不會知道。") },
            confirmButton = { TextButton(onClick = { confirmHide = false; onHide() }) { Text("不顯示") } },
            dismissButton = { TextButton(onClick = { confirmHide = false }) { Text("取消") } },
        )
    }
    var confirmLeave by remember { mutableStateOf(false) }
    if (confirmLeave) {
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text("退出這個挑戰？") },
            text = { Text("你的名字和進度會從挑戰裡移除，其他人可以繼續。") },
            confirmButton = { TextButton(onClick = { confirmLeave = false; onLeave() }) { Text("退出") } },
            dismissButton = { TextButton(onClick = { confirmLeave = false }) { Text("取消") } },
        )
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("刪除這個挑戰？") },
            text = { Text("所有成員都會看不到這個挑戰。") },
            confirmButton = { TextButton(onClick = { confirm = false; onDelete() }) { Text("刪除") } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("取消") } },
        )
    }
    val finished = challenge.isFinished(today)
    FriendsPanel {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${challenge.type.label} ${challenge.days} 天", style = MaterialTheme.typography.titleMedium)
                    Text(
                        when {
                            finished -> "已結束 · 團隊完成 ${(challenge.teamProgress() * 100).toInt()}%"
                            challenge.everyoneDone(today) -> "${challenge.dayLabel(today)} · 今天大家都完成了！"
                            else -> "${challenge.dayLabel(today)} · 團隊完成 ${(challenge.teamProgress() * 100).toInt()}%"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!finished) {
                        challenge.allDoneStreakLabel(today)?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                if (!finished && challenge.everyoneDone(today)) {
                    // 今天大家都完成了：卡卡出來歡呼一下。
                    MascotAnimation(Mascot.KAKA, MascotAction.CHEER, modifier = Modifier.size(48.dp))
                }
                if (challenge.ownerUid == myUid) {
                    TextButton(onClick = { confirm = true }) { Text("刪除") }
                } else if (!finished) {
                    TextButton(onClick = { confirmLeave = true }) { Text("退出") }
                } else if (onHide != null) {
                    TextButton(onClick = { confirmHide = true }) { Text("不顯示") }
                }
            }
            if (challenge.type == Challenge.Type.STEPS && !finished) {
                Text(
                    "走到 ${Challenge.STEPS_GOAL} 步會自動打勾（打開好友頁時讀一次步數）。需要先在「我的 → 身體與目標」授權 Health Connect；步數本身不會分享。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (challenge.note.isNotBlank()) {
                Text("「${challenge.note}」", style = MaterialTheme.typography.bodyMedium)
            }
            challenge.members.forEach { m ->
                val done = challenge.doneCount(m)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        (if (m.uid == myUid) "我" else m.name) + if (today in m.doneDays) " ✓" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.width(96.dp),
                        maxLines = 1,
                    )
                    ThinBar(
                        fraction = done.toFloat() / challenge.days.coerceAtLeast(1),
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    )
                    Text("$done/${challenge.days}", style = MaterialTheme.typography.labelMedium)
                }
            }
            if (highFivable.isNotEmpty()) {
                TextButton(onClick = { onHighFive(highFivable) }, enabled = !busy) {
                    Text("跟大家擊掌 ✋（${highFivable.size} 位）")
                }
            }
            if (finished && onAgain != null) {
                TextButton(onClick = onAgain, enabled = !busy) { Text("再約一次") }
            }
            if (remindable.isNotEmpty()) {
                TextButton(onClick = { onRemind(remindable) }, enabled = !busy) {
                    Text("提醒還沒完成的 ${remindable.size} 位")
                }
            }
        }
    }
}

@Composable
internal fun CreateChallengeDialog(
    friends: List<FriendStatus>,
    onDismiss: () -> Unit,
    onCreate: (Challenge.Type, Int, List<FriendStatus>, String) -> Unit,
    today: Long = java.time.LocalDate.now().toEpochDay(),
    only: String? = null,
    group: Set<String>? = null,
) {
    val suggestion = remember(friends, today) { app.fitbite.core.domain.ChallengeSuggestion.of(friends, today) }
    var type by remember { mutableStateOf(suggestion.type) }
    var days by remember { mutableStateOf(Challenge.LENGTH_OPTIONS.first()) }
    // 好友不多時預設全勾，少點一步。
    var picked by remember {
        mutableStateOf(Challenge.initialPick(friends, only, group))
    }
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("發起挑戰") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (type == suggestion.type) {
                    Text(
                        "推薦：${suggestion.reason}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(
                    "從今天開始，大家每天${type.verb}就打勾。是一起完成，不是比賽。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                // 種類多，分兩排才放得下。
                Challenge.Type.entries.chunked(3).forEach { row ->
                    SegmentedSelector(row.map { it to it.label }, type, { type = it })
                }
                SegmentedSelector(Challenge.LENGTH_OPTIONS.map { it to "$it 天" }, days, { days = it })
                TextBox(
                    value = note,
                    onValueChange = { note = it.take(Challenge.NOTE_MAX) },
                    placeholder = "給大家一句話（選填）",
                )
                SectionLabel("邀請好友")
                friends.forEach { f ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Checkbox(
                            checked = f.uid in picked,
                            onCheckedChange = { picked = if (it) picked + f.uid else picked - f.uid },
                        )
                        Text(f.name)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onCreate(type, days, friends.filter { it.uid in picked }, note) },
                enabled = picked.isNotEmpty() && picked.size <= 9,
            ) { Text("開始") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
