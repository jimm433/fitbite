package app.fitbite.core.data

import android.content.Context
import app.fitbite.core.domain.FriendNote

/** 幫好友記的小備註，只存在這支手機，對方看不到。 */
object FriendNotes {
    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences("friend_notes", Context.MODE_PRIVATE)

    fun get(context: Context, uid: String): String? = prefs(context).getString(uid, null)

    /** 傳空字串或 null 就清掉備註。 */
    fun set(context: Context, uid: String, note: String?) {
        val clean = FriendNote.clean(note)
        prefs(context).edit().apply { if (clean == null) remove(uid) else putString(uid, clean) }.apply()
    }
}
