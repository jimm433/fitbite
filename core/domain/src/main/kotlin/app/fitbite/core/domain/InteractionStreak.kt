package app.fitbite.core.domain

/** 和一位好友「每天都有互動（送或收都算）」的連續天數。 */
object InteractionStreak {
    fun of(sentDays: Set<Long>, receivedDays: Set<Long>, today: Long): Int = DuoStreak.of(sentDays + receivedDays, today)

    /** 好友卡上的一句話：連續 2 天以上才顯示。 */
    fun line(days: Int): String? = if (days >= 2) "💬 你們連續 $days 天有互動" else null
}
