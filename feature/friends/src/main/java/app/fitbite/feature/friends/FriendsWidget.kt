package app.fitbite.feature.friends

import android.content.Context
import android.content.Intent
import kotlinx.coroutines.flow.first
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import app.fitbite.core.domain.FriendSquad
import app.fitbite.core.domain.FriendStatus
import androidx.glance.LocalSize
import androidx.glance.appwidget.SizeMode
import java.time.LocalDate

private val Bg = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF1C1D20))
private val Ink = ColorProvider(day = Color(0xFF17181A), night = Color(0xFFF5F5F6))
private val InkSoft = ColorProvider(day = Color(0xFF64676D), night = Color(0xFFAEB1B8))
private val Sage = ColorProvider(day = Color(0xFF17181A), night = Color(0xFFFFD83D))

/** 好友小工具：桌面上看朋友今天記錄了沒、連續幾天。 */
class FriendsWidget : GlanceAppWidget() {
    // 依實際大小排版：越高顯示越多位，夠寬時多一行小隊進度與心情。
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = FriendsRepository.getInstance(context)
        val signedIn = repo.available && repo.signedIn
        val friends = if (signedIn) {
            try {
                val nick = app.fitbite.core.data.FriendNicknames.getInstance(context)
                repo.friendStatusesOnce().map { it.copy(name = nick.display(it.uid, it.name)) }
            } catch (_: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }
        val today = LocalDate.now().toEpochDay()
        val welcomedBack = app.fitbite.core.data.WelcomeBackDays.today(context, today)
        val meQuestsDone = today in app.fitbite.core.data.SocialStats.questCompleteDays(context)
        val myAnswer = if (signedIn) {
            try {
                repo.account.first()?.answerOn(today)
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }
        val hugged = friends.filter { repo.sentToday(it.uid, app.fitbite.core.domain.FriendInteraction.HUG) }.map { it.uid }.toSet()
        val happySent = friends.filter { repo.sentToday(it.uid, app.fitbite.core.domain.FriendInteraction.HAPPY_TOO) }.map { it.uid }.toSet()
        // 最近收到的互動（回謝不算），用來看連續互相關心；讀不到就不顯示。
        val inboxItems: List<InboxItem> = if (signedIn && friends.isNotEmpty()) {
            try {
                kotlinx.coroutines.withTimeoutOrNull(3000) { repo.inbox.first() }.orEmpty()
            } catch (_: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }
        val receivedDays: Map<String, Set<Long>> = inboxItems
            .filter { it.type != app.fitbite.core.domain.FriendInteraction.THANKS }
            .groupBy { it.fromUid }
            .mapValues { (_, items) -> items.map { it.receivedDay() }.toSet() }
        val receivedToday = inboxItems.count { it.type != app.fitbite.core.domain.FriendInteraction.THANKS && it.receivedDay() == today }
        // 今天揪我、跟我問候，我還沒回的好友：名字旁標 💌。
        val toAnswer = inboxItems
            .filter { (app.fitbite.core.domain.FriendFeed.inviteLine(it.type) != null || it.type == app.fitbite.core.domain.FriendInteraction.STRETCH) && it.receivedDay() == today }
            .filterNot { repo.sentToday(it.fromUid, it.type) || repo.sentToday(it.fromUid, app.fitbite.core.domain.FriendInteraction.THANKS) }
            .map { it.fromUid }
            .toSet()
        val ateWell = friends.filter { repo.sentToday(it.uid, app.fitbite.core.domain.FriendInteraction.EAT_WELL) }.map { it.uid }.toSet()
        val activeChallenges = if (signedIn) {
            try {
                repo.activeChallengesOnce(today)
            } catch (_: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }
        val challenge = activeChallenges.maxByOrNull { it.startDay }
        val open = (context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: Intent(Intent.ACTION_MAIN).setPackage(context.packageName)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra("app.fitbite.OPEN_TAB", "friends")
        }
        provideContent {
            val size = LocalSize.current
            val wide = size.width >= 250.dp
            var rows = (((size.height.value - 40) / 22).toInt()).coerceIn(1, 8)
            // 夠高才多一行挑戰進度，不擠掉好友。
            val showChallenge = challenge != null && rows >= 3
            if (showChallenge) rows -= 1
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(Bg)
                    .cornerRadius(24.dp)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .clickable(actionStartActivity(open)),
            ) {
                val base = if (wide && friends.isNotEmpty()) {
                    "好友今天 · " + FriendSquad.of(friends, today).headline()
                } else {
                    "好友今天"
                }
                val title = (app.fitbite.core.domain.FriendInteraction.holidayEmoji(today)?.let { "$it $base" } ?: base) +
                    app.fitbite.core.domain.CareHint.widgetReceivedSuffix(receivedToday)
                Text(title, style = TextStyle(color = InkSoft, fontSize = 11.sp), maxLines = 1)
                if (showChallenge && challenge != null) {
                    Text(
                        challenge.widgetLine(today),
                        style = TextStyle(color = Sage, fontSize = 11.sp, fontWeight = FontWeight.Medium),
                        maxLines = 1,
                    )
                }
                // 寬版：今天大家的心情。
                if (wide) {
                    app.fitbite.core.domain.Mood.boardLine(friends, today)?.let {
                        Text(it.removePrefix("今天大家的"), style = TextStyle(color = InkSoft, fontSize = 11.sp), maxLines = 1)
                    }
                    if (signedIn) {
                        app.fitbite.core.domain.DailyQuestion.widgetLine(
                            friends.count { it.answerOn(today) != null }, friends.size, myAnswer != null,
                        )?.let { Text(it, style = TextStyle(color = InkSoft, fontSize = 11.sp), maxLines = 1) }
                    }
                }
                Spacer(GlanceModifier.height(4.dp))
                when {
                    !signedIn -> Hint("登入好友功能後顯示")
                    friends.isEmpty() -> Hint("加個朋友，這裡會顯示大家的今天")
                    else -> {
                        // 今天生日的排最前面，再來是今天好友紀念日的，其次是還沒記錄的，方便提醒。
                        val ordered = friends.sortedWith(
                            compareByDescending<FriendStatus> { app.fitbite.core.domain.Birthday.isToday(it.birthday, today) }
                                .thenByDescending {
                                    app.fitbite.core.domain.FriendDays.isAnniversary(
                                        app.fitbite.core.domain.FriendDays.daysTogether(it.friendSinceDay, today),
                                    )
                                }
                                .thenBy { it.loggedOn(today) },
                        )
                        ordered.take(rows).forEach { f ->
                            // 點某位好友直接打開跟對方的聊天。
                            val openChat = Intent(open).putExtra(PendingChat.EXTRA_UID, f.uid)
                            FriendRow(
                                f, today, showMood = wide, onClick = actionStartActivity(openChat), back = f.uid in welcomedBack,
                                challengeMark = app.fitbite.core.domain.ChallengeTogether.widgetMark(activeChallenges, f.uid, today),
                                careMark = app.fitbite.core.domain.CareHint.widgetMark(f, today, f.uid in hugged) +
                                    app.fitbite.core.domain.CareHint.hungryMark(f, today, f.uid in ateWell) +
                                    app.fitbite.core.domain.CareHint.happyMark(f, today, f.uid in happySent) +
                                    app.fitbite.core.domain.CareHint.questsMark(f, today, meQuestsDone) +
                                    app.fitbite.core.domain.DailyQuestion.widgetMark(f.answerOn(today), myAnswer) +
                                    app.fitbite.core.domain.CareHint.answerMark(f.uid in toAnswer) +
                                    app.fitbite.core.domain.CareHint.streakMark(
                                        app.fitbite.core.domain.MutualCare.streak(
                                            app.fitbite.core.data.InteractionDays.get(context, f.uid),
                                            receivedDays[f.uid].orEmpty(),
                                            today,
                                        ),
                                    ),
                            )
                        }
                        if (ordered.size > rows) {
                            Text(
                                "還有 ${ordered.size - rows} 位",
                                style = TextStyle(color = InkSoft, fontSize = 11.sp),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }

    companion object {
        suspend fun refreshAll(context: Context) {
            val manager = GlanceAppWidgetManager(context)
            if (manager.getGlanceIds(FriendsWidget::class.java).isEmpty()) return
            FriendsWidget().updateAll(context)
        }
    }
}

@androidx.compose.runtime.Composable
private fun Hint(text: String) {
    Text(text, style = TextStyle(color = Ink, fontSize = 13.sp), maxLines = 2)
}

@androidx.compose.runtime.Composable
private fun FriendRow(
    f: FriendStatus,
    today: Long,
    showMood: Boolean = false,
    onClick: androidx.glance.action.Action? = null,
    back: Boolean = false,
    challengeMark: String = "",
    careMark: String = "",
) {
    val logged = f.loggedOn(today)
    val mood = if (showMood) f.moodOn(today) else null
    val base = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp)
    Row(modifier = if (onClick != null) base.clickable(onClick) else base, verticalAlignment = Alignment.CenterVertically) {
        Text(
            buildString {
                append(f.name)
                append(app.fitbite.core.domain.Birthday.widgetMark(f.birthday, today))
                append(app.fitbite.core.domain.FriendDays.widgetMark(f.friendSinceDay, today))
                // 今天隔了幾天又回來記錄。
                if (back && f.loggedOn(today)) append(" 👋")
                if (!f.paused) append(challengeMark)
                append(careMark)
                if (mood != null) append(" ${mood.emoji}")
                // 寬版也顯示這週小目標的圖示。
                if (showMood) f.weekGoalOn(today)?.let { append(" ${it.emoji}") }
            },
            style = TextStyle(color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Medium),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight(),
        )
        Text(
            when {
                f.paused -> "—"
                logged -> "✓ ${f.streak} 天"
                else -> app.fitbite.core.domain.FriendSquad.nearMilestoneOf(f, today)?.let { "差 1 天到 $it 🔥" } ?: "還沒記"
            },
            style = TextStyle(color = if (logged) Sage else InkSoft, fontSize = 12.sp),
            maxLines = 1,
        )
    }
}

class FriendsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FriendsWidget()
}
