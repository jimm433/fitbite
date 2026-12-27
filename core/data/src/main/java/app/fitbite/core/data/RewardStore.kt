package app.fitbite.core.data

import android.content.Context
import app.fitbite.core.domain.DailyQuests
import app.fitbite.core.domain.Hydration
import app.fitbite.core.domain.Rewards
import app.fitbite.core.model.DayClock
import app.fitbite.core.model.MealType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** 獎勵點數、自己訂的獎勵與兌換紀錄，只存在本機，會進備份。 */
class RewardStore private constructor(private val context: Context) {
    private val prefs = context.getSharedPreferences("rewards", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(load())
    val state: StateFlow<Rewards.State> = _state.asStateFlow()

    @Synchronized
    fun update(change: (Rewards.State) -> Rewards.State) {
        val before = _state.value
        val after = change(before)
        if (after == before) return
        prefs.edit().putString(KEY, encode(after)).apply()
        _state.value = after
    }

    /** 補算前幾天：從紀錄重看一次小任務。「幫朋友加油」沒有留下日期，只看當天記到的。 */
    suspend fun settleRecentDays(today: Long) {
        val from = maxOf(_state.value.startDay, today - Rewards.LOOK_BACK_DAYS)
        if (from >= today) return
        val meals = DiaryRepository.getInstance(context).between(from, today - 1).groupBy({ it.epochDay }, { it.mealType })
        val water = WaterRepository.getInstance(context).range(from, today - 1).first()
        val goal = Hydration.goalMl(ProfileRepository.getInstance(context).profile.first()?.weightKg ?: 60.0)
        val hasFriends = SocialStats.maxFriends(context) > 0
        update { state ->
            (from until today).fold(state) { s, day ->
                val logged = meals[day].orEmpty().toSet()
                s.settle(
                    day,
                    DailyQuests.of(
                        loggedBreakfast = MealType.BREAKFAST in logged,
                        loggedMeals = logged.size,
                        waterDone = (water[day] ?: 0) >= goal,
                        sentFriendInteraction = "friend" in s.earned[day].orEmpty(),
                        hasFriends = hasFriends,
                    ),
                )
            }
        }
    }

    private fun load(): Rewards.State {
        prefs.getString(KEY, null)?.let { text ->
            try {
                return decode(text)
            } catch (_: JSONException) {
                // 壞掉的資料留一份，重新開始。
                prefs.edit().putString("$KEY.broken", text).apply()
            }
        }
        val today = DayClock.today().toEpochDay()
        val fresh = Rewards.State(startDay = today, pastDays = SocialStats.questCompleteDays(context).count { it < today })
        prefs.edit().putString(KEY, encode(fresh)).apply()
        return fresh
    }

    companion object {
        private const val KEY = "state"

        @Volatile
        private var instance: RewardStore? = null

        fun getInstance(context: Context): RewardStore =
            instance ?: synchronized(this) { instance ?: RewardStore(context.applicationContext).also { instance = it } }

        fun encode(s: Rewards.State): String = JSONObject()
            .put("start", s.startDay)
            .put("past", s.pastDays)
            .put("earned", JSONObject().apply { s.earned.forEach { (day, ids) -> put(day.toString(), JSONArray(ids.toList())) } })
            .put("rewards", JSONArray(s.rewards.map { JSONObject().put("id", it.id).put("title", it.title).put("cost", it.cost) }))
            .put(
                "redeemed",
                JSONArray(s.redeemed.map { JSONObject().put("id", it.id).put("title", it.title).put("cost", it.cost).put("day", it.day) }),
            )
            .toString()

        fun decode(text: String): Rewards.State {
            val o = JSONObject(text)
            val earned = o.getJSONObject("earned")
            return Rewards.State(
                startDay = o.getLong("start"),
                pastDays = o.getInt("past"),
                earned = earned.keys().asSequence().mapNotNull { key ->
                    val ids = earned.getJSONArray(key)
                    key.toLongOrNull()?.let { day -> day to (0 until ids.length()).map(ids::getString).toSet() }
                }.toMap(),
                rewards = o.getJSONArray("rewards").objects().map { Rewards.Reward(it.getLong("id"), it.getString("title"), it.getInt("cost")) },
                redeemed = o.getJSONArray("redeemed").objects()
                    .map { Rewards.Redeemed(it.getLong("id"), it.getString("title"), it.getInt("cost"), it.getLong("day")) },
            )
        }

        private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map(::getJSONObject)
    }
}
