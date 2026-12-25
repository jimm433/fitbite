package app.fitbite.core.domain

/** 好友清單上方的小提示：今天有幾位好友說累了或有壓力（只看心情，不看吃多少）。 */
object CareHint {
    fun count(friends: List<FriendStatus>, today: Long): Int =
        friends.count { it.moodOn(today) in setOf(Mood.TIRED, Mood.STRESSED) }

    /** 今天說累了或有壓力的好友（可以一次送抱抱）。 */
    fun uids(friends: List<FriendStatus>, today: Long): List<String> =
        friends.filter { it.moodOn(today) in setOf(Mood.TIRED, Mood.STRESSED) }.map { it.uid }

    /** 好友小工具：說累了或有壓力、今天還沒抱過的好友名字旁加 🤗。 */
    fun widgetMark(friend: FriendStatus, today: Long, hugged: Boolean): String =
        if (!hugged && friend.moodOn(today) in setOf(Mood.TIRED, Mood.STRESSED)) " 🤗" else ""

    /** 好友小工具：說好餓、今天還沒提醒過的好友名字旁加 🍚。 */
    fun hungryMark(friend: FriendStatus, today: Long, reminded: Boolean): String =
        if (!reminded && friend.moodOn(today) == Mood.HUNGRY) " 🍚" else ""

    /** 好友小工具：心情很棒、今天還沒一起開心過的好友名字旁加 ✨。 */
    /** 小工具：今天每日小任務都完成的好友名字旁加 ✅。 */
    fun questsMark(friend: FriendStatus, today: Long, meDone: Boolean = false): String = when {
        !friend.questsDoneOn(today) -> ""
        meDone -> " 🤝"
        else -> " ✅"
    }

    fun happyMark(friend: FriendStatus, today: Long, sent: Boolean): String =
        if (!sent && friend.moodOn(today) == Mood.GREAT) " ✨" else ""

    /** 小工具：連續 3 天以上互相關心的好友名字旁加 🔥。 */
    fun pendingLine(n: Int): String? = if (n > 0) "💌 還有 $n 位好友今天揪你或跟你問候，記得回一聲" else null

    /** 對方今天揪我或跟我問候、我還沒回。 */
    fun answerMark(pending: Boolean): String = if (pending) " 💌" else ""

    fun streakMark(mutualStreak: Int): String = if (mutualStreak >= 3) " 🔥" else ""

    /** 晚上 7–9 點提醒一次（每天最多一次）。 */
    fun shouldNotify(hour: Int, today: Long, lastDay: Long?): Boolean = hour in 19..21 && lastDay != today

    /** 通知內文：一位就叫名字，多位就說人數。 */
    fun notice(names: List<String>): String? = when (names.size) {
        0 -> null
        1 -> "${names[0]} 今天說累了，送個抱抱吧 🤗"
        else -> "今天有 ${names.size} 位好友說累了，送個抱抱吧 🤗"
    }

    fun line(friends: List<FriendStatus>, today: Long): String? =
        count(friends, today).takeIf { it > 0 }?.let { "今天有 $it 位好友說累了或有壓力，送個抱抱吧 🤗" }

    /** 我的卡片：今天餐點或回答收到的讚。 */
    /** 我的卡片：今天有幾位好友跟你「一起開心」。 */
    fun happyLine(n: Int): String? = if (n > 0) "😄 今天有 $n 位好友跟你一起開心" else null

    /** 我的卡片：今天有幾位好友提醒你好好吃一餐（說自己好餓時多一句）。 */
    fun eatWellLine(n: Int, myMood: Mood?): String? = when {
        n <= 0 -> null
        myMood == Mood.HUNGRY -> "🍙 今天有 $n 位好友提醒你好好吃一餐，快去吃吧"
        else -> "🍙 今天有 $n 位好友提醒你好好吃一餐"
    }

    /** 我的卡片：今天有幾位好友揪你吃飯或散步。 */
    /** 我的卡片：今天幾位好友揪你起來動一動。 */
    fun stretchLine(n: Int): String? = if (n > 0) "🙆 今天有 $n 位好友揪你動一動" else null

    /** 今天說有壓力、沒暫停分享的好友。 */
    fun stressedUids(friends: List<FriendStatus>, today: Long): List<String> =
        friends.filter { !it.paused && it.moodOn(today) == Mood.STRESSED }.map { it.uid }

    fun phoneDownLine(n: Int): String? = if (n > 0) "📵 今天有 $n 位好友揪你早點放下手機休息" else null

    fun sunshineLine(n: Int): String? = if (n > 0) "🌤️ 今天有 $n 位好友揪你午休出去曬太陽" else null

    /** 我的卡片：這週（週一起）揪好友一起做好習慣幾次。 */
    fun habitWeekLine(n: Int): String? = if (n > 0) "🌱 這週你揪好友一起做好習慣 $n 次" else null

    /** 這週的週一（epoch day）。1970-01-01 是週四。 */
    fun weekStart(today: Long): Long = today - Math.floorMod(today + 3, 7L)

    fun goodThingLine(n: Int): String? = if (n > 0) "🌟 今天有 $n 位好友想聽你的小確幸" else null

    fun warmUpLine(n: Int): String? = if (n > 0) "🧣 今天有 $n 位好友提醒你天冷穿暖" else null

    fun coolDownLine(n: Int): String? = if (n > 0) "🧊 今天有 $n 位好友提醒你天熱多喝水" else null

    fun newWeekLine(n: Int): String? = if (n > 0) "🌱 今天有 $n 位好友說新的一週一起慢慢來" else null

    fun wellDoneLine(n: Int): String? = if (n > 0) "🍵 今天有 $n 位好友說你辛苦了" else null

    fun veggieLine(n: Int): String? = if (n > 0) "🥦 今天有 $n 位好友揪你晚餐多吃青菜" else null

    fun mealPrepLine(n: Int): String? = if (n > 0) "🍱 今天有 $n 位好友揪你準備下週便當" else null

    fun slowEatLine(n: Int): String? = if (n > 0) "🐢 今天有 $n 位好友提醒你慢慢吃" else null

    fun cookLine(n: Int): String? = if (n > 0) "🍳 今天有 $n 位好友揪你一起下廚" else null

    fun stairsLine(n: Int): String? = if (n > 0) "🪜 今天有 $n 位好友揪你走樓梯" else null

    fun tryNewLine(n: Int): String? = if (n > 0) "🥗 今天有 $n 位好友揪你試新菜色" else null

    fun picnicLine(n: Int): String? = if (n > 0) "🧺 今天有 $n 位好友揪你去野餐" else null

    fun warmSoupLine(n: Int): String? = if (n > 0) "🍲 今天有 $n 位好友提醒你喝碗熱湯" else null

    fun teaBreakLine(n: Int): String? = if (n > 0) "🍵 今天有 $n 位好友揪你喝杯茶" else null

    fun bedtimeStretchLine(n: Int): String? = if (n > 0) "🧘 今天有 $n 位好友揪你睡前拉拉筋" else null

    fun waterBottleLine(n: Int): String? = if (n > 0) "🫗 今天有 $n 位好友提醒你帶水壺" else null

    fun eyeRestLine(n: Int): String? = if (n > 0) "👀 今天有 $n 位好友提醒你讓眼睛休息" else null

    fun groceryLine(n: Int): String? = if (n > 0) "🛒 今天有 $n 位好友揪你去買菜" else null

    fun restDayLine(n: Int): String? = if (n > 0) "🛋️ 今天有 $n 位好友提醒你好好放鬆" else null

    fun bentoLine(n: Int): String? = if (n > 0) "🍱 今天有 $n 位好友約你明天一起帶便當" else null

    fun postureLine(n: Int): String? = if (n > 0) "🪑 今天有 $n 位好友提醒你坐正、放鬆肩膀" else null

    fun songLine(n: Int): String? = if (n > 0) "🎵 今天有 $n 位好友想聽你分享一首歌" else null

    fun callFamilyLine(n: Int): String? = if (n > 0) "📞 今天有 $n 位好友提醒你打給家人" else null

    fun lunchNapLine(n: Int): String? = if (n > 0) "😴 今天有 $n 位好友揪你午休一下" else null

    fun sunsetLine(n: Int): String? = if (n > 0) "🌇 今天有 $n 位好友揪你看看夕陽" else null

    fun journalLine(n: Int): String? = if (n > 0) "✍️ 今天有 $n 位好友揪你寫一句日記" else null

    fun freshAirLine(n: Int): String? = if (n > 0) "🪟 今天有 $n 位好友揪你開窗透透氣" else null

    fun tidyUpLine(n: Int): String? = if (n > 0) "🧹 今天有 $n 位好友揪你整理一下" else null

    fun hobbyLine(n: Int): String? = if (n > 0) "🎨 今天有 $n 位好友揪你做喜歡的事" else null

    fun plantCareLine(n: Int): String? = if (n > 0) "🪴 今天有 $n 位好友揪你幫植物澆水" else null

    fun praiseLine(n: Int): String? = if (n > 0) "🌟 今天有 $n 位好友誇你很棒" else null

    fun readPagesLine(n: Int): String? = if (n > 0) "📖 今天有 $n 位好友揪你讀幾頁書" else null

    fun stargazeLine(n: Int): String? = if (n > 0) "🌙 今天有 $n 位好友揪你看看星星" else null

    fun funnyLine(n: Int): String? = if (n > 0) "😄 今天有 $n 位好友跟你分享好笑的事" else null

    fun recipeLine(n: Int): String? = if (n > 0) "🍳 今天有 $n 位好友跟你分享食譜" else null

    fun thinkingOfYouLine(n: Int): String? = if (n > 0) "💭 今天有 $n 位好友說想到你了" else null

    fun smileLine(n: Int): String? = if (n > 0) "🙂 今天有 $n 位好友送你微笑" else null

    fun puzzleLine(n: Int): String? = if (n > 0) "🧩 今天有 $n 位好友出謎題給你" else null

    fun weatherTalkLine(n: Int): String? = if (n > 0) "⛅ 今天有 $n 位好友跟你聊喜歡的天氣" else null

    fun colorTalkLine(n: Int): String? = if (n > 0) "🖍️ 今天有 $n 位好友跟你聊喜歡的顏色" else null

    fun scentTalkLine(n: Int): String? = if (n > 0) "🌸 今天有 $n 位好友跟你聊喜歡的香味" else null

    fun breakfastTalkLine(n: Int): String? = if (n > 0) "🥐 今天有 $n 位好友跟你聊喜歡的早餐" else null

    fun discoveryLine(n: Int): String? = if (n > 0) "🔍 今天有 $n 位好友跟你分享小發現" else null

    fun animalTalkLine(n: Int): String? = if (n > 0) "🐨 今天有 $n 位好友跟你聊喜歡的動物" else null

    fun smallWinLine(n: Int): String? = if (n > 0) "👣 今天有 $n 位好友跟你分享小進步" else null

    fun seasonLine(n: Int): String? = if (n > 0) "🍂 今天有 $n 位好友跟你聊喜歡的季節" else null

    fun lifeTipLine(n: Int): String? = if (n > 0) "🪄 今天有 $n 位好友跟你分享小撇步" else null

    fun childhoodLine(n: Int): String? = if (n > 0) "🪁 今天有 $n 位好友跟你聊小時候" else null

    fun hometownLine(n: Int): String? = if (n > 0) "🏡 今天有 $n 位好友跟你聊家鄉味" else null

    fun shareQuoteLine(n: Int): String? = if (n > 0) "🔖 今天有 $n 位好友跟你分享喜歡的話" else null

    fun kindActLine(n: Int): String? = if (n > 0) "💝 今天有 $n 位好友約你做小善事" else null

    fun comfortItemLine(n: Int): String? = if (n > 0) "🧸 今天有 $n 位好友跟你分享療癒小物" else null

    fun placeLine(n: Int): String? = if (n > 0) "🗺️ 今天有 $n 位好友跟你聊想去的地方" else null

    fun gratefulLine(n: Int): String? = if (n > 0) "🌻 今天有 $n 位好友跟你交換感謝的事" else null

    fun dreamLine(n: Int): String? = if (n > 0) "🌠 今天有 $n 位好友跟你聊小夢想" else null

    fun photoLine(n: Int): String? = if (n > 0) "📸 今天有 $n 位好友約你分享照片" else null

    fun lookForwardLine(n: Int): String? = if (n > 0) "🌈 今天有 $n 位好友跟你分享期待的事" else null

    fun learnNewLine(n: Int): String? = if (n > 0) "💡 今天有 $n 位好友約你學點新東西" else null

    fun showRecLine(n: Int): String? = if (n > 0) "🎬 今天有 $n 位好友跟你推薦好劇" else null

    fun weekendPlanLine(n: Int): String? = if (n > 0) "🗓️ 今天有 $n 位好友想聽你的週末計畫" else null

    fun sceneryLine(n: Int): String? = if (n > 0) "🏞️ 今天有 $n 位好友跟你分享風景" else null

    fun brunchLine(n: Int): String? = if (n > 0) "🥞 今天有 $n 位好友揪你吃早午餐" else null

    fun eveningWalkLine(n: Int): String? = if (n > 0) "🌙 今天有 $n 位好友揪你飯後散步" else null

    fun goodLuckLine(n: Int): String? = if (n > 0) "🍀 今天有 $n 位好友祝你一切順利" else null

    /** 12/26–12/31：一年快結束時，回顧你和好友互相打氣的次數（送出＋收到）。 */
    fun yearEndLine(today: Long, sent: Int, received: Int): String? {
        val d = java.time.LocalDate.ofEpochDay(today)
        val total = sent + received
        return if (d.monthValue == 12 && d.dayOfMonth >= 26 && total > 0) "🎆 一年快結束了，你和好友互相打氣了 $total 次，謝謝彼此陪伴" else null
    }

    /** 小工具標題後面：今天收到幾份好友的關心（回謝不算）；沒有就不加。 */
    fun widgetReceivedSuffix(n: Int): String = if (n > 0) " · 💝 $n" else ""

    fun clapLine(n: Int): String? = if (n > 0) "👏 今天有 $n 位好友幫你拍拍手" else null

    fun breatheLine(n: Int): String? = if (n > 0) "🍃 今天有 $n 位好友陪你深呼吸" else null

    fun fruitLine(n: Int): String? = if (n > 0) "🍎 今天有 $n 位好友揪你吃水果" else null

    fun weekendLine(n: Int): String? = if (n > 0) "🎉 今天有 $n 位好友祝你週末愉快" else null

    fun invitesLine(meals: Int, walks: Int): String? = when {
        meals > 0 && walks > 0 -> "🍽️ 今天有 $meals 位好友揪你吃飯、$walks 位揪你散步"
        meals > 0 -> "🍽️ 今天有 $meals 位好友揪你吃飯"
        walks > 0 -> "🚶 今天有 $walks 位好友揪你散步"
        else -> null
    }

    fun likesLine(likes: Int): String? = if (likes > 0) "👍 今天你的分享收到 $likes 個讚" else null

    /** 我的卡片：今天收到的抱抱（說自己累了時多一句早點休息）。 */
    fun receivedLine(hugs: Int, myMood: Mood?): String? = when {
        hugs <= 0 -> null
        myMood == Mood.TIRED || myMood == Mood.STRESSED -> "🤗 今天收到 $hugs 個抱抱，辛苦了，早點休息"
        else -> "🤗 今天收到 $hugs 個抱抱"
    }
}
