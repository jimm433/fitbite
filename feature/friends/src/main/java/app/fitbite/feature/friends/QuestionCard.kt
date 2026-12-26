package app.fitbite.feature.friends

import app.fitbite.core.designsystem.component.TextBox
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.fitbite.core.domain.DailyQuestion
import app.fitbite.core.domain.FriendStatus

/** 今日一問：每天一題輕鬆的問題，大家的回答互相看得到。 */
@Composable
internal fun QuestionCard(
    today: Long,
    myAnswer: String?,
    friends: List<FriendStatus>,
    busy: Boolean,
    onAnswer: (String) -> Unit,
    likedToday: (String) -> Boolean = { true },
    onLike: (FriendStatus) -> Unit = {},
    onLikeAll: (List<String>) -> Unit = {},
    askedToday: (String) -> Boolean = { true },
    onAskAll: (List<String>) -> Unit = {},
) {
    var editing by rememberSaveable(today) { mutableStateOf(myAnswer == null) }
    var draft by rememberSaveable(today) { mutableStateOf(myAnswer.orEmpty()) }
    val answers = friends.mapNotNull { f -> f.answerOn(today)?.let { f.name to it } }
    var liked by remember(today) { mutableStateOf(emptySet<String>()) }
    var asked by remember(today) { mutableStateOf(emptySet<String>()) }
    FriendsPanel {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("今日一問", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(DailyQuestion.questionOf(today), style = MaterialTheme.typography.titleMedium)
            if (editing || myAnswer == null) {
                TextBox(
                    value = draft,
                    onValueChange = { draft = it.take(DailyQuestion.ANSWER_MAX) },
                    placeholder = "寫下你的回答，好友看得到",
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (myAnswer != null) {
                        TextButton(onClick = { editing = false; draft = myAnswer }) { Text("取消") }
                    }
                    FilledTonalButton(
                        onClick = { onAnswer(draft); editing = false },
                        enabled = !busy && draft.isNotBlank(),
                    ) { Text("分享回答") }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "我：$myAnswer",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { editing = true }, enabled = !busy) { Text("修改") }
                }
            }
            if (answers.isEmpty()) {
                Text(
                    "好友還沒回答，先分享你的吧！",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val same = answers.count { app.fitbite.core.domain.FriendFeed.sameAnswer(it.second, myAnswer) }
                DailyQuestion.answeredLine(answers.size, friends.size, same)?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                val likable = DailyQuestion.likable(friends, today) { it in liked || likedToday(it) }
                if (likable.size >= 2) {
                    TextButton(onClick = { liked = liked + likable; onLikeAll(likable) }, enabled = !busy) {
                        Text("全部按讚 👍（${likable.size} 位）")
                    }
                }
                friends.forEach { f ->
                    val answer = f.answerOn(today) ?: return@forEach
                    val mark = if (app.fitbite.core.domain.FriendFeed.sameAnswer(answer, myAnswer)) "（跟你一樣）" else ""
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${f.name}：$answer$mark", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        // 直接在這裡按讚（一天一次）。
                        if (f.uid !in liked && !likedToday(f.uid)) {
                            TextButton(onClick = { liked = liked + f.uid; onLike(f) }, enabled = !busy) { Text("讚 👍") }
                        }
                    }
                }
            }
            // 你回答了：一次問問還沒回答的好友。
            val askable = DailyQuestion.askable(myAnswer != null, friends, today) { it in asked || askedToday(it) }
            if (askable.isNotEmpty()) {
                TextButton(onClick = { asked = asked + askable; onAskAll(askable) }, enabled = !busy) {
                    Text("問問還沒回答的 ${askable.size} 位 💭")
                }
            }
        }
    }
}
