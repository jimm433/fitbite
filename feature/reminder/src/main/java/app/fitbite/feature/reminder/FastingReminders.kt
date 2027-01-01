package app.fitbite.feature.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.fitbite.core.data.FastingStore
import app.fitbite.core.data.NotificationRules
import app.fitbite.core.domain.Fasting
import app.fitbite.core.domain.Fasting.Event
import app.fitbite.core.domain.Fasting.Phase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * 斷食時間的提醒：可以吃了、還有一小時。做法和 [MealReminders] 一樣，響完再排下一次。
 * 內容只提醒「去吃」，不催人撐著。
 */
object FastingReminders {
    private const val CHANNEL_ID = "fasting"
    private const val ACTION_FIRE = "app.fitbite.reminder.FASTING"
    private const val EXTRA_EVENT = "event"
    private const val REQUEST_CODE = 1101

    /** 依現在的設定重新排下一則；沒開或不需要提醒時取消。 */
    suspend fun sync(context: Context) {
        val alarm = context.getSystemService(AlarmManager::class.java) ?: return
        val plan = FastingStore.activePlan(context)
        if (plan == null || !FastingStore.getInstance(context).state.value.remind) {
            alarm.cancel(pendingIntent(context, Event.OPEN))
            return
        }
        val (at, event) = Fasting.nextEvent(plan, LocalDateTime.now())
        val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pendingIntent(context, event))
    }

    private fun pendingIntent(context: Context, event: Event): PendingIntent = PendingIntent.getBroadcast(
        context,
        REQUEST_CODE,
        Intent(context, FastingReminderReceiver::class.java).setAction(ACTION_FIRE).putExtra(EXTRA_EVENT, event.name),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    internal suspend fun onReceive(context: Context, intent: Intent) {
        val event = Event.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_EVENT) }
        if (intent.action == ACTION_FIRE && event != null) tell(context, event, LocalDateTime.now())
        sync(context)
    }

    /** 有送出通知時回傳 true。 */
    suspend fun tell(context: Context, event: Event, at: LocalDateTime): Boolean {
        val state = FastingStore.getInstance(context).state.value
        val plan = FastingStore.activePlan(context) ?: return false
        if (!state.remind) return false
        // 鬧鐘可能晚到，也可能這次先不斷食；已經不在吃東西的時間就不送。
        if (Fasting.now(plan, at, state.restUntil).phase != Phase.EATING) return false
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        if (!NotificationRules.getInstance(context).takeSlot(userChoseTime = true)) return false
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "斷食時間", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "可以開始吃，和快到最後時間的時候提醒你"
            },
        )
        val content = context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
            it.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            it.putExtra("app.fitbite.OPEN_TAB", "fasting")
            PendingIntent.getActivity(context, REQUEST_CODE + 1, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }
        val (title, text) = when (event) {
            Event.OPEN -> "可以吃東西了" to "好好吃一頓，今天吃到 ${Fasting.clock(plan.close)}。"
            Event.CLOSING -> "${Fasting.clock(plan.close)} 前吃完就好" to "最後一餐還沒吃的話，現在吃剛好，不要跳過。"
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_fitbite)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(content)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(REQUEST_CODE, notification)
        return true
    }
}

class FastingReminderReceiver : BroadcastReceiver() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext
        scope.launch {
            try {
                FastingReminders.onReceive(app, intent)
            } finally {
                pending.finish()
            }
        }
    }
}
