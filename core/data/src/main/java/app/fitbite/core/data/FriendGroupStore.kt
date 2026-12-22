package app.fitbite.core.data

import android.content.Context
import app.fitbite.core.domain.FriendGroups

/** 好友分組，只存在這支手機，對方看不到。 */
object FriendGroupStore {
    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences("friend_groups", Context.MODE_PRIVATE)

    fun all(context: Context): Map<String, String> =
        prefs(context).all.mapNotNull { (k, v) -> (v as? String)?.takeIf { it in FriendGroups.PRESETS }?.let { k to it } }.toMap()

    /** 傳 null 就取消分組。 */
    fun set(context: Context, uid: String, group: String?) {
        prefs(context).edit().apply {
            if (group == null || group !in FriendGroups.PRESETS) remove(uid) else putString(uid, group)
        }.apply()
    }
}
