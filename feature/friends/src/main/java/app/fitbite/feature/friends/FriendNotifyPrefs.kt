package app.fitbite.feature.friends

import android.content.Context
import app.fitbite.core.domain.FriendNotifyKind

/** 每種好友通知開或關（預設全開），只存在這支手機。 */
object FriendNotifyPrefs {
    private const val PREFS = "friend_notify"

    fun isOn(context: Context, kind: FriendNotifyKind): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(kind.name, true)

    fun set(context: Context, kind: FriendNotifyKind, on: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(kind.name, on).apply()
    }

    /** 這個通知編號現在可以發嗎（不在分類裡的，例如好友邀請，一律可以）。 */
    fun allows(context: Context, id: Int): Boolean = FriendNotifyKind.of(id)?.let { isOn(context, it) } ?: true
}
