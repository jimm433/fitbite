package app.fitbite.feature.friends

import app.fitbite.core.designsystem.component.cardShadow
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fitbite.core.domain.FriendInteraction
import app.fitbite.core.mascot.MascotAnimation
import app.fitbite.core.model.Mascot
import app.fitbite.core.model.MascotAction
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

/** 首頁上方：今天有朋友來加油或來拜訪時顯示，點了打開和對方的對話。 */
@Composable
fun FriendVisitBanner(onOpen: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { FriendsRepository.getInstance(context) }
    if (!repo.available) return
    val inbox by repo.inbox.collectAsStateWithLifecycle(initialValue = emptyList())
    val today = LocalDate.now()
    val todays = inbox.filter {
        !it.read && it.createdAtMillis.let { ms ->
            java.time.Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate() == today
        }
    }
    val latest = todays.firstOrNull() ?: return
    val mascot = Mascot.entries.firstOrNull { it.name == latest.fromMascot } ?: Mascot.KAKA
    val action = when (latest.type) {
        FriendInteraction.WATER, FriendInteraction.WATER_CHEERS, FriendInteraction.TEA_BREAK, FriendInteraction.WATER_BOTTLE -> MascotAction.WATER
        FriendInteraction.VISIT, FriendInteraction.HELLO -> MascotAction.WAVE
        FriendInteraction.SNACK, FriendInteraction.BENTO, FriendInteraction.FRUIT, FriendInteraction.VEGGIE, FriendInteraction.BRUNCH, FriendInteraction.MEAL_PREP, FriendInteraction.SLOW_EAT, FriendInteraction.COOK, FriendInteraction.TRY_NEW, FriendInteraction.WARM_SOUP, FriendInteraction.GROCERY -> MascotAction.FRUIT
        FriendInteraction.PHONE_DOWN, FriendInteraction.BEDTIME_STRETCH, FriendInteraction.REST_DAY, FriendInteraction.LUNCH_NAP -> MascotAction.SLEEP
        FriendInteraction.WEEKEND_WALK, FriendInteraction.EVENING_WALK, FriendInteraction.STRETCH, FriendInteraction.SUNSHINE, FriendInteraction.STAIRS, FriendInteraction.PICNIC, FriendInteraction.POSTURE, FriendInteraction.SUNSET -> MascotAction.WALK
        else -> MascotAction.CHEER
    }
    val fromName = remember(latest.fromUid, latest.fromName) {
        app.fitbite.core.data.FriendNicknames.getInstance(context).display(latest.fromUid, latest.fromName)
    }
    val text = app.fitbite.core.domain.VisitBannerText.of(latest.type, fromName, mascot.nameZh, latest.text)
    // 首頁直接回謝：對方送的不是回謝、今天也還沒回謝過才顯示。
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    // 晚安、擊掌、打招呼、節日祝福：改成回送同一種。
    val mirror = FriendInteraction.mirrorLabel(latest.type)
    val replyType = if (mirror != null) latest.type else FriendInteraction.THANKS
    var thanked by androidx.compose.runtime.saveable.rememberSaveable(latest.id) {
        androidx.compose.runtime.mutableStateOf(repo.sentToday(latest.fromUid, replyType))
    }
    val canThank = latest.type != FriendInteraction.THANKS && latest.fromUid.isNotBlank()
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.cardShadow().fillMaxWidth().clickable {
            // 直接打開和這位好友的對話。
            PendingChat.uid.value = latest.fromUid
            onOpen()
        },
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            MascotAnimation(mascot, action, modifier = Modifier.size(56.dp))
            Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
                Text(
                    if (todays.size > 1) "今天還有 ${todays.size - 1} 則好友互動 · 點我看看" else "點我看看",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
            if (canThank) {
                androidx.compose.material3.TextButton(
                    onClick = {
                        thanked = true
                        scope.launch {
                            try {
                                repo.send(latest.fromUid, replyType)
                            } catch (_: Exception) {
                                thanked = false
                            }
                        }
                    },
                    enabled = !thanked,
                ) { Text(if (thanked) (if (mirror != null) "已送出" else "已回謝") else (mirror ?: "回謝")) }
            }
        }
    }
}
