package app.fitbite.feature.health

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Health Connect 同步的本機設定與最後同步時間。換手機後要重新授權，所以不放進備份。 */
class HealthSettings private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("health_sync", Context.MODE_PRIVATE)

    data class State(val writeOn: Boolean, val lastReadMillis: Long?, val lastWriteMillis: Long?)

    private val _state = MutableStateFlow(read())
    val state: StateFlow<State> = _state.asStateFlow()

    private fun time(key: String) = prefs.getLong(key, 0L).takeIf { it > 0 }

    private fun read() = State(prefs.getBoolean(KEY_WRITE, false), time(KEY_LAST_READ), time(KEY_LAST_WRITE))

    fun setWriteOn(on: Boolean) {
        prefs.edit().putBoolean(KEY_WRITE, on).apply()
        _state.value = read()
    }

    fun markRead() = mark(KEY_LAST_READ)

    fun markWritten() = mark(KEY_LAST_WRITE)

    private fun mark(key: String) {
        prefs.edit().putLong(key, System.currentTimeMillis()).apply()
        _state.value = read()
    }

    /** 某天上次寫出去的內容摘要，沒變就不用重寫。 */
    internal fun writtenFingerprint(day: Long): Int? =
        prefs.getInt(DAY_PREFIX + day, 0).takeIf { prefs.contains(DAY_PREFIX + day) }

    internal fun setWritten(day: Long, fingerprint: Int, oldestDay: Long) {
        val editor = prefs.edit().putInt(DAY_PREFIX + day, fingerprint)
        prefs.all.keys.filter { it.startsWith(DAY_PREFIX) }
            .filter { (it.removePrefix(DAY_PREFIX).toLongOrNull() ?: 0) < oldestDay }
            .forEach { editor.remove(it) }
        editor.apply()
    }

    companion object {
        private const val KEY_WRITE = "write_on"
        private const val KEY_LAST_READ = "last_read"
        private const val KEY_LAST_WRITE = "last_write"
        private const val DAY_PREFIX = "day_"

        @Volatile
        private var instance: HealthSettings? = null

        fun getInstance(context: Context): HealthSettings =
            instance ?: synchronized(this) { instance ?: HealthSettings(context.applicationContext).also { instance = it } }
    }
}
