package app.fitbite.feature.reminder

import app.fitbite.core.model.DayClock
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.fitbite.core.data.MascotRepository
import app.fitbite.core.data.NotificationRules
import app.fitbite.core.data.ProfileRepository
import app.fitbite.core.data.ReminderRepository
import app.fitbite.core.data.WaterRepository
import app.fitbite.core.domain.Hydration
import kotlinx.coroutines.flow.first
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/** 喝水提醒：約每 2 小時看一次，喝水進度落後才提醒。 */
class WaterReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val ctx = applicationContext
        if (!ReminderRepository.getInstance(ctx).waterEnabled.first()) return Result.success()
        val now = LocalDateTime.now()
        val today = DayClock.dayOf(now).toEpochDay()
        val drank = WaterRepository.getInstance(ctx).mlFor(today).first()
        val goal = Hydration.goalMl(ProfileRepository.getInstance(ctx).profile.first()?.weightKg ?: 60.0)
        if (Hydration.shouldRemind(now.hour * 60 + now.minute, drank, goal)) {
            val mascot = MascotRepository.getInstance(ctx).preference.first().mascot
            notify(ctx, "該喝水囉", "${mascot.nameZh}提醒你：今天喝了 $drank / $goal ml，起來喝一杯吧！")
        }
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "water-reminder"
        private const val CHANNEL_ID = "water_reminder"
        private const val NOTIFICATION_ID = 4200

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<WaterReminderWorker>(2, TimeUnit.HOURS, 30, TimeUnit.MINUTES).build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }

        private fun notify(context: Context, title: String, text: String) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (!NotificationRules.getInstance(context).takeSlot()) return
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "喝水提醒", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "喝水進度落後時提醒你"
                },
            )
            val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
            val content = launch?.let {
                PendingIntent.getActivity(context, 42, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            }
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_fitbite)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(content)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }
}
