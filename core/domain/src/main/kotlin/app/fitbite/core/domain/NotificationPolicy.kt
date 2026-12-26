package app.fitbite.core.domain

/** 通知的安靜時段與每日上限。時間都用「當天第幾分鐘」。 */
object NotificationPolicy {

    /** 安靜時段可以跨午夜（例如 22:00～07:00）；開始等於結束代表沒有安靜時段。 */
    fun isQuiet(minuteOfDay: Int, startMinute: Int, endMinute: Int): Boolean = when {
        startMinute == endMinute -> false
        startMinute < endMinute -> minuteOfDay in startMinute until endMinute
        else -> minuteOfDay >= startMinute || minuteOfDay < endMinute
    }

    /** [cap] 為 null 表示不限。 */
    fun underCap(sentToday: Int, cap: Int?): Boolean = cap == null || sentToday < cap

    enum class WeightReminder(val labelZh: String) {
        OFF("不提醒"),
        WEEKLY("每週一"),
        DAILY("每天"),
    }

    /** 早上 6～11 點、那天還沒量過才提醒。[dayOfWeek] 週一是 1。 */
    fun shouldRemindWeight(mode: WeightReminder, dayOfWeek: Int, hour: Int, recordedToday: Boolean): Boolean =
        hour in 6..11 && !recordedToday && when (mode) {
            WeightReminder.OFF -> false
            WeightReminder.WEEKLY -> dayOfWeek == 1
            WeightReminder.DAILY -> true
        }
}
