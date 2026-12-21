package app.fitbite.core.data

import android.content.Context

/** 記下我和每位好友「同一天都有記錄」的日子，只存在這支手機。 */
object DuoDays {
    private const val PREFS = "duo_days"
    private const val KEEP_DAYS = 400

    fun get(context: Context, uid: String): Set<Long> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(uid, emptySet()).orEmpty()
            .mapNotNull { it.toLongOrNull() }.toSet()

    /** 和所有好友裡最長的一段「一起記錄」連續天數。 */
    fun bestRun(context: Context): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.all.keys.maxOfOrNull { app.fitbite.core.domain.Achievements.longestRun(get(context, it)) } ?: 0
    }

    /** [from]..[to] 之間，有幾天至少和一位好友一起記錄。 */
    fun daysBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.all.keys.flatMap { get(context, it) }.filter { it in from..to }.toSet().size
    }

    fun record(context: Context, uid: String, day: Long) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val days = get(context, uid)
        if (day in days) return
        val kept = (days + day).filter { it > day - KEEP_DAYS }.map { it.toString() }.toSet()
        prefs.edit().putStringSet(uid, kept).apply()
    }
}
