package app.fitbite.core.domain

import app.fitbite.core.model.Mascot

/**
 * 官方活動：期間內完成 [tasks] 件平常的每日小任務，就送一顆孵得出 [pet] 的蛋。
 * 內容寫在網頁版的 events.json，App 和網頁版都從那裡讀。[start]、[end] 是第一天和最後一天。
 */
data class PetEvent(val id: String, val pet: Mascot, val title: String, val text: String, val start: Long, val end: Long, val tasks: Int) {
    fun on(day: Long): Boolean = day in start..end

    /** 活動期間完成了幾件；全部完成的加分不算一件。 */
    fun progress(state: Rewards.State): Int =
        state.earned.entries.filter { on(it.key) }.sumOf { (_, ids) -> ids.count { it != Rewards.ALL } }.coerceAtMost(tasks)

    /** 做滿了就一直可以領，活動結束也不會收回。 */
    fun canClaim(state: Rewards.State): Boolean = !state.gotEgg(pet) && progress(state) >= tasks

    /** 信箱裡看不看得到：活動期間、做滿還沒領，或蛋就是這次活動拿的。 */
    fun shown(state: Rewards.State, today: Long): Boolean = on(today) || canClaim(state) || id in state.claimed

    /** 要不要亮紅點：可以領了，或是新活動還沒看過。 */
    fun fresh(state: Rewards.State, today: Long): Boolean = canClaim(state) || (on(today) && seenId !in state.claimed && !state.gotEgg(pet))

    val seenId: String get() = "seen_$id"
}
