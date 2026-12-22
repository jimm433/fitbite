package app.fitbite.feature.friends

import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow

/** 從留言通知點進來時，要直接打開跟哪位好友的聊天。 */
object PendingChat {
    const val EXTRA_UID = "app.fitbite.OPEN_CHAT"

    val uid = MutableStateFlow<String?>(null)

    fun takeFrom(intent: Intent?) {
        intent?.getStringExtra(EXTRA_UID)?.takeIf { it.isNotBlank() }?.let { uid.value = it }
    }
}
