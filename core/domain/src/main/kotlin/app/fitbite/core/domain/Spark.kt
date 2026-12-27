package app.fitbite.core.domain

/**
 * 火花：和一位好友連續幾天都有互傳（同一天你傳了、對方也傳了，留言、貼圖、互動都算）。
 * [days] 今天還沒互傳時是到昨天為止的天數，過了今天沒續上就歸零。
 */
data class Spark(val days: Int, val sentToday: Boolean, val gotToday: Boolean) {
    /** 今天已經續上了。 */
    val lit: Boolean get() = sentToday && gotToday

    /** 連續 3 天以上才有火花。 */
    val shown: Boolean get() = days >= SHOW_FROM

    /** 今天還差什麼；還沒有火花時說怎麼點亮。 */
    val hint: String
        get() = when {
            !shown && days == 0 -> "每天互傳一則，連續 $SHOW_FROM 天就會點亮"
            !shown -> "再連續互傳 ${SHOW_FROM - days} 天就會點亮"
            lit -> "今天續上了"
            !sentToday -> "今天傳一則就能續"
            else -> "等對方回你就續上"
        }

    companion object {
        const val SHOW_FROM = 3

        fun of(sent: Set<Long>, got: Set<Long>, today: Long): Spark =
            Spark(MutualCare.streak(sent, got, today), today in sent, today in got)
    }
}
