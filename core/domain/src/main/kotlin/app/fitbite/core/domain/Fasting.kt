package app.fitbite.core.domain

import app.fitbite.core.model.DayClock
import app.fitbite.core.model.GoalType
import app.fitbite.core.model.MealType
import app.fitbite.core.model.ProfileSettings
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/**
 * 斷食時間：依作息、習慣和身體狀況，幫每個人挑一段吃東西的時間。
 *
 * 只有 12、14、16 小時，不提供更久的。不統計時數、不排名、不換點數，隨時可以先吃，
 * 每日熱量目標也不會因為斷食變少。時間都用「當天第幾分鐘」，可以跨午夜（夜班）。
 */
object Fasting {
    const val DAY = 1440

    /** 可以選的不吃時數。 */
    val HOURS = listOf(12, 14, 16)

    enum class Shift(val labelZh: String) { DAY("固定作息"), NIGHT("上夜班"), ROTATING("輪班") }

    enum class Breakfast(val labelZh: String, val note: String) {
        DAILY("每天都吃", "不吃早餐會沒精神"),
        SOMETIMES("有時候吃", "看時間或看心情"),
        NEVER("幾乎不吃", "常常中午才吃第一餐"),
    }

    enum class LateNight(val labelZh: String, val note: String) {
        RARELY("很少", "晚餐後通常就不吃了"),
        SOMETIMES("一週幾次", "嘴饞或晚睡的時候"),
        OFTEN("幾乎每天", "睡前習慣吃點東西"),
    }

    enum class Experience(val labelZh: String, val note: String) {
        NEW("沒試過", "從最輕鬆的開始"),
        TRIED("試過，不太習慣", "這次換短一點的"),
        USED("試過，覺得還可以", "大約 16 小時不吃也沒問題"),
    }

    enum class Condition(val labelZh: String, val note: String) {
        PREGNANT("懷孕或哺乳中", ""),
        EATING_DISORDER("有過飲食失調", "例如厭食或暴食"),
        DIABETES("有糖尿病", ""),
        CHRONIC("腸胃、腎臟或心臟的疾病", ""),
        MEDICINE("固定在吃藥", ""),
    }

    data class Answers(
        val wake: Int = 7 * 60,
        val sleep: Int = 23 * 60,
        val shift: Shift = Shift.DAY,
        val breakfast: Breakfast = Breakfast.DAILY,
        val lateNight: LateNight = LateNight.RARELY,
        val experience: Experience = Experience.NEW,
        val conditions: Set<Condition> = emptySet(),
    ) {
        /** 一天醒著幾分鐘；填得不合理時當作 16 小時。 */
        internal val awake: Int get() = (sleep - wake).mod(DAY).takeIf { it >= 8 * 60 } ?: (16 * 60)

        fun encode(): String =
            listOf(wake, sleep, shift.name, breakfast.name, lateNight.name, experience.name, conditions.joinToString(",") { it.name }).joinToString("|")

        companion object {
            fun decode(text: String?): Answers? {
                val p = text?.split('|')?.takeIf { it.size == 7 } ?: return null
                return runCatching {
                    Answers(
                        p[0].toInt().mod(DAY), p[1].toInt().mod(DAY), Shift.valueOf(p[2]), Breakfast.valueOf(p[3]),
                        LateNight.valueOf(p[4]), Experience.valueOf(p[5]),
                        p[6].split(',').filter { it.isNotEmpty() }.map { Condition.valueOf(it) }.toSet(),
                    )
                }.getOrNull()
            }
        }
    }

    /** 從個人資料知道的身體狀況。 */
    data class Body(val ageYears: Int, val bmi: Double, val restricted: Boolean, val gaining: Boolean) {
        companion object {
            fun of(s: ProfileSettings, year: Int) = Body(
                ageYears = (year - s.birthYear).coerceAtLeast(0),
                bmi = Bmi.value(s.weightKg, s.heightCm),
                restricted = s.weightGoalRestricted,
                gaining = s.goalType == GoalType.GAIN,
            )
        }
    }

    /** 不建議斷食的原因；這些人改推薦三餐規律。 */
    enum class Block(val reason: String) {
        MINOR("未滿 18 歲還在長大，三餐規律吃最好。"),
        PREGNANT("懷孕或哺乳時需要比較多營養，現在不適合斷食。"),
        UNDERWEIGHT("你現在的體重偏輕，先把每一餐吃夠比較重要。"),
        EATING_DISORDER("有過飲食失調的話，限制吃東西的時間可能讓情況變差。規律吃三餐比較安心，需要時可以找醫師或營養師聊聊。"),
    }

    fun block(body: Body, conditions: Set<Condition> = emptySet()): Block? = when {
        body.ageYears < 18 -> Block.MINOR
        body.restricted || Condition.PREGNANT in conditions -> Block.PREGNANT
        Condition.EATING_DISORDER in conditions -> Block.EATING_DISORDER
        body.bmi < Bmi.HEALTHY_MIN -> Block.UNDERWEIGHT
        else -> null
    }

    data class Meal(val type: MealType, val minute: Int)

    /** [fastHours] 小時不吃，從 [open] 開始吃。[skipsBreakfast]：第一餐當午餐。 */
    data class Plan(val fastHours: Int, val open: Int, val skipsBreakfast: Boolean = fastHours >= 16) {
        val eatMinutes: Int get() = DAY - fastHours * 60
        val close: Int get() = (open + eatMinutes).mod(DAY)
        val label: String get() = "${clock(open)}–${clock(close)}"

        /** 建議的用餐時間，最後一餐留一個半小時慢慢吃。 */
        val meals: List<Meal>
            get() {
                val last = eatMinutes - 90
                return if (skipsBreakfast) {
                    listOf(Meal(MealType.LUNCH, open), Meal(MealType.DINNER, (open + last).mod(DAY)))
                } else {
                    listOf(
                        Meal(MealType.BREAKFAST, open),
                        Meal(MealType.LUNCH, (open + halfHour((last * 0.43).toInt())).mod(DAY)),
                        Meal(MealType.DINNER, (open + last).mod(DAY)),
                    )
                }
            }
    }

    data class Advice(
        /** null 是不建議斷食，照 [regularMeals] 三餐規律吃。 */
        val plan: Plan?,
        val block: Block?,
        val reasons: List<String>,
        /** 要先問過醫師才開始。 */
        val askDoctor: Boolean,
        /** 最多可以選到幾小時。 */
        val maxHours: Int,
    )

    fun advise(answers: Answers, body: Body): Advice {
        block(body, answers.conditions)?.let { return Advice(null, it, listOf(it.reason), askDoctor = false, maxHours = 0) }
        val askDoctor = answers.conditions.isNotEmpty()
        val late = answers.lateNight != LateNight.RARELY
        val reasons = mutableListOf<String>()
        val hours = when {
            askDoctor -> 12.also { reasons += "身體狀況要先顧好，所以用最短的 12 小時。" }
            body.ageYears >= 65 -> 12.also { reasons += "65 歲以上要留住肌肉，時間短一點、三餐都吃到比較好。" }
            body.gaining -> 12.also { reasons += "你的目標是增重，不吃的時間太長會吃不夠。" }
            answers.shift == Shift.ROTATING -> 12.also { reasons += "輪班的睡覺時間會變，短一點比較好調整。" }
            answers.breakfast == Breakfast.NEVER && answers.experience == Experience.USED && answers.lateNight != LateNight.OFTEN ->
                16.also { reasons += "你本來就不太吃早餐，也試過斷食，照平常的習慣就做得到。" }
            late -> 14.also { reasons += "你會吃宵夜，先把宵夜停下來最有感。" }
            answers.breakfast == Breakfast.NEVER -> 14.also { reasons += "你本來就不太吃早餐，晚一點開始吃很順。" }
            else -> 12.also {
                reasons += if (answers.experience == Experience.USED) "你習慣吃早餐，這樣三餐都留得住。" else "先從最輕鬆的開始，三餐都吃得到。"
            }
        }
        val plan = Plan(hours, openFor(hours, answers))
        val gap = (answers.sleep - plan.close).mod(DAY)
        if (gap in 120..360) reasons += "最後一口離睡覺大約 ${duration(gap)}，肚子比較舒服。"
        if (answers.shift == Shift.NIGHT) reasons += "時間是照你起床算的，不用硬配合白天的三餐。"
        return Advice(plan, null, reasons, askDoctor, maxHours = if (askDoctor || body.ageYears >= 65 || body.gaining) 12 else 16)
    }

    /** 換成別的時數時，依作息重新排開始的時間。盡量在睡前 3 小時吃完。 */
    fun openFor(hours: Int, answers: Answers): Int {
        val wanted = when {
            hours <= 12 -> 60
            hours >= 16 -> 300
            answers.breakfast == Breakfast.DAILY -> 120
            else -> 180
        }
        val latest = answers.awake - 180 - (DAY - hours * 60)
        return halfHour(answers.wake + wanted.coerceAtMost(latest.coerceAtLeast(0))).mod(DAY)
    }

    /** 不斷食的人：依起床時間排的三餐，晚餐盡量在睡前 3 小時吃完。 */
    fun regularMeals(answers: Answers): List<Meal> {
        val dinner = 690.coerceAtMost(answers.awake - 210)
        return listOf(MealType.BREAKFAST to 60, MealType.LUNCH to 60 + (dinner - 60) * 43 / 100, MealType.DINNER to dinner)
            .map { (type, offset) -> Meal(type, halfHour(answers.wake + offset).mod(DAY)) }
    }

    enum class Phase { EATING, FASTING, RESTING }

    data class Now(
        val plan: Plan,
        val phase: Phase,
        /** 這一段到什麼時候。 */
        val until: LocalDateTime,
        val minutesLeft: Int,
        /** 這一段過了多少，0～1。 */
        val fraction: Float,
        /** 下一次開始吃的時間；正在吃的時候是明天那次。 */
        val nextOpen: LocalDateTime,
    )

    /** [restUntil] 以前是使用者選了「這次先不斷食」。 */
    fun now(plan: Plan, at: LocalDateTime, restUntil: LocalDateTime? = null): Now {
        val minute = at.truncatedTo(ChronoUnit.MINUTES)
        val passed = (at.hour * 60 + at.minute - plan.open).mod(DAY)
        val nextOpen = minute.plusMinutes((DAY - passed).toLong())
        if (restUntil != null && at.isBefore(restUntil) && !restUntil.isAfter(nextOpen)) {
            val left = ChronoUnit.MINUTES.between(minute, restUntil).toInt()
            return Now(plan, Phase.RESTING, restUntil, left, 0f, nextOpen)
        }
        return if (passed < plan.eatMinutes) {
            val left = plan.eatMinutes - passed
            Now(plan, Phase.EATING, minute.plusMinutes(left.toLong()), left, passed.toFloat() / plan.eatMinutes, nextOpen)
        } else {
            val left = DAY - passed
            Now(plan, Phase.FASTING, nextOpen, left, (passed - plan.eatMinutes).toFloat() / (plan.fastHours * 60), nextOpen)
        }
    }

    /**
     * 「今天」還沒吃的正餐，最近的在前；null 表示這次先不斷食，照一般時間推薦。
     * 已經過了最後時間、下一次開始吃算隔天時，是空清單。
     */
    fun mealsAhead(now: Now, at: LocalDateTime, logged: Set<MealType>, startHour: Int = DayClock.startHour): List<MealType>? {
        val meals = now.plan.meals
        val rest = meals.drop(meals.indexOfLast { it.type in logged } + 1)
        return when (now.phase) {
            Phase.RESTING -> null
            Phase.FASTING -> {
                val sameDay = DayClock.dayOf(now.nextOpen, startHour) == DayClock.dayOf(at, startHour)
                if (sameDay) rest.map { it.type } else emptyList()
            }
            Phase.EATING -> {
                val passed = now.plan.eatMinutes - now.minutesLeft
                // 過了兩餐中間點，就換推薦下一餐。
                rest.filter { meal ->
                    val next = meals.getOrNull(meals.indexOf(meal) + 1) ?: return@filter true
                    val middle = ((meal.minute - now.plan.open).mod(DAY) + (next.minute - now.plan.open).mod(DAY)) / 2
                    passed < middle
                }.map { it.type }
            }
        }
    }

    enum class Event { OPEN, CLOSING }

    /** 快到時間的提醒提早多久。 */
    const val CLOSING_LEAD = 60

    /** 下一則要提醒的事：開始吃，或最後時間的一小時前。 */
    fun nextEvent(plan: Plan, after: LocalDateTime): Pair<LocalDateTime, Event> {
        val minute = after.truncatedTo(ChronoUnit.MINUTES)
        val of = { target: Int ->
            val wait = (target - after.hour * 60 - after.minute).mod(DAY)
            minute.plusMinutes((if (wait == 0) DAY else wait).toLong())
        }
        return listOf(of(plan.open) to Event.OPEN, of((plan.close - CLOSING_LEAD).mod(DAY)) to Event.CLOSING).minBy { it.first }
    }

    fun clock(minute: Int): String = "%02d:%02d".format(minute.mod(DAY) / 60, minute.mod(DAY) % 60)

    fun clock(at: LocalDateTime): String = clock(at.hour * 60 + at.minute)

    /** 「3 小時 20 分」「2 小時」「45 分鐘」。 */
    fun duration(minutes: Int): String = when {
        minutes < 60 -> "$minutes 分鐘"
        minutes % 60 == 0 -> "${minutes / 60} 小時"
        else -> "${minutes / 60} 小時 ${minutes % 60} 分"
    }

    private fun halfHour(minutes: Int): Int = Math.floorDiv(minutes, 30) * 30
}
