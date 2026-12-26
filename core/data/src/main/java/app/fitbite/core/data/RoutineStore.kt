package app.fitbite.core.data

import android.content.Context
import app.fitbite.core.model.DayClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 作息：一天從幾點開始（夜班用）與旅行期間。改動會立刻套用到 [DayClock]。 */
class RoutineStore private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("routine", Context.MODE_PRIVATE)

    data class State(val dayStartHour: Int = 0, val trips: List<LongRange> = emptyList())

    private val _state = MutableStateFlow(
        State(
            dayStartHour = prefs.getInt("day_start", 0).coerceIn(0, 23),
            trips = prefs.getString("trips", "").orEmpty().split(',').mapNotNull { part ->
                val (from, to) = part.split('~').takeIf { it.size == 2 } ?: return@mapNotNull null
                (from.toLongOrNull() ?: return@mapNotNull null)..(to.toLongOrNull() ?: return@mapNotNull null)
            },
        ),
    )
    val state: StateFlow<State> = _state.asStateFlow()

    init {
        apply(_state.value)
    }

    fun setDayStart(hour: Int) = save(_state.value.copy(dayStartHour = hour.coerceIn(0, 23)))

    /** 從今天起旅行 [days] 天（含今天）。 */
    fun startTrip(days: Int) {
        val today = DayClock.today().toEpochDay()
        save(_state.value.copy(trips = past(today) + listOf(today..today + days.coerceIn(1, 60) - 1)))
    }

    /** 提早回來：旅行算到昨天為止。 */
    fun endTrip() = save(_state.value.copy(trips = past(DayClock.today().toEpochDay())))

    /** 今天以前的旅行；還沒結束的截到昨天。 */
    private fun past(today: Long): List<LongRange> =
        _state.value.trips.map { it.first..minOf(it.last, today - 1) }.filterNot { it.isEmpty() }

    private fun save(s: State) {
        prefs.edit()
            .putInt("day_start", s.dayStartHour)
            .putString("trips", s.trips.joinToString(",") { "${it.first}~${it.last}" })
            .apply()
        apply(s)
        _state.value = s
    }

    private fun apply(s: State) {
        DayClock.startHour = s.dayStartHour
        DayClock.trips = s.trips
    }

    companion object {
        @Volatile
        private var instance: RoutineStore? = null

        fun getInstance(context: Context): RoutineStore =
            instance ?: synchronized(this) { instance ?: RoutineStore(context.applicationContext).also { instance = it } }
    }
}
