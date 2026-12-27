package app.fitbite.core.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** 火花用：和每位好友哪幾天你傳過、哪幾天對方傳過（留言、貼圖、互動都算），只存在這支手機。 */
object SparkDays {
    private const val PREFS = "spark_days"
    private const val KEEP_DAYS = 1_000
    private val changes = MutableStateFlow(0)

    /** 每次有新的日子就加一，畫面靠它更新。 */
    val version: StateFlow<Int> = changes.asStateFlow()

    /** 以前送過的互動日子也算進來。 */
    fun sent(context: Context, uid: String): Set<Long> = read(context, "sent/$uid") + InteractionDays.get(context, uid)

    fun got(context: Context, uid: String): Set<Long> = read(context, "got/$uid")

    @Synchronized
    fun record(context: Context, uid: String, sent: Set<Long> = emptySet(), got: Set<Long> = emptySet()) {
        val a = add(context, "sent/$uid", sent, sent(context, uid))
        val b = add(context, "got/$uid", got, got(context, uid))
        if (a || b) changes.update { it + 1 }
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun read(context: Context, key: String): Set<Long> =
        prefs(context).getStringSet(key, emptySet()).orEmpty().mapNotNull { it.toLongOrNull() }.toSet()

    private fun add(context: Context, key: String, days: Set<Long>, known: Set<Long>): Boolean {
        if (days.isEmpty() || read(context, key).containsAll(days)) return false
        val all = known + days
        val kept = all.filter { it > all.max() - KEEP_DAYS }.map { it.toString() }.toSet()
        prefs(context).edit().putStringSet(key, kept).apply()
        return true
    }
}
