package app.fitbite.feature.friends

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import app.fitbite.core.domain.FriendInteraction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** 通知上的「回謝」按鈕：不用打開 App 就回一句謝謝。 */
class ThankReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // 一次送給多位（例如分組全員到齊時幫大家加油），或只送一位。
        val uids = intent.getStringArrayExtra(EXTRA_UIDS)?.filter { it.isNotBlank() }
            ?: listOfNotNull(intent.getStringExtra(EXTRA_UID))
        if (uids.isEmpty()) return
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0)
        // 預設是回謝；生日通知會帶 BIRTHDAY，直接送生日快樂。
        val type = intent.getStringExtra(EXTRA_TYPE)
            ?.let { name -> FriendInteraction.entries.firstOrNull { it.name == name } }
            ?: FriendInteraction.THANKS
        val app = context.applicationContext
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = FriendsRepository.getInstance(app)
                if (repo.available && repo.signedIn) {
                    uids.filterNot { repo.sentToday(it, type) }.forEach { uid ->
                        try {
                            repo.send(uid, type)
                        } catch (_: Exception) {
                            // 一位失敗不影響其他人。
                        }
                    }
                }
            } catch (_: Exception) {
                // 離線或今天已回謝過：通知照樣收起來，App 裡還能再回。
            } finally {
                NotificationManagerCompat.from(app).cancel(notificationId)
                pending.finish()
            }
        }
    }

    companion object {
        const val EXTRA_UID = "uid"
        const val EXTRA_UIDS = "uids"
        const val EXTRA_NOTIFICATION_ID = "notification_id"
        const val EXTRA_TYPE = "type"
    }
}
