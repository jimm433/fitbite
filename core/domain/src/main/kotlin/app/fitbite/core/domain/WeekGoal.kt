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
        /** 我跟哪些好友這週都選了「早點睡」：晚上 10 點提醒互道晚安。 */
        fun sleepBuddies(mine: WeekGoal?, friends: List<FriendStatus>, today: Long): List<FriendStatus> =
            if (mine != SLEEP) emptyList() else friends.filter { it.weekGoalOn(today) == SLEEP }

        fun sleepNotice(names: List<String>): Pair<String, String>? = when {
            names.isEmpty() -> null
            names.size == 1 -> "一起早點睡 😴" to "你和${names[0]}這週都想早點睡，互道個晚安吧"
            else -> "一起早點睡 😴" to "你和${names[0]}等 ${names.size} 位好友這週都想早點睡，互道個晚安吧"
        }

        /** 週日晚上 7–9 點、這週有小目標時，提醒一次「辛苦了」。不評分、不問有沒有做到。 */
        fun isWeekEndTime(today: Long, hour: Int): Boolean = weekStart(today) + 6 == today && hour in 19..21

        fun weekEndNotice(goal: WeekGoal, cheerers: Int): Pair<String, String> =
            "這週的小目標辛苦了 🌱" to (
                "「${goal.label}」陪你過了一週" +
                    (if (cheerers > 0) "，有 $cheerers 位好友幫你加油" else "") +
                    "。下週一再選一個吧"
                )

        /** 週一早上 9 點到中午、這週還沒選小目標、有好友時提醒一次。 */
        fun shouldNudge(today: Long, hour: Int, hasGoal: Boolean, friendCount: Int, lastNudgeWeek: Long?): Boolean =
            weekStart(today) == today && hour in 9..11 && !hasGoal && friendCount > 0 && lastNudgeWeek != today

        /** 我的卡片：這週有幾位好友幫我的小目標加油；沒有就不顯示。 */
        /** 好友這週各選了哪個小目標（只算還有效的），用來在選項旁標人數。 */
        fun counts(friendGoals: List<WeekGoal?>): Map<WeekGoal, Int> =
            friendGoals.filterNotNull().groupingBy { it }.eachCount()

        /** 選項文字：有好友也選時加上「· N 位好友」。 */
        fun chipLabel(goal: WeekGoal, friends: Int): String =
            if (friends <= 0) goal.text else "${goal.text} · $friends"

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
