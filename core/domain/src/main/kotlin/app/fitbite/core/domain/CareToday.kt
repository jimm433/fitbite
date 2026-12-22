package app.fitbite.core.domain

/** 「我的」卡片：今天送出了幾次好友互動。 */
object CareToday {
    fun line(sent: Int): String? = if (sent > 0) "💌 今天送出 $sent 次關心" else null
}
