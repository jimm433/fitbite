package app.fitbite.core.data

import android.content.Context
import app.fitbite.core.domain.FriendNickname
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 幫好友取的暱稱，只存在這支手機，對方不會知道。 */
class FriendNicknames private constructor(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("friend_nicknames", Context.MODE_PRIVATE)

    private val _all = MutableStateFlow(load())
    val all: StateFlow<Map<String, String>> = _all.asStateFlow()

    private fun load(): Map<String, String> =
        prefs.all.mapNotNull { (k, v) -> (v as? String)?.let { k to it } }.toMap()

    fun get(uid: String): String? = prefs.getString(uid, null)

    /** 有暱稱用暱稱，給通知和小工具用。 */
    fun display(uid: String, name: String): String = FriendNickname.display(name, get(uid))

    /** 傳空字串或 null 就清掉暱稱。 */
    fun set(uid: String, nickname: String?) {
        val clean = FriendNickname.clean(nickname)
        prefs.edit().apply { if (clean == null) remove(uid) else putString(uid, clean) }.apply()
        _all.value = load()
    }

    companion object {
        @Volatile private var instance: FriendNicknames? = null

        fun getInstance(context: Context): FriendNicknames =
            instance ?: synchronized(this) { instance ?: FriendNicknames(context).also { instance = it } }
    }
}
