package app.fitbite.core.data

import android.content.Context

/** 置頂的好友，只存在這支手機上，不會讓對方知道。 */
object PinnedFriends {
    private const val PREFS = "pinned_friends"
    private const val KEY = "uids"

    fun get(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(KEY, emptySet()).orEmpty().toSet()

    /** 切換置頂，回傳新的集合。 */
    fun toggle(context: Context, uid: String): Set<String> {
        val now = get(context)
        val next = if (uid in now) now - uid else now + uid
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putStringSet(KEY, next).apply()
        return next
    }
}
