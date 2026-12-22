package app.fitbite.core.data

import android.content.Context

/** 記下我送互動給每位好友的日子（收到的另外從收件匣算），只存在這支手機。 */
object InteractionDays {
    private const val PREFS = "interaction_days"
    private const val KEEP_DAYS = 120

    fun get(context: Context, uid: String): Set<Long> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(uid, emptySet()).orEmpty()
            .mapNotNull { it.toLongOrNull() }.toSet()

    /** 有送任何好友互動的日子（所有好友合起來）。 */
    fun allDays(context: Context): Set<Long> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).all.keys.flatMap { get(context, it) }.toSet()

    /** 這段日子裡我送過互動的好友有幾位。 */
    fun friendsBetween(context: Context, from: Long, to: Long): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).all.keys.count { uid -> get(context, uid).any { it in from..to } }

    fun record(context: Context, uid: String, day: Long) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val days = get(context, uid)
        if (day in days) return
        val kept = (days + day).filter { it > day - KEEP_DAYS }.map { it.toString() }.toSet()
        prefs.edit().putStringSet(uid, kept).apply()
    }
}
