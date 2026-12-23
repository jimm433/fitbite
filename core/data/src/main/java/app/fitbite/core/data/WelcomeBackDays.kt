package app.fitbite.core.data

import android.content.Context

/** 記下今天「隔了幾天又回來記錄」的好友，讓好友動態也能提一句。只存在這支手機、只留當天。 */
object WelcomeBackDays {
    private const val PREFS = "welcome_back"
    private const val KEY_DAY = "day"
    private const val KEY_UIDS = "uids"

    fun today(context: Context, day: Long): Set<String> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getLong(KEY_DAY, -1L) != day) return emptySet()
        return prefs.getStringSet(KEY_UIDS, emptySet()).orEmpty()
    }

    fun record(context: Context, uids: Collection<String>, day: Long) {
        if (uids.isEmpty()) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit().putLong(KEY_DAY, day).putStringSet(KEY_UIDS, today(context, day) + uids).apply()
    }
}
