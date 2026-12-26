package app.fitbite.core.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 首頁健康建議卡（目標調整、吃太少提醒）上次處理的日子，避免天天出現。 */
class AdviceStore private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("advice", Context.MODE_PRIVATE)

    data class State(val adjustDay: Long?, val lowIntakeDay: Long?)

    private val _state = MutableStateFlow(read())
    val state: StateFlow<State> = _state.asStateFlow()

    private fun day(key: String): Long? = prefs.getLong(key, -1L).takeIf { it >= 0 }

    private fun read() = State(day(KEY_ADJUST), day(KEY_LOW))

    fun adjustHandled(today: Long) = put(KEY_ADJUST, today)

    fun lowIntakeHandled(today: Long) = put(KEY_LOW, today)

    private fun put(key: String, today: Long) {
        prefs.edit().putLong(key, today).apply()
        _state.value = read()
    }

    companion object {
        private const val KEY_ADJUST = "adjust_day"
        private const val KEY_LOW = "low_intake_day"

        @Volatile
        private var instance: AdviceStore? = null

        fun getInstance(context: Context): AdviceStore =
            instance ?: synchronized(this) { instance ?: AdviceStore(context.applicationContext).also { instance = it } }
    }
}
