package app.fitbite.core.domain

/** 和一位好友「每天都有互動（送或收都算）」的連續天數。 */
object InteractionStreak {
    fun of(sentDays: Set<Long>, receivedDays: Set<Long>, today: Long): Int = DuoStreak.of(sentDays + receivedDays, today)

    /** 好友卡上的一句話：連續 2 天以上才顯示。 */
    fun line(days: Int): String? = if (days >= 2) "💬 你們連續 $days 天有互動" else null

    /** 最後一次互動（送或收）是哪一天；從沒互動過回傳 null。 */
    fun lastDay(sentDays: Set<Long>, receivedDays: Set<Long>): Long? = (sentDays + receivedDays).maxOrNull()

    /** 好一陣子（5–60 天）沒互動時，好友卡上溫和地提醒打聲招呼。 */
    fun missLine(lastDay: Long?, today: Long): String? {
        val gap = today - (lastDay ?: return null)
        return if (gap in 5..60) "👋 你們 $gap 天沒互動了，打聲招呼吧" else null
    }

    /** 好一陣子沒互動時，好友卡多一顆「打招呼」。 */
    fun wantsHello(lastDay: Long?, today: Long): Boolean = missLine(lastDay, today) != null
}
