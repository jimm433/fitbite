package app.fitbite.feature.friends

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** 好友邀請通知上的「接受」按鈕：不用打開 App 就成為好友。 */
class AcceptReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(EXTRA_FRIENDSHIP_ID) ?: return
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0)
        val app = context.applicationContext
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = FriendsRepository.getInstance(app)
                if (repo.available && repo.signedIn) repo.accept(id)
            } catch (_: Exception) {
                // 離線：通知照樣收起來，App 裡還能接受。
            } finally {
                NotificationManagerCompat.from(app).cancel(notificationId)
                pending.finish()
            }
        }
    }

    companion object {
        const val EXTRA_FRIENDSHIP_ID = "friendship_id"
        const val EXTRA_NOTIFICATION_ID = "notification_id"
    }
}
