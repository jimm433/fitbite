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

    private const val KEY_QUIET = "quiet_night"

    fun quietNight(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_QUIET, false)

    fun setQuietNight(context: Context, on: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_QUIET, on).apply()
    }

    private const val KEY_SNOOZE_DAY = "snooze_day"

    private fun today(): Long = java.time.LocalDate.now().toEpochDay()

    /** 今天是不是按了「今天先安靜」。 */
    fun snoozedToday(context: Context): Boolean {
        val day = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_SNOOZE_DAY, -1L).takeIf { it >= 0 }
        return FriendNotifyKind.isSnoozed(day, today())
    }

    fun setSnoozedToday(context: Context, on: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong(KEY_SNOOZE_DAY, if (on) today() else -1L).apply()
    }

    /** 這個通知編號現在可以發嗎（不在分類裡的，例如好友邀請，一律可以；夜間勿擾時全部先不發）。 */
    fun allows(context: Context, id: Int): Boolean {
        if (quietNight(context) && FriendNotifyKind.isQuietHour(java.time.LocalTime.now().hour)) return false
        if (snoozedToday(context)) return false
        return FriendNotifyKind.of(id)?.let { isOn(context, it) } ?: true
    }
}
