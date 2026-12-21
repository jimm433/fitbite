package app.fitbite.core.data

import android.content.Context

/** 別人發起、自己不想再看到的挑戰：只在這支手機上藏起來，不會通知任何人。 */
object HiddenChallenges {
    private const val PREFS = "hidden_challenges"
    private const val KEY = "ids"

    fun get(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(KEY, emptySet()).orEmpty().toSet()

    /** 藏起來並回傳新的集合；[keep] 是目前還看得到的挑戰 id，用來清掉已經不存在的舊資料。 */
    fun hide(context: Context, id: String, keep: Collection<String>): Set<String> {
        val next = (get(context) intersect keep.toSet()) + id
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putStringSet(KEY, next).apply()
        return next
    }
}
