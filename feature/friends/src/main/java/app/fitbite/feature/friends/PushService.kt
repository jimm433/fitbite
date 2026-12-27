package app.fitbite.feature.friends

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** 即時通知：收到就馬上檢查一次，內容和通知都由 [FriendInboxWorker] 處理，靜音和安靜時段才會一致。 */
class PushService : FirebaseMessagingService() {

    override fun onMessageReceived(message: RemoteMessage) = FriendInboxWorker.checkNow(applicationContext)

    override fun onNewToken(token: String) {
        val app = applicationContext
        CoroutineScope(Dispatchers.IO).launch { FriendsRepository.getInstance(app).savePushToken(token) }
    }
}
