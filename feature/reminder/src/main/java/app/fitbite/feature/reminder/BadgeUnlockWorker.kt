package app.fitbite.feature.reminder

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
import app.fitbite.core.data.BadgeProgress
import java.util.concurrent.TimeUnit

/** 每隔幾小時檢查一次，有新解鎖的成就徽章就通知一聲。 */
class BadgeUnlockWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val ctx = applicationContext
        // 安靜時段先不檢查，之後那一輪再通知，才不會漏掉。
        if (app.fitbite.core.data.NotificationRules.getInstance(ctx).isQuietNow()) return Result.success()
        val fresh = BadgeProgress.takeNewlyUnlocked(ctx)
        if (fresh.isNotEmpty()) {
            val title = if (fresh.size == 1) "解鎖新徽章：${fresh.first().title} 🏅" else "解鎖 ${fresh.size} 個新徽章 🏅"
            val text = fresh.joinToString("、") { "「${it.title}」${it.description}" } + "。到「我的 → 成就徽章」看看吧！"
            notify(ctx, title, text)
        }
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "badge-unlock"
        private const val CHANNEL_ID = "badges"
        private const val NOTIFICATION_ID = 4301

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<BadgeUnlockWorker>(3, TimeUnit.HOURS, 1, TimeUnit.HOURS).build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        private fun notify(context: Context, title: String, text: String) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "成就徽章", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "解鎖新的成就徽章時通知"
                },
            )
            val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
            val content = launch?.let {
                PendingIntent.getActivity(context, 44, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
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
