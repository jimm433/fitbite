package app.fitbite.feature.friends

import android.content.Context
import android.content.Intent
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
import app.fitbite.core.domain.FriendStatus
import java.time.LocalDate

private val Bg = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF161819))
private val Ink = ColorProvider(day = Color(0xFF141617), night = Color(0xFFF2F2EF))
private val InkSoft = ColorProvider(day = Color(0xFF5E6468), night = Color(0xFFA7ADB1))
private val Sage = ColorProvider(day = Color(0xFF5F7F6A), night = Color(0xFF9CB8A5))

/** 好友小工具：桌面上看朋友今天記錄了沒、連續幾天。 */
class FriendsWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = FriendsRepository.getInstance(context)
        val signedIn = repo.available && repo.signedIn
        val friends = if (signedIn) {
            try {
                repo.friendStatusesOnce()
            } catch (_: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }
        val today = LocalDate.now().toEpochDay()
        val open = (context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: Intent(Intent.ACTION_MAIN).setPackage(context.packageName)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra("app.fitbite.OPEN_TAB", "friends")
        }
        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(Bg)
                    .cornerRadius(24.dp)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .clickable(actionStartActivity(open)),
            ) {
                Text("好友今天", style = TextStyle(color = InkSoft, fontSize = 11.sp), maxLines = 1)
                Spacer(GlanceModifier.height(4.dp))
                when {
                    !signedIn -> Hint("登入好友功能後顯示")
                    friends.isEmpty() -> Hint("還沒有好友，去加一個吧")
                    else -> friends.take(4).forEach { FriendRow(it, today) }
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
private fun FriendRow(f: FriendStatus, today: Long) {
    val logged = f.loggedOn(today)
    Row(modifier = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            f.name,
            style = TextStyle(color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Medium),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight(),
        )
        Text(
            when {
                f.paused -> "—"
                logged -> "✓ ${f.streak} 天"
                else -> "還沒記"
            },
            style = TextStyle(color = if (logged) Sage else InkSoft, fontSize = 12.sp),
            maxLines = 1,
        )
    }
}

class FriendsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FriendsWidget()
}
