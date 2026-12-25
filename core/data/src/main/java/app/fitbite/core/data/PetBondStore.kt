package app.fitbite.core.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 摸摸夥伴的天數（親密度），存在本機。一天只算一次。 */
class PetBondStore private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("pet_bond", Context.MODE_PRIVATE)

    data class State(val days: Int, val lastDay: Long)

    private val _state = MutableStateFlow(read())
    val state: StateFlow<State> = _state.asStateFlow()

    private fun read() = State(prefs.getInt(KEY_DAYS, 0), prefs.getLong(KEY_LAST, -1L))

    /** 今天第一次摸摸時加一天，回傳是否有加。 */
    fun pet(today: Long): Boolean {
        val s = read()
        if (s.lastDay == today) return false
        prefs.edit().putInt(KEY_DAYS, s.days + 1).putLong(KEY_LAST, today).apply()
        _state.value = State(s.days + 1, today)
        return true
    }

    companion object {
        private const val KEY_DAYS = "days"
        private const val KEY_LAST = "last_day"

        @Volatile
        private var instance: PetBondStore? = null

        fun getInstance(context: Context): PetBondStore =
            instance ?: synchronized(this) { instance ?: PetBondStore(context.applicationContext).also { instance = it } }
    }
}
