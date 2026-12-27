package app.fitbite.core.domain

/**
 * 獎勵點數：每日小任務一件 [PER_QUEST] 點，當天全部完成再加一份。
 * 只看小任務有沒有做到，不看吃多少、也不看體重。拿到的點數不會收回。
 */
object Rewards {
    const val PER_QUEST = 10

    /** 沒有好友時一天最多拿到的點數，用來估要幾天。 */
    const val FULL_DAY = 40

    /** 當天小任務全部完成。 */
    const val ALL = "all"

    /** 往回補算幾天：晚上才補記、或只用小工具記錄的日子也拿得到。 */
    const val LOOK_BACK_DAYS = 6
    const val TITLE_MAX = 20

    val COSTS = listOf(100, 300, 500, 1_000)
    val IDEAS = listOf("看一場電影", "買一本書", "泡個熱水澡", "去按摩", "買件新衣服", "睡到自然醒")

    /** 自己訂的獎勵。 */
    data class Reward(val id: Long, val title: String, val cost: Int)

    /** 一次兌換；名稱和點數記當時的，之後改獎勵也不影響。 */
    data class Redeemed(val id: Long, val title: String, val cost: Int, val day: Long)

    data class State(
        /** 開始有點數的那天；之前的日子只看 [pastDays]。 */
        val startDay: Long,
        /** 有點數以前，小任務全部完成的天數。 */
        val pastDays: Int = 0,
        /** 每天完成的小任務 id，全部完成的那天多一個 [ALL]。 */
        val earned: Map<Long, Set<String>> = emptyMap(),
        val rewards: List<Reward> = emptyList(),
        val redeemed: List<Redeemed> = emptyList(),
    ) {
        val points: Int
            get() = pastDays * FULL_DAY + earned.values.sumOf { it.size } * PER_QUEST - redeemed.sumOf { it.cost }

        fun earnedOn(day: Long): Int = earned[day].orEmpty().size * PER_QUEST

        /** 點數已經夠換的獎勵裡，最貴的那個。 */
        val ready: Reward? get() = rewards.filter { it.cost <= points }.maxByOrNull { it.cost }

        /** 記下 [day] 完成的小任務；沒有新的就原封不動。 */
        fun settle(day: Long, quests: List<DailyQuests.Quest>): State {
            if (day < startDay) return this
            val done = quests.filter { it.done }.map { it.id }.toSet()
            val before = earned[day].orEmpty()
            val after = before + done + if (quests.isNotEmpty() && done.size == quests.size) setOf(ALL) else emptySet()
            return if (after == before) this else copy(earned = earned + (day to after))
        }

        /** 新增或修改；名稱空白或點數不對就不動。 */
        fun save(id: Long?, title: String, cost: Int): State {
            val name = cleanTitle(title)
            if (name.isEmpty() || cost <= 0) return this
            return if (id == null) {
                copy(rewards = rewards + Reward((rewards.maxOfOrNull { it.id } ?: 0) + 1, name, cost))
            } else {
                copy(rewards = rewards.map { if (it.id == id) Reward(id, name, cost) else it })
            }
        }

        fun remove(id: Long): State = copy(rewards = rewards.filter { it.id != id })

        /** 點數不夠時不動。 */
        fun redeem(id: Long, day: Long): State {
            val reward = rewards.firstOrNull { it.id == id } ?: return this
            if (reward.cost > points) return this
            return copy(redeemed = redeemed + Redeemed((redeemed.maxOfOrNull { it.id } ?: 0) + 1, reward.title, reward.cost, day))
        }

        fun undoRedeem(id: Long): State = copy(redeemed = redeemed.filter { it.id != id })
    }

    fun cleanTitle(text: String): String = text.trim().replace(Regex("\\s+"), " ").take(TITLE_MAX)

    /** 每天都完成小任務的話，大約幾天存得到。 */
    fun daysFor(cost: Int): Int = (cost + FULL_DAY - 1) / FULL_DAY
}
