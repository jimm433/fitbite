package app.fitbite.core.data

import android.content.Context
import app.fitbite.core.domain.Battle
import app.fitbite.core.domain.DailyQuests
import app.fitbite.core.domain.Hydration
import app.fitbite.core.domain.Rewards
import app.fitbite.core.model.Coat
import app.fitbite.core.model.DayClock
import app.fitbite.core.model.Mascot
import app.fitbite.core.model.MealType
import app.fitbite.core.model.Outfit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** 小任務點數、道具、對戰進度，只存在本機，會進備份。 */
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
            .put("doubled", JSONArray(s.doubled.toList()))
            .put("bonus", s.bonus)
            .put("spent", s.spent)
            .put("items", JSONObject().apply { s.items.forEach { (item, n) -> put(item.name, n) } })
            .put("gear", JSONArray(s.gear.map { it.name }))
            .put("worn", s.worn?.name.orEmpty())
            .put("stage", s.stage)
            .put("stars", JSONObject().apply { s.stars.forEach { (stage, mask) -> put(stage.toString(), mask) } })
            .put("claimed", JSONArray(s.claimed.toList()))
            .put("eggs", JSONArray(s.eggs.map { it.name }))
            .put("hatched", JSONArray(s.hatched.map { it.name }))
            .put("coats", JSONArray(s.coats.map { it.name }))
            .put("hats", JSONArray(s.hats.map { it.name }))
            .put("fighter", s.fighter?.name.orEmpty())
            .put("ults", JSONObject().apply { s.ults.forEach { (pet, ult) -> put(pet.name, ult.name) } })
            .put("team", JSONArray(s.team.map { it.name }))
            .put("teams", s.teams)
            .toString()

        /** 舊版換過的現實獎勵不再讀，花掉的點數等於都還回來。 */
        fun decode(text: String): Rewards.State {
            val o = JSONObject(text)
            val earned = o.getJSONObject("earned")
            val claimed = o.optJSONArray("claimed")?.let { list -> (0 until list.length()).map(list::getString).toSet() }.orEmpty()
            // 0.1.957 以前只有第一顆蛋，存的是孵了沒。
            val first = if (o.has("eggs") || Rewards.Mail.MOCHI_EGG.id !in claimed) emptySet() else setOf(Rewards.Mail.MOCHI_EGG.egg)
            val born = o.optBoolean("hatched")
            return Rewards.State(
                startDay = o.getLong("start"),
                pastDays = o.getInt("past"),
                earned = earned.keys().asSequence().mapNotNull { key ->
                    val ids = earned.getJSONArray(key)
                    key.toLongOrNull()?.let { day -> day to (0 until ids.length()).map(ids::getString).toSet() }
                }.toMap(),
                doubled = o.optJSONArray("doubled")?.let { list -> (0 until list.length()).map(list::getLong).toSet() }.orEmpty(),
                bonus = o.optInt("bonus"),
                spent = o.optInt("spent"),
                items = o.optJSONObject("items")?.let { bag -> Battle.Item.entries.associateWith { bag.optInt(it.name) }.filterValues { it > 0 } }.orEmpty(),
                gear = o.optJSONArray("gear")?.let { list -> (0 until list.length()).mapNotNull { gearOf(list.getString(it)) }.toSet() }.orEmpty(),
                worn = gearOf(o.optString("worn")),
                stage = o.optInt("stage"),
                stars = o.optJSONObject("stars")?.let { got -> got.keys().asSequence().mapNotNull { key -> key.toIntOrNull()?.let { it to got.optInt(key) } }.toMap() }.orEmpty(),
                claimed = claimed,
                eggs = petsOf(o.optJSONArray("eggs")).toSet() + if (born) emptySet() else first,
                hatched = petsOf(o.optJSONArray("hatched")).toSet() + if (born) first else emptySet(),
                coats = coatsOf(o.optJSONArray("coats")),
                hats = o.optJSONArray("hats")?.let { list -> (0 until list.length()).mapNotNull { i -> Outfit.Hat.entries.firstOrNull { it.name == list.getString(i) } }.toSet() }.orEmpty(),
                fighter = Mascot.entries.firstOrNull { it.name == o.optString("fighter") },
                ults = o.optJSONObject("ults")?.let { picks ->
                    Mascot.entries.mapNotNull { pet -> Battle.Ult.entries.firstOrNull { it.name == picks.optString(pet.name) }?.let { pet to it } }.toMap()
                }.orEmpty(),
                team = petsOf(o.optJSONArray("team")),
                teams = o.optInt("teams"),
            )
        }

        private fun petsOf(list: JSONArray?): List<Mascot> =
            list?.let { (0 until it.length()).mapNotNull { i -> Mascot.entries.firstOrNull { p -> p.name == list.getString(i) } } }.orEmpty()

        private fun coatsOf(list: JSONArray?): Set<Coat> =
            list?.let { (0 until it.length()).mapNotNull { i -> Coat.entries.firstOrNull { c -> c.name == list.getString(i) } }.toSet() }.orEmpty()

        private fun gearOf(name: String): Battle.Gear? = Battle.Gear.entries.firstOrNull { it.name == name }
    }
}
