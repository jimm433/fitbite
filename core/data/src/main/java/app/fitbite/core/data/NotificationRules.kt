package app.fitbite.core.data

import android.content.Context
import app.fitbite.core.domain.NotificationPolicy
import app.fitbite.core.domain.NotificationPolicy.WeightReminder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import java.time.LocalTime

/** 所有通知共用的規則：安靜時段、每天最多幾則、體重提醒、活動通知。 */
class NotificationRules private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("notification_rules", Context.MODE_PRIVATE)

    data class State(
        val quietOn: Boolean = true,
        val quietStart: Int = 22 * 60,
        val quietEnd: Int = 7 * 60,
        /** 每天最多幾則提醒，null 是不限。 */
        val dailyCap: Int? = 4,
        val weight: WeightReminder = WeightReminder.OFF,
        /** 官方活動開始時通知一次。 */
        val events: Boolean = true,
    )

    private val _state = MutableStateFlow(read())
    val state: StateFlow<State> = _state.asStateFlow()

    private fun read(): State {
        val d = State()
        return State(
            quietOn = prefs.getBoolean("quiet_on", d.quietOn),
            quietStart = prefs.getInt("quiet_start", d.quietStart),
            quietEnd = prefs.getInt("quiet_end", d.quietEnd),
            dailyCap = prefs.getInt("daily_cap", d.dailyCap ?: 0).takeIf { it > 0 },
            weight = WeightReminder.entries.firstOrNull { it.name == prefs.getString("weight", null) } ?: d.weight,
            events = prefs.getBoolean("events", d.events),
        )
    }

    fun update(transform: (State) -> State) {
        val s = transform(_state.value)
        prefs.edit()
            .putBoolean("quiet_on", s.quietOn)
            .putInt("quiet_start", s.quietStart)
            .putInt("quiet_end", s.quietEnd)
            .putInt("daily_cap", s.dailyCap ?: 0)
            .putString("weight", s.weight.name)
            .putBoolean("events", s.events)
            .apply()
        _state.value = s
    }

    fun isQuietNow(): Boolean {
        val s = _state.value
        val now = LocalTime.now()
        return s.quietOn && NotificationPolicy.isQuiet(now.hour * 60 + now.minute, s.quietStart, s.quietEnd)
    }

    /**
     * App 自己的提醒要送出前呼叫，可以送就算一則。
     * [userChoseTime]：使用者自己指定的時間（用餐提醒），不受安靜時段限制。
     */
    @Synchronized
    fun takeSlot(userChoseTime: Boolean = false): Boolean {
        if (!userChoseTime && isQuietNow()) return false
        val today = LocalDate.now().toEpochDay()
        val sent = if (prefs.getLong("sent_day", -1L) == today) prefs.getInt("sent_count", 0) else 0
        if (!NotificationPolicy.underCap(sent, _state.value.dailyCap)) return false
        prefs.edit().putLong("sent_day", today).putInt("sent_count", sent + 1).apply()
        return true
    }

    companion object {
        @Volatile
        private var instance: NotificationRules? = null

        fun getInstance(context: Context): NotificationRules =
            instance ?: synchronized(this) { instance ?: NotificationRules(context.applicationContext).also { instance = it } }
    }
}
