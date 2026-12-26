package app.fitbite.feature.reminder

import app.fitbite.core.model.DayClock
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.fitbite.core.data.NotificationRules
import app.fitbite.core.data.WeightRepository
import app.fitbite.core.domain.NotificationPolicy
import kotlinx.coroutines.flow.first
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/** 量體重提醒：早上那段時間、當天還沒記錄才提醒，一天最多一次。 */
class WeightReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val ctx = applicationContext
        val rules = NotificationRules.getInstance(ctx)
        val now = LocalDateTime.now()
        val today = DayClock.dayOf(now).toEpochDay()
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getLong(KEY_LAST_DAY, -1L) == today) return Result.success()
        val recorded = WeightRepository.getInstance(ctx).history(today).first().any { it.epochDay == today }
        val due = NotificationPolicy.shouldRemindWeight(rules.state.value.weight, now.dayOfWeek.value, now.hour, recorded)
        if (due && notify(ctx, rules)) prefs.edit().putLong(KEY_LAST_DAY, today).apply()
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "weight-reminder"
        private const val CHANNEL_ID = "weight_reminder"
        private const val NOTIFICATION_ID = 4210
        private const val PREFS = "weight_reminder"
        private const val KEY_LAST_DAY = "last_day"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<WeightReminderWorker>(2, TimeUnit.HOURS, 30, TimeUnit.MINUTES).build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }

        private fun notify(context: Context, rules: NotificationRules): Boolean {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                return false
            }
            val manager = context.getSystemService(NotificationManager::class.java) ?: return false
            if (!rules.takeSlot()) return false
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "量體重提醒", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "早上提醒你量體重"
                },
            )
            val content = context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
                it.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                it.putExtra("app.fitbite.OPEN_TAB", "weight")
                PendingIntent.getActivity(context, 45, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            }
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_fitbite)
                .setContentTitle("要不要量一下體重？")
                .setContentText("固定在早上量最準，數字上下一點很正常，看趨勢就好。")
                .setContentIntent(content)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            return true
        }
    }
}
