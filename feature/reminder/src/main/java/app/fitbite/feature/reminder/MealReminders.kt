package app.fitbite.feature.reminder

import app.fitbite.core.model.DayClock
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
import app.fitbite.core.data.DiaryRepository
import app.fitbite.core.data.FastingStore
import app.fitbite.core.data.MascotRepository
import app.fitbite.core.data.NotificationRules
import app.fitbite.core.data.ReminderRepository
import app.fitbite.core.domain.ReminderSchedule
import app.fitbite.core.model.MealType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * 用餐提醒：每天三個時段（可在「我的」調整），該餐還沒記錄才通知。
 * 用不精確的 AlarmManager 鬧鐘（不需要精確鬧鐘權限），每次響完再排下一次。
 */
object MealReminders {
    private const val CHANNEL_ID = "meal_reminder"
    private const val ACTION_FIRE = "app.fitbite.reminder.FIRE"
    private const val EXTRA_MEAL = "meal"
    private const val REQUEST_CODE = 1001

    suspend fun scheduleNext(context: Context) {
        val times = ReminderRepository.getInstance(context).times.first()
        val (at, meal) = ReminderSchedule.next(LocalDateTime.now(), times)
        val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val alarm = context.getSystemService(AlarmManager::class.java) ?: return
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pendingIntent(context, meal))
    }

    fun cancel(context: Context) {
        val alarm = context.getSystemService(AlarmManager::class.java) ?: return
        alarm.cancel(pendingIntent(context, MealType.BREAKFAST))
    }

    private fun pendingIntent(context: Context, meal: MealType): PendingIntent {
        val intent = Intent(context, MealReminderReceiver::class.java)
            .setAction(ACTION_FIRE)
            .putExtra(EXTRA_MEAL, meal.name)
        // 同一個 requestCode + action：新的排程會取代舊的，取消時也能對到。
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    internal suspend fun onFire(context: Context, meal: MealType) {
        val enabled = ReminderRepository.getInstance(context).enabled.first()
        if (!enabled) return
        val today = DayClock.today().toEpochDay()
        val alreadyLogged = DiaryRepository.getInstance(context).entriesFor(today).first().any { it.mealType == meal }
        // 斷食時不吃的那一餐（例如早餐）不用提醒。
        val skipped = FastingStore.activePlan(context)?.let { plan -> plan.meals.none { it.type == meal } } ?: false
        if (!alreadyLogged && !skipped) notify(context, meal)
        scheduleNext(context)
    }

    private suspend fun notify(context: Context, meal: MealType) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (!NotificationRules.getInstance(context).takeSlot(userChoseTime = true)) return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "用餐提醒", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "早餐、午餐、晚餐還沒記錄時提醒你"
            },
        )
        val mascot = MascotRepository.getInstance(context).preference.first().mascot
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val content = launch?.let {
            // 點通知直接打開這一餐的「記一筆」。每餐的 requestCode 不同，才不會互相蓋掉。
            it.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            it.putExtra("app.fitbite.OPEN_TAB", "search:${meal.name}")
            PendingIntent.getActivity(context, REQUEST_CODE + 1 + meal.ordinal, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_fitbite)
            .setContentTitle("${meal.labelZh}記錄了嗎？")
            .setContentText(ReminderSchedule.message(meal, mascot.nameZh))
            .setContentIntent(content)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(meal.ordinal, notification)
    }

    internal fun mealFrom(intent: Intent): MealType? =
        intent.getStringExtra(EXTRA_MEAL)?.let { runCatching { MealType.valueOf(it) }.getOrNull() }

    internal fun isFire(intent: Intent) = intent.action == ACTION_FIRE
}

class MealReminderReceiver : BroadcastReceiver() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext
        scope.launch {
            try {
                val meal = MealReminders.mealFrom(intent)
                if (MealReminders.isFire(intent) && meal != null) {
                    MealReminders.onFire(app, meal)
                } else if (ReminderRepository.getInstance(app).enabled.first()) {
                    // 開機、更新 App 或改時區後重新排程。
                    MealReminders.scheduleNext(app)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
