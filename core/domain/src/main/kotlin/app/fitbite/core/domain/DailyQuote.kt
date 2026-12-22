package app.fitbite.core.domain

/**
 * 每天一句可以送給好友的打氣句。只鼓勵好好照顧自己，不談體重、熱量或少吃。
 * 送出時只傳編號，收到的一方用自己 App 裡的句子顯示，不會收到任意文字。
 */
object DailyQuote {
    val LINES = listOf(
        "今天也好好吃飯，你已經很棒了",
        "慢慢來也沒關係，每一步都算數",
        "記得喝水、記得休息，也記得對自己好一點",
        "不用完美，有在照顧自己就很好",
        "今天辛苦了，晚上早點睡",
        "吃得開心、睡得安穩，就是好的一天",
        "你比你想的還要努力",
        "累了就停一下，明天再繼續",
        "一起把日子過得舒服一點吧",
        "好好吃一頓早餐，是給自己的禮物",
        "今天也幫你加油，有我陪你",
        "多走幾步路，順便看看天空",
        "有好好吃飯的你，最可愛",
        "不管今天怎麼樣，你都值得被好好對待",
        "給自己一杯水和一個微笑",
        "小小的習慣，慢慢會變成大大的改變",
        "今天也一起記錄吧，不用有壓力",
        "記得對自己說一聲：做得好",
        "吃到喜歡的東西，就好好享受它",
        "陪你一起，慢慢變成更舒服的自己",
        "休息也是照顧自己的一部分",
        "今天的你也很努力喔",
        "願你今天吃得飽、睡得好、心情好",
        "一起加油，但不用勉強",
    )

    /** 這一天的打氣句編號；同一天大家看到的是同一句。 */
    fun indexFor(epochDay: Long): Int = Math.floorMod(epochDay, LINES.size.toLong()).toInt()

    fun forDay(epochDay: Long): String = LINES[indexFor(epochDay)]

    /** 收到的編號不合法就回 null（只用 App 內建的句子）。 */
    fun at(index: Long?): String? = index?.takeIf { it in LINES.indices.first.toLong()..LINES.indices.last.toLong() }?.let { LINES[it.toInt()] }
}
