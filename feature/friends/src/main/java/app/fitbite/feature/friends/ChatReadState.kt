package app.fitbite.feature.friends

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 上次看每位好友聊天的時間，只存在這支手機。 */
internal object ChatReadState {
    private const val PREFS = "chat_read_state"
    private const val READ = "read_"

    private val _version = MutableStateFlow(0)

    /** 每次看過聊天就加一，讓清單和分頁上的數字跟著更新。 */
    val version: StateFlow<Int> = _version.asStateFlow()

    fun markRead(context: Context, uid: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong(READ + uid, System.currentTimeMillis()).apply()
        _version.value++
    }

    /** 沒看過是 0。 */
    fun readAt(context: Context, uid: String): Long =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(READ + uid, 0L)
}
