package app.fitbite.feature.reminder

import android.Manifest
import android.annotation.SuppressLint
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
import app.fitbite.core.data.PetEventStore
import app.fitbite.core.data.RewardStore
import app.fitbite.core.domain.PetEvent
import app.fitbite.core.model.DayClock
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/** 官方活動開始時通知一次。看過信箱、藏起夥伴或關掉通知的人不會收到。 */
class PetEventWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val store = PetEventStore.getInstance(applicationContext)
        store.refresh()
        tell(applicationContext, store.events.value)
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "pet-event"
        private const val CHANNEL_ID = "pet_events"
        private const val NOTIFICATION_ID = 4302

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<PetEventWorker>(3, TimeUnit.HOURS, 1, TimeUnit.HOURS).build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        /** 有新活動就通知，一檔最多一次；回傳有沒有送出。安靜時段先不送，之後那一輪再通知。 */
        suspend fun tell(context: Context, events: List<PetEvent>): Boolean {
            val rules = NotificationRules.getInstance(context)
            if (!rules.state.value.events || !canNotify(context)) return false
            if (!MascotRepository.getInstance(context).preference.first().visible) return false
            val store = PetEventStore.getInstance(context)
            val state = RewardStore.getInstance(context).state.value
            val today = DayClock.today().toEpochDay()
            val event = events.firstOrNull { it.worthTelling(state, today) && !store.told(it) } ?: return false
            if (!rules.takeSlot()) return false
            store.markTold(event)
            notify(context, event.title, event.text)
            return true
        }

        private fun canNotify(context: Context): Boolean =
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

        @SuppressLint("MissingPermission") // tell 已經看過了。
        private fun notify(context: Context, title: String, text: String) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "官方活動", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "官方活動開始時通知一次"
                },
            )
            val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)?.putExtra("app.fitbite.OPEN_TAB", "mail")
            val content = launch?.let {
                PendingIntent.getActivity(context, 45, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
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
