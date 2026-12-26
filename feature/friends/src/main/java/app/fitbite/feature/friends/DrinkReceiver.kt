package app.fitbite.feature.friends

import app.fitbite.core.model.DayClock
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import app.fitbite.core.data.WaterRepository
import app.fitbite.core.domain.Hydration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

/** 好友提醒喝水的通知上「喝了一杯」：直接記一杯水。 */
class DrinkReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0)
        val app = context.applicationContext
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                WaterRepository.getInstance(app).add(DayClock.today().toEpochDay(), Hydration.CUP_ML)
            } catch (_: Exception) {
                // 記不起來就算了，App 裡還能再記。
            } finally {
                NotificationManagerCompat.from(app).cancel(notificationId)
                pending.finish()
            }
        }
    }

    companion object {
        const val EXTRA_NOTIFICATION_ID = "notification_id"
    }
}
