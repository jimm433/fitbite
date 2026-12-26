package app.fitbite.core.domain

import app.fitbite.core.model.MealType
import kotlin.math.roundToInt

/**
 * 照顧夥伴：把「今天有沒有好好照顧自己」變成夥伴的三個小需求，
 * 吃飯只看三餐有沒有記，不看吃多少；喝水看今天的目標；走路只在有連 Health Connect 時才出現。
 */
object PetCare {
    data class Need(val key: String, val emoji: String, val label: String, val fraction: Float, val detail: String) {
        val done: Boolean get() = fraction >= 1f
    }

    const val STEP_GOAL = 6000

    fun needs(mealsLogged: Set<MealType>, waterMl: Int, waterGoalMl: Int, steps: Long?): List<Need> = buildList {
        val main = listOf(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER).count { it in mealsLogged }
        add(Need("meal", "🍚", "飽飽", main / 3f, "三餐記了 $main 餐"))
        val goal = waterGoalMl.coerceAtLeast(1)
        add(Need("water", "💧", "水水", (waterMl.toFloat() / goal).coerceAtMost(1f), "喝了 $waterMl / $goal ml"))
        if (steps != null) {
            add(Need("walk", "👟", "動動", (steps.toFloat() / STEP_GOAL).coerceAtMost(1f), "走了 $steps 步"))
        }
    }

    /** 夥伴對今天的感覺，跟著沒滿的需求溫和提醒。 */
    fun line(name: String, needs: List<Need>, hour: Int): String {
        val missing = needs.filterNot { it.done }
        return when {
            missing.isEmpty() -> "今天被照顧得好好的，謝謝你 ✨"
            missing.size == needs.size && hour < 10 -> "早安！今天也一起好好吃飯、多喝水喔"
            missing.first().key == "meal" -> "${name}肚子有點空空的，記得好好吃飯、把這餐記下來"
            missing.first().key == "water" -> "${name}有點口渴，一起去喝杯水吧"
            else -> "${name}想出去走走，飯後一起散散步吧"
        }
    }

    /** 電子寵物機螢幕上的對話框，只放得下幾個字。 */
    fun shortLine(needs: List<Need>, sleeping: Boolean = false): String = when {
        sleeping -> "睡著了"
        else -> when (needs.firstOrNull { !it.done }?.key) {
            "meal" -> "肚子餓了"
            "water" -> "口渴了"
            "walk" -> "想散步"
            else -> "好滿足"
        }
    }

    /** 親密度換成幾顆心（滿分 4 顆），跟著升階走。 */
    fun hearts(petDays: Int): Int = STAGES.count { petDays >= it.first } - 1

    /** 親密度：每天摸摸夥伴一次就加一天，不會因為中斷而減少。 */
    data class Bond(val stage: String, val days: Int, val nextAt: Int?) {
        val toNext: Int? get() = nextAt?.let { it - days }
    }

    private val STAGES = listOf(0 to "剛認識", 3 to "熟起來了", 10 to "好朋友", 30 to "好麻吉", 100 to "像家人一樣")

    fun bond(petDays: Int): Bond {
        val d = petDays.coerceAtLeast(0)
        val i = STAGES.indexOfLast { d >= it.first }
        return Bond(STAGES[i].second, d, STAGES.getOrNull(i + 1)?.first)
    }

    private val PET_LINES = listOf(
        "嘿嘿，好舒服～",
        "謝謝你今天也來看我！",
        "最喜歡你了 💕",
        "今天也一起慢慢來就好",
        "被摸摸好開心！",
    )

    /** 摸摸夥伴時說的話：同一天固定一句，換天換一句。 */
    fun petLine(epochDay: Long): String = PET_LINES[Math.floorMod(epochDay, PET_LINES.size.toLong()).toInt()]

    fun percent(need: Need): Int = (need.fraction * 100).roundToInt()
}
