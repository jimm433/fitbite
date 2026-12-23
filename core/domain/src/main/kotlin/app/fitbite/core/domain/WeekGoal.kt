package app.fitbite.core.domain

/**
 * 這週的小目標：只能從習慣類的選項挑，不能自己打字，
 * 所以不會出現「少吃」「減幾公斤」這類可能鼓勵過度節食的目標。
 */
enum class WeekGoal(val label: String, val emoji: String) {
    WATER("每天喝夠水", "💧"),
    THREE_MEALS("三餐都記錄", "🍱"),
    VEGGIES("多吃蔬菜", "🥦"),
    BREAKFAST("好好吃早餐", "🍳"),
    WALK("每天走走路", "🚶"),
    SLEEP("早點睡", "😴"),
    ;

    val text: String get() = "$emoji $label"

    companion object {
        /** 週一早上 9 點到中午、這週還沒選小目標、有好友時提醒一次。 */
        fun shouldNudge(today: Long, hour: Int, hasGoal: Boolean, friendCount: Int, lastNudgeWeek: Long?): Boolean =
            weekStart(today) == today && hour in 9..11 && !hasGoal && friendCount > 0 && lastNudgeWeek != today

        /** 我的卡片：這週有幾位好友幫我的小目標加油；沒有就不顯示。 */
        fun cheersLine(friends: Int): String? =
            if (friends <= 0) null else "這週有 $friends 位好友幫你的小目標加油 💪"

        /** 這週的星期一（epoch day）。1970-01-01 是星期四。 */
        fun weekStart(day: Long): Long = day - Math.floorMod(day + 3, 7L)

        /** 設定的日子還在這週才算數；換週就自動清掉，不用手動取消。 */
        fun current(name: String?, setDay: Long?, today: Long): WeekGoal? {
            if (name == null || setDay == null || setDay > today) return null
            if (weekStart(setDay) != weekStart(today)) return null
            return entries.firstOrNull { it.name == name }
        }
    }
}
