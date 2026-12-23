package app.fitbite.core.data

import android.content.Context

/** 靜音通知的好友：不跳這些好友的通知，只存在這支手機上，對方不會知道。 */
object MutedFriends {
    private const val PREFS = "muted_friends"
    private const val KEY = "uids"

    fun get(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(KEY, emptySet()).orEmpty().toSet()

    /** 切換靜音，回傳新的集合。 */
    fun toggle(context: Context, uid: String): Set<String> {
        val now = get(context)
        val next = if (uid in now) now - uid else now + uid
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putStringSet(KEY, next).apply()
        return next
    }
}
