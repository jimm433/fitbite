package app.fitbite.core.domain

import app.fitbite.core.model.Mascot
import app.fitbite.core.model.Outfit

/**
 * 官方活動，[kind] 決定玩法；和網頁版的 events.js 一致，兩邊要一起改。
 * 內容寫在網頁版的 events.json，App 和網頁版都從那裡讀。[start]、[end] 是第一天和最後一天。
 * [pet] 是蛋裡的夥伴、大魔王，或信上的夥伴；[tasks] 只有送蛋的活動用得到，[hat] 是大魔王送的裝扮。
 */
data class PetEvent(
    val id: String, val pet: Mascot, val title: String, val text: String, val start: Long, val end: Long, val tasks: Int = 0,
    val kind: Kind = Kind.EGG, val hat: Outfit.Hat? = null,
) {
    enum class Kind {
        /** 期間內完成 [tasks] 件平常的每日小任務，就送一顆孵得出 [pet] 的蛋。 */
        EGG,

        /** 期間內打贏大魔王 [pet]，拿 [Rewards.EVENT_POINTS] 點和 [hat]。 */
        BOSS,

        /** 期間內小任務的點數加倍。 */
        DOUBLE,
    }

    fun on(day: Long): Boolean = day in start..end

    /** 活動期間完成了幾件；全部完成的加分不算一件。 */
    fun progress(state: Rewards.State): Int =
        state.earned.entries.filter { on(it.key) }.sumOf { (_, ids) -> ids.count { it != Rewards.ALL } }.coerceAtMost(tasks)

    /** 做滿了就一直可以領，活動結束也不會收回。 */
    fun canClaim(state: Rewards.State): Boolean = kind == Kind.EGG && !state.gotEgg(pet) && progress(state) >= tasks

    /** 獎勵已經拿到，不用再提醒。 */
    private fun done(state: Rewards.State): Boolean = id in state.claimed || (kind == Kind.EGG && state.gotEgg(pet))

    /** 信箱裡看不看得到：活動期間、做滿還沒領，或拿過這次活動的獎勵。 */
    fun shown(state: Rewards.State, today: Long): Boolean = on(today) || canClaim(state) || id in state.claimed

    /** 要不要亮紅點：可以領了，或是新活動還沒看過。 */
    fun fresh(state: Rewards.State, today: Long): Boolean = canClaim(state) || worthTelling(state, today)

    /** 打贏大魔王拿到什麼。 */
    val prizeZh: String get() = "${Rewards.EVENT_POINTS} 點" + hat?.let { "和${it.labelZh}" }.orEmpty()

    /** 要不要跳手機通知：剛開始、信箱還沒看過，獎勵也還沒拿。 */
    fun worthTelling(state: Rewards.State, today: Long): Boolean = on(today) && seenId !in state.claimed && !done(state)

    val seenId: String get() = "seen_$id"
}
