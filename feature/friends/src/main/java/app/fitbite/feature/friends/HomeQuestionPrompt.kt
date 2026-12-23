package app.fitbite.feature.friends

import app.fitbite.core.designsystem.component.cardShadow
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fitbite.core.domain.DailyQuestion
import java.time.LocalDate

/** 首頁：有好友、今天還沒回答今日一問時，提醒一下；點了到好友分頁。 */
@Composable
fun HomeQuestionPrompt(onOpen: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { FriendsRepository.getInstance(context) }
    if (!repo.available) return
    val account by repo.account.collectAsStateWithLifecycle(initialValue = null)
    val friends by remember { repo.friendStatuses }.collectAsStateWithLifecycle(initialValue = emptyList())
    val inbox by remember { repo.inbox }.collectAsStateWithLifecycle(initialValue = emptyList())
    val today = LocalDate.now().toEpochDay()
    val me = account ?: return
    if (me.paused || friends.isEmpty() || me.answerOn(today) != null) return
    val answered = friends.count { it.answerOn(today) != null }
    // 今天有好友「問問你」：提示改成誰想知道你的答案。
    val zone = java.time.ZoneId.systemDefault()
    val asked = DailyQuestion.askedLine(
        inbox.filter {
            it.type == app.fitbite.core.domain.FriendInteraction.ASK_ANSWER &&
                java.time.Instant.ofEpochMilli(it.createdAtMillis).atZone(zone).toLocalDate().toEpochDay() == today
        }.map { it.fromName },
    )
    Surface(
        modifier = Modifier.cardShadow().fillMaxWidth().clickable(onClick = onOpen),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                if (answered > 0) "今日一問 · $answered 位好友回答了" else "今日一問",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(DailyQuestion.questionOf(today), style = MaterialTheme.typography.titleSmall)
            Text(
                if (asked != null) "$asked，點這裡去回答 →" else "點這裡去回答 →",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
