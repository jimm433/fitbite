package app.fitbite.core.domain

/** 每週三晚上一次：提醒有哪些好友好一陣子沒互動了。 */
object MissYouNudge {
    /** 週三（epochDay 換算星期）晚上 7 點後，而且這週還沒提醒過。 */
    fun shouldSend(today: Long, hour: Int, lastSentDay: Long?): Boolean {
        val isWednesday = Math.floorMod(today + 3, 7L) == 2L
        return isWednesday && hour >= 19 && (lastSentDay == null || today - lastSentDay >= 7)
    }

    /** names：好久沒互動的好友名稱；沒有就不提醒。 */
    fun message(names: List<String>): String? = when {
        names.isEmpty() -> null
        names.size == 1 -> "和 ${names[0]} 好一陣子沒互動了，打聲招呼吧 👋"
        names.size == 2 -> "和 ${names[0]}、${names[1]} 好一陣子沒互動了，打聲招呼吧 👋"
        else -> "和 ${names[0]}、${names[1]} 等 ${names.size} 位好友好一陣子沒互動了，打聲招呼吧 👋"
    }
}
