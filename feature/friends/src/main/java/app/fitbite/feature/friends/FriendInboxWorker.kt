package app.fitbite.feature.friends

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/**
 * 免費方案沒有推播伺服器，改由背景每 15 分鐘看一次有沒有新的好友互動，有就跳通知。
 */
class FriendInboxWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val repo = FriendsRepository.getInstance(applicationContext)
        if (!repo.available || !repo.signedIn) return Result.success()
        val items = try {
            repo.recentInbox()
        } catch (_: Exception) {
            return Result.retry()
        }
        val prefs = applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val lastSeen = prefs.getLong(KEY_LAST, 0L)
        val fresh = items.filter { !it.read && it.createdAtMillis > lastSeen }
        if (fresh.isNotEmpty()) {
            notify(applicationContext, fresh)
            prefs.edit().putLong(KEY_LAST, fresh.maxOf { it.createdAtMillis }).apply()
        }
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "friend-inbox"
        private const val CHANNEL_ID = "friends"
        private const val PREFS = "friends_notify"
        private const val KEY_LAST = "last_notified"
        private const val NOTIFICATION_ID = 4100

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<FriendInboxWorker>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }

        private fun notify(context: Context, items: List<InboxItem>) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "好友互動", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "朋友幫你加油、提醒你喝水時通知你"
                },
            )
            val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
                ?.putExtra("app.fitbite.OPEN_TAB", "friends")
            val content = launch?.let {
                PendingIntent.getActivity(context, 41, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            }
            val latest = items.maxBy { it.createdAtMillis }
            val title = if (items.size == 1) latest.fromName else "${items.size} 則好友互動"
            val text = if (items.size == 1) latest.type.message else items.joinToString("、") { "${it.fromName}${it.type.label}" }
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_friends)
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
