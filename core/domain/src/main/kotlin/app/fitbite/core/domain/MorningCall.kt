package app.fitbite.core.domain

/** 晚上幫好友預約「明天早上叫你吃早餐」：隔天早上 [HOUR] 點後才出現。 */
object MorningCall {
    const val HOUR = 7

    /** 送出時要叫醒的日子＝明天。 */
    fun wakeDayFor(today: Long): Long = today + 1

    /** 時間到了沒（沒有預約日的舊資料直接算到了）。 */
    fun isDue(wakeDay: Long?, today: Long, hour: Int): Boolean = when {
        wakeDay == null -> true
        wakeDay < today -> true
        wakeDay == today -> hour >= HOUR
        else -> false
    }

    /** 只在預約當天早上通知；錯過一整天就不再補發。 */
    fun shouldNotify(wakeDay: Long?, today: Long, hour: Int): Boolean =
        wakeDay != null && wakeDay == today && hour >= HOUR
}
