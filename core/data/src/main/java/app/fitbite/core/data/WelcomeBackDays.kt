package app.fitbite.core.data

import android.content.Context

/** 記下「隔了幾天又回來記錄」的好友（uid@日子），讓好友動態、小工具與一週回顧能提一句。只存在這支手機、留 14 天。 */
object WelcomeBackDays {
    private const val PREFS = "welcome_back"
    private const val KEY_EVENTS = "events"
    private const val KEEP_DAYS = 14

    private fun events(context: Context): List<Pair<String, Long>> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(KEY_EVENTS, emptySet()).orEmpty()
            .mapNotNull { e -> e.substringAfterLast('@').toLongOrNull()?.let { e.substringBeforeLast('@') to it } }

    fun today(context: Context, day: Long): Set<String> =
        events(context).filter { it.second == day }.map { it.first }.toSet()

    /** [from]..[to] 之間有幾位不同的好友回來記錄。 */
    fun friendsBetween(context: Context, from: Long, to: Long): Int =
        events(context).filter { it.second in from..to }.map { it.first }.toSet().size

    fun record(context: Context, uids: Collection<String>, day: Long) {
        if (uids.isEmpty()) return
        val kept = (events(context) + uids.map { it to day })
            .filter { it.second > day - KEEP_DAYS }
            .map { "${it.first}@${it.second}" }
            .toSet()
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putStringSet(KEY_EVENTS, kept).apply()
    }
}
