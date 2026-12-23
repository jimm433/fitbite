package app.fitbite.core.domain

/** 好友之間的「今日一問」：每天一題輕鬆的問題，回答會分享給好友。不問體重或熱量。 */
object DailyQuestion {
    const val ANSWER_MAX = 30

    val QUESTIONS = listOf(
        "今天最想吃的一道菜是？",
        "最近最喜歡的早餐是什麼？",
        "推薦一家你常去的小吃店？",
        "今天讓你開心的一件小事？",
        "你最愛的水果是？",
        "下雨天最想吃什麼？",
        "最近在追的劇或影片？",
        "週末最想去哪裡走走？",
        "你的療癒系點心是？",
        "今天想對自己說一句什麼？",
        "最喜歡的便利商店組合？",
        "如果今晚吃火鍋，必點什麼？",
        "最近發現的好喝飲料？",
        "最想學會做的一道料理？",
        "今天走了多少路，有去哪裡嗎？",
        "最喜歡的運動或伸展是？",
        "你的早餐店必點？",
        "最近睡得好嗎？幾點睡？",
        "如果卡卡可以吃一樣東西，你會給牠什麼？",
        "今天喝了什麼讓你提神？",
        "心目中第一名的麵食是？",
        "最想跟好友一起去吃的餐廳？",
    )

    fun questionOf(epochDay: Long): String = QUESTIONS[Math.floorMod(epochDay, QUESTIONS.size.toLong()).toInt()]

    /** 回答：去掉換行與多餘空白，最多 [ANSWER_MAX] 字。 */
    /** 晚上 8–9 點：自己還沒回答、已有好友回答時提醒一次（每天最多一次）。 */
    fun shouldNotify(hour: Int, today: Long, lastDay: Long?, iAnswered: Boolean, friendsAnswered: Int): Boolean =
        hour in 20..21 && lastDay != today && !iAnswered && friendsAnswered > 0

    fun notice(friendsAnswered: Int, today: Long): String =
        "$friendsAnswered 位好友回答了「${questionOf(today)}」，你也來分享吧 💭"

    /** 今天有回答、還沒按讚的好友（2 位以上才給「全部按讚」）。 */
    fun likable(friends: List<FriendStatus>, today: Long, liked: (String) -> Boolean): List<String> =
        friends.filter { it.answerOn(today) != null && !liked(it.uid) }.map { it.uid }

    /** 寬版好友小工具：今天幾位好友回答了今日一問（沒人回答就不顯示）。 */
    fun widgetLine(answered: Int, total: Int, iAnswered: Boolean): String? {
        if (answered <= 0 || total <= 0) return null
        return "💭 今日一問 $answered/$total 位回答了" + if (iAnswered) "" else "，換你囉"
    }

    /** 首頁提示：今天有好友「問問你」時的那一句。 */
    fun askedLine(names: List<String>): String? {
        val distinct = names.distinct()
        return when (distinct.size) {
            0 -> null
            1 -> "${distinct[0]} 想知道你的答案 💭"
            else -> "${distinct[0]} 等 ${distinct.size} 位好友想知道你的答案 💭"
        }
    }

    /** 你回答了以後，可以一次「問問」還沒回答、今天也還沒問過的好友。 */
    fun askable(iAnswered: Boolean, friends: List<FriendStatus>, today: Long, asked: (String) -> Boolean): List<String> =
        friends.filter { canAsk(iAnswered, it, today) && !asked(it.uid) }.map { it.uid }

    /** 好友今天的回答跟你一樣：通知內文（一位叫名字，多位說人數）。 */
    fun sameNotice(names: List<String>, answer: String): String? = when (names.size) {
        0 -> null
        1 -> "你和 ${names[0]} 今天的回答一樣：「$answer」💭"
        else -> "有 ${names.size} 位好友今天的回答跟你一樣：「$answer」💭"
    }

    /** 你今天回答了、好友還沒：好友卡多一顆「問問你」。 */
    fun canAsk(iAnswered: Boolean, friend: FriendStatus, today: Long): Boolean =
        iAnswered && !friend.paused && friend.answerOn(today) == null

    /** 好友小工具：今天的回答跟你一樣時，名字旁加 💭。 */
    fun widgetMark(theirs: String?, mine: String?): String =
        if (FriendFeed.sameAnswer(theirs, mine)) " 💭" else ""

    /** 今日一問卡的小統計：幾位好友回答了、幾位跟你一樣。 */
    fun answeredLine(answered: Int, total: Int, same: Int): String? {
        if (answered <= 0 || total <= 0) return null
        // 兩位以上好友全都回答了：小小慶祝一下。
        val base = if (answered >= total && total >= 2) "$total 位好友都回答了 🎉" else "$answered/$total 位好友回答了"
        return if (same > 0) "$base，有 $same 位跟你一樣 😆" else base
    }

    fun cleanAnswer(raw: String): String = raw.replace(Regex("\\s+"), " ").trim().take(ANSWER_MAX)
}
