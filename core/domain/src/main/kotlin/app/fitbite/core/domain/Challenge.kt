package app.fitbite.core.domain

import app.fitbite.core.model.MealType

/**
 * 好友挑戰：一起連續記錄或一起喝水達標。是合作不是比賽，
 * 只看「大家一起完成了多少」，不排名、不比誰吃得少。
 */
data class Challenge(
    val id: String,
    val type: Type,
    val startDay: Long,
    val days: Int,
    val ownerUid: String,
    val members: List<Member>,
    /** 發起人寫的一句話，例如「一起撐過期末週！」。 */
    val note: String = "",
) {
    enum class Type(val label: String, val verb: String) {
        LOG("一起記錄", "記錄"),
        WATER("一起喝水", "喝水達標"),
        /** 早午晚餐都有記錄＝好好吃三餐；只看有沒有吃，不看吃多少。 */
        MEALS("規律三餐", "三餐都記錄"),
        /** 從 Health Connect 讀步數，走到 [STEPS_GOAL] 步就算完成；只分享「有沒有達標」，不分享步數。 */
        STEPS("一起走路", "走到 6000 步"),
        /** 有記錄早餐就打勾；只看有沒有吃，不看吃多少。 */
        BREAKFAST("好好早餐", "記錄早餐"),
        ;

        companion object {
            fun fromKey(key: String?): Type? = entries.firstOrNull { it.name == key }
        }
    }

    data class Member(val uid: String, val name: String, val doneDays: Set<Long>)

    val endDay: Long get() = startDay + days - 1

    fun isActive(today: Long): Boolean = today in startDay..endDay
    fun isFinished(today: Long): Boolean = today > endDay

    /** 挑戰的第幾天（1 起算，最多 [days]）。 */
    fun dayNumber(today: Long): Int = (today - startDay + 1).coerceIn(1, days.toLong()).toInt()

    /** 某人在挑戰期間內完成的天數。 */
    fun doneCount(member: Member): Int = member.doneDays.count { it in startDay..endDay }

    /** 全員合計完成度（0～1）。 */
    fun teamProgress(): Float {
        if (members.isEmpty()) return 0f
        val total = members.size * days
        return members.sumOf { doneCount(it) }.toFloat() / total
    }

    /** 今天還沒完成的其他成員（不含自己）。 */
    fun pendingToday(today: Long, myUid: String?): List<Member> =
        if (!isActive(today)) emptyList() else members.filter { it.uid != myUid && today !in it.doneDays }

    /** 今天完成的人數。 */
    /** 我今天還沒打勾（挑戰進行中才算）。 */
    fun myPendingToday(today: Long, myUid: String?): Boolean =
        isActive(today) && myUid != null && members.any { it.uid == myUid && today !in it.doneDays }

    fun doneTodayCount(today: Long): Int = members.count { today in it.doneDays }

    /** 「第 3 天」；挑戰最後一天顯示「最後一天 💪」。 */
    fun dayLabel(today: Long): String = if (today == endDay) "最後一天 💪" else "第 ${dayNumber(today)} 天"

    /** 小工具用的一行：「一起喝水 第 3 天 · 今天 2/3 人」。 */
    fun widgetLine(today: Long): String =
        "${type.label} ${dayLabel(today)} · 今天 ${doneTodayCount(today)}/${members.size} 人" +
            (if (everyoneDone(today)) " 🙌" else "") +
            (allDoneStreak(today).takeIf { it >= 2 }?.let { " · 🔥$it" } ?: "")

    /**
     * 可以一鍵擊掌的成員：今天全員完成，或挑戰剛結束（3 天內）時，
     * 回傳自己以外、也是自己好友的成員。
     */
    fun highFiveTargets(today: Long, myUid: String?, friendUids: Set<String>): List<String> {
        val celebrate = (isActive(today) && everyoneDone(today)) || (isFinished(today) && today - endDay <= 3)
        if (!celebrate) return emptyList()
        return members.map { it.uid }.filter { it != myUid && it in friendUids }
    }

    /** 今天大家都完成了沒。 */
    fun everyoneDone(today: Long): Boolean = members.isNotEmpty() && members.all { today in it.doneDays }

    /** 全員都打勾連續幾天（今天還沒到齊就從昨天往回數，只算挑戰期間）。 */
    fun allDoneStreak(today: Long): Int {
        var day = minOf(today, endDay).let { if (everyoneDone(it)) it else it - 1 }
        var n = 0
        while (day >= startDay && everyoneDone(day)) {
            n++
            day--
        }
        return n
    }

    /** 全員到齊通知裡的一段：「「一起記錄」第 3 天（連續 3 天全員到齊）」。 */
    fun teamDoneFragment(today: Long): String {
        val streak = allDoneStreak(today)
        return "「${type.label}」第 ${dayNumber(today)} 天" + if (streak >= 2) "（連續 $streak 天全員到齊）" else ""
    }

    /** 至少連續 2 天全員到齊才顯示。 */
    fun allDoneStreakLabel(today: Long): String? = allDoneStreak(today).takeIf { it >= 2 }?.let { "全員連續到齊 $it 天 🔥" }

    /** 挑戰結束後的一句總結（合作角度，不排名）。 */
    fun finishMessage(myUid: String?): String {
        val percent = (teamProgress() * 100).toInt()
        val me = members.firstOrNull { it.uid == myUid }
        val mine = me?.let { "，你完成了 ${doneCount(it)} / $days 天" }.orEmpty()
        val cheer = when {
            percent >= 100 -> "全員每天都做到，太厲害了！"
            percent >= 70 -> "很棒的團隊合作！"
            else -> "一起走完就很棒，下次再約！"
        }
        return "${type.label} $days 天挑戰結束：全隊完成 $percent%$mine。$cheer"
    }

    companion object {
        val LENGTH_OPTIONS = listOf(7, 14, 21)
        const val NOTE_MAX = 40
        const val STEPS_GOAL = 6000L

        /** 今天步數有沒有達到「一起走路」的門檻。 */
        fun stepsDone(steps: Long): Boolean = steps >= STEPS_GOAL

        /** 發起挑戰時預設勾哪些好友：從好友卡點進來就只勾那位；否則好友不多時全勾（暫停分享的不勾）。 */
        fun initialPick(friends: List<FriendStatus>, only: String? = null, group: Set<String>? = null): Set<String> = when {
            only != null -> friends.filter { it.uid == only && !it.paused }.map { it.uid }.toSet()
            group != null -> friends.filter { it.uid in group && !it.paused }.map { it.uid }.toSet()
            friends.size <= 9 -> friends.filterNot { it.paused }.map { it.uid }.toSet()
            else -> emptySet()
        }

        /** 挑戰的一句話：去掉換行與多餘空白，最多 [NOTE_MAX] 字。 */
        /** 今天是最後一天的挑戰，早上提醒一句；沒有就回 null。 */
        fun lastDayNotice(challenges: List<Challenge>, today: Long): String? {
            val last = challenges.filter { it.endDay == today }
            if (last.isEmpty()) return null
            val names = last.take(2).joinToString("、") { "「${it.type.label}」" }
            return "${names}挑戰今天最後一天，一起撐完 💪"
        }

        fun cleanNote(raw: String): String = raw.replace(Regex("\\s+"), " ").trim().take(NOTE_MAX)

        private val MAIN_MEALS = setOf(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER)

        /** 今天有記錄早餐。 */
        fun breakfastLogged(mealTypes: Collection<MealType>): Boolean = MealType.BREAKFAST in mealTypes

        /** 今天早餐、午餐、晚餐都有記錄。 */
        fun threeMealsLogged(mealTypes: Collection<MealType>): Boolean = mealTypes.containsAll(MAIN_MEALS)

        /** 挑戰期間內有記錄的日子。 */
        fun logDaysInWindow(loggedDays: Set<Long>, startDay: Long, days: Int): List<Long> =
            loggedDays.filter { it in startDay until startDay + days }.sorted()
    }
}
