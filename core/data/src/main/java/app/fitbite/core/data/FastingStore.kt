package app.fitbite.core.data

import android.content.Context
import app.fitbite.core.domain.Fasting
import app.fitbite.core.model.ProfileSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import java.time.LocalDateTime
import java.time.Year

/** 斷食時間的設定。只記選了什麼，不記斷食時數或次數，也不會分享給好友。 */
class FastingStore private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("fasting", Context.MODE_PRIVATE)

    data class State(
        /** 問題的答案；null 是還沒回答過。 */
        val answers: Fasting.Answers? = null,
        /** 現在用的時間；null 是沒有開。 */
        val plan: Fasting.Plan? = null,
        /** 「這次先不斷食」到什麼時候。 */
        val restUntil: LocalDateTime? = null,
        val remind: Boolean = false,
    ) {
        /** 個人資料改了（例如懷孕、體重變輕）就先停下來，不用使用者自己記得關。 */
        fun activePlan(profile: ProfileSettings?): Fasting.Plan? = plan?.takeIf {
            profile != null && Fasting.block(Fasting.Body.of(profile, Year.now().value), answers?.conditions.orEmpty()) == null
        }
    }

    private val _state = MutableStateFlow(read())
    val state: StateFlow<State> = _state.asStateFlow()

    private fun read() = State(
        answers = Fasting.Answers.decode(prefs.getString("answers", null)),
        plan = prefs.getInt("hours", 0).takeIf { it in Fasting.HOURS }?.let {
            Fasting.Plan(it, prefs.getInt("open", 8 * 60).mod(Fasting.DAY))
        },
        restUntil = prefs.getString("rest_until", null)?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() },
        remind = prefs.getBoolean("remind", false),
    )

    @Synchronized
    private fun update(transform: (State) -> State) {
        val s = transform(_state.value)
        prefs.edit()
            .putString("answers", s.answers?.encode())
            .putInt("hours", s.plan?.fastHours ?: 0)
            .putInt("open", s.plan?.open ?: 0)
            .putString("rest_until", s.restUntil?.toString())
            .putBoolean("remind", s.remind)
            .apply()
        _state.value = s
    }

    /** [plan] 是 null 時只記住答案（不建議斷食的人）。 */
    fun start(answers: Fasting.Answers, plan: Fasting.Plan?) = update { it.copy(answers = answers, plan = plan, restUntil = null) }

    /** 關掉；答案留著，下次打開不用重新回答。 */
    fun stop() = update { it.copy(plan = null, restUntil = null) }

    /** 這次先不斷食，到下一次開始吃的時間為止。 */
    fun rest(until: LocalDateTime?) = update { it.copy(restUntil = until) }

    fun setRemind(on: Boolean) = update { it.copy(remind = on) }

    companion object {
        @Volatile
        private var instance: FastingStore? = null

        fun getInstance(context: Context): FastingStore =
            instance ?: synchronized(this) { instance ?: FastingStore(context.applicationContext).also { instance = it } }

        /** 現在真的在用的時間，沒開或不適合時是 null。 */
        suspend fun activePlan(context: Context): Fasting.Plan? {
            val s = getInstance(context).state.value
            return if (s.plan == null) null else s.activePlan(ProfileRepository.getInstance(context).profile.first())
        }
    }
}
