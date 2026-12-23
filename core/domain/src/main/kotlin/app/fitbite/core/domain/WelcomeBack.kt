package app.fitbite.core.domain

/** 好友隔了好幾天沒記錄、今天又開始記錄時，溫和地提醒你歡迎對方回來。 */
object WelcomeBack {
    /** 至少空了幾天沒記錄才算「回來」。 */
    const val MIN_GAP = 3

    /**
     * prevLastLogged：上次看到的最後記錄日；nowLastLogged：現在的最後記錄日。
     * 今天剛記錄、而且之前空了至少 [MIN_GAP] 天，就回傳空了幾天；否則 null。
     */
    fun gapDays(prevLastLogged: Long?, nowLastLogged: Long?, today: Long): Int? {
        if (prevLastLogged == null || nowLastLogged != today || prevLastLogged >= today) return null
        val gap = (today - prevLastLogged - 1).toInt()
        return gap.takeIf { it >= MIN_GAP }
    }

    /** 通知標題與內文；不提空了幾天，只說回來了，不給壓力。 */
    fun notice(names: List<String>): Pair<String, String>? = when {
        names.isEmpty() -> null
        names.size == 1 -> "${names[0]} 回來記錄了 👋" to "送個加油歡迎對方回來吧"
        else -> "${names[0]} 等 ${names.size} 位好友回來記錄了 👋" to "去好友分頁歡迎大家回來吧"
    }
}
