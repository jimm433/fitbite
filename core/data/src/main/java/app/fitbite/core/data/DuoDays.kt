package app.fitbite.core.data

import android.content.Context

/** 記下我和每位好友「同一天都有記錄」的日子，只存在這支手機。 */
object DuoDays {
    private const val PREFS = "duo_days"
    private const val KEEP_DAYS = 400

    fun get(context: Context, uid: String): Set<Long> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(uid, emptySet()).orEmpty()
            .mapNotNull { it.toLongOrNull() }.toSet()

    fun record(context: Context, uid: String, day: Long) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val days = get(context, uid)
        if (day in days) return
        val kept = (days + day).filter { it > day - KEEP_DAYS }.map { it.toString() }.toSet()
        prefs.edit().putStringSet(uid, kept).apply()
    }
}
