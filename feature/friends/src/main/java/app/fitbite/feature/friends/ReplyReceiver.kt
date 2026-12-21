package app.fitbite.feature.friends

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** 留言通知上的「回覆」：直接在通知裡打字回給好友。 */
class ReplyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val uid = intent.getStringExtra(EXTRA_UID) ?: return
        val text = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(KEY_TEXT)?.toString()?.trim()
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0)
        val app = context.applicationContext
        if (text.isNullOrEmpty()) {
            NotificationManagerCompat.from(app).cancel(notificationId)
            return
        }
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = FriendsRepository.getInstance(app)
                if (repo.available && repo.signedIn) {
                    repo.sendMessage(uid, text)
                    ChatReadState.markRead(app, uid)
                }
            } catch (_: Exception) {
                // 離線時送不出去；打開 App 的聊天還能再回。
            } finally {
                NotificationManagerCompat.from(app).cancel(notificationId)
                pending.finish()
            }
        }
    }

    companion object {
        const val EXTRA_UID = "uid"
        const val EXTRA_NOTIFICATION_ID = "notification_id"
        const val KEY_TEXT = "reply_text"
    }
}
