package app.fitbite.core.domain

/**
 * 週日晚上的一週回顧通知。只講記錄與喝水的習慣，不提熱量或體重。
 */
object WeeklyRecap {

    /** 週日 19:00 之後才送。 */
    const val SEND_HOUR = 19

    /**
     * [dayOfWeek] 1=週一…7=週日；[weekStart] 本週一的 epoch day；
     * [lastSentWeekStart] 上次送出時那週的週一。
     */
    fun shouldSend(dayOfWeek: Int, hour: Int, weekStart: Long, lastSentWeekStart: Long?): Boolean =
        dayOfWeek == 7 && hour >= SEND_HOUR && lastSentWeekStart != weekStart

    /** 算進「一起做好習慣」的互動。 */
    val HABIT_TYPES = setOf(
        FriendInteraction.STRETCH, FriendInteraction.FRUIT, FriendInteraction.BREATHE,
        FriendInteraction.SUNSHINE, FriendInteraction.WEEKEND_WALK, FriendInteraction.PHONE_DOWN,
    )

    fun message(
        loggedDays: Int,
        waterDays: Int,
        streak: Int,
        cheersSent: Int = 0,
        duoDays: Int = 0,
        threeMealDays: Int = 0,
        careDays: Int = 0,
        friendsCared: Int = 0,
        groupAllDays: Int = 0,
        friendsBack: Int = 0,
        teamDoneDays: Int = 0,
        received: Int = 0,
        answerDays: Int = 0,
        sameAnswers: Int = 0,
        /** 這週有幾天你關心了好友、也收到好友的關心。 */
        mutualDays: Int = 0,
        /** 這週揪好友一起做好習慣（伸展、水果、深呼吸、曬太陽、散步、放下手機）幾次。 */
        habitInvites: Int = 0,
        /** 這週有幾天跟好友互相揪了同一種好習慣。 */
        habitTogetherDays: Int = 0,
        /** 這週有幾天自己和好友都完成了每日小任務。 */
        questsTogetherDays: Int = 0,
        /** 這週幫完成小任務的好友拍拍手幾次。 */
        claps: Int = 0,
        /** 這週揪好友晚餐多吃青菜幾次。 */
        veggies: Int = 0,
        /** 這週揪好友飯後散步幾次。 */
        eveningWalks: Int = 0,
        /** 這週揪好友吃早午餐幾次。 */
        brunches: Int = 0,
        /** 這週揪好友準備便當幾次。 */
        mealPreps: Int = 0,
        /** 這週提醒好友慢慢吃幾次。 */
        slowEats: Int = 0,
        /** 這週揪好友下廚幾次。 */
        cooks: Int = 0,
        /** 這週揪好友走樓梯幾次。 */
        stairs: Int = 0,
        /** 這週揪好友試新菜色幾次。 */
        tryNew: Int = 0,
        /** 這週揪好友野餐幾次。 */
        picnics: Int = 0,
        /** 這週提醒好友喝熱湯幾次。 */
        warmSoups: Int = 0,
        /** 這週揪好友喝茶幾次。 */
        teaBreaks: Int = 0,
        /** 這週揪好友睡前拉筋幾次。 */
        bedtimeStretches: Int = 0,
        /** 這週提醒好友帶水壺幾次。 */
        waterBottles: Int = 0,
        /** 這週提醒好友讓眼睛休息幾次。 */
        eyeRests: Int = 0,
        /** 這週揪好友去買菜幾次。 */
        groceries: Int = 0,
        /** 這週提醒好友好好放鬆幾次。 */
        restDays: Int = 0,
        /** 這週約好友帶便當幾次。 */
        bentos: Int = 0,
        /** 這週提醒好友坐正幾次。 */
        postures: Int = 0,
        /** 這週邀好友分享歌幾次。 */
        songs: Int = 0,
        /** 這週提醒好友打給家人幾次。 */
        familyCalls: Int = 0,
        /** 這週揪好友午休幾次。 */
        lunchNaps: Int = 0,
        /** 這週揪好友看夕陽幾次。 */
        sunsets: Int = 0,
        /** 這週揪好友寫日記幾次。 */
        journals: Int = 0,
        /** 這週揪好友開窗透透氣幾次。 */
        freshAirs: Int = 0,
        /** 這週揪好友整理一下幾次。 */
        tidyUps: Int = 0,
        /** 這週揪好友做喜歡的事幾次。 */
        hobbies: Int = 0,
        /** 這週揪好友幫植物澆水幾次。 */
        plantCares: Int = 0,
        praises: Int = 0,
        readPages: Int = 0,
        stargazes: Int = 0,
        funnies: Int = 0,
        recipes: Int = 0,
        thinkingOfYous: Int = 0,
        sceneries: Int = 0,
        smiles: Int = 0,
        weekendPlans: Int = 0,
        showRecs: Int = 0,
        learnNews: Int = 0,
        lookForwards: Int = 0,
        sharePhotos: Int = 0,
        puzzles: Int = 0,
        dreams: Int = 0,
        gratefuls: Int = 0,
        places: Int = 0,
        comfortItems: Int = 0,
        kindActs: Int = 0,
        quotesShared: Int = 0,
        hometowns: Int = 0,
        childhoods: Int = 0,
        lifeTips: Int = 0,
        seasons: Int = 0,
        smallWins: Int = 0,
        animalTalks: Int = 0,
        discoveries: Int = 0,
        breakfastTalks: Int = 0,
        scentTalks: Int = 0,
        colorTalks: Int = 0,
        weatherTalks: Int = 0,
    ): String {
        val first = when {
            loggedDays >= 7 -> "這週 7 天全都有記錄，太穩了！"
            loggedDays >= 4 -> "這週記錄了 $loggedDays 天，節奏很好。"
            loggedDays >= 1 -> "這週記錄了 $loggedDays 天，下週多記一天就好。"
            else -> "這週比較忙吧？下週從一餐開始就好。"
        }
        val parts = mutableListOf(first)
        if (threeMealDays > 0) parts += "三餐都記錄的有 $threeMealDays 天 🍱"
        if (waterDays > 0) parts += "喝水達標 $waterDays 天。"
        if (streak >= 2) parts += "目前連續 $streak 天。"
        if (duoDays > 0) parts += "有 $duoDays 天和好友一起記錄 🤝"
        if (cheersSent > 0) parts += "你還給好友送了 $cheersSent 次鼓勵 💛"
        if (answerDays >= 3) parts += "回答了 $answerDays 天今日一問 💭"
        if (sameAnswers > 0) parts += "有 $sameAnswers 次跟好友回答一樣，心有靈犀 ✨"
        if (received > 0) parts += "好友這週送了你 $received 次關心 💌"
        if (careDays >= 5) parts += "這週有 $careDays 天都有關心好友 💌"
        if (mutualDays >= 3) parts += "有 $mutualDays 天你和好友互相關心 💞"
        if (habitInvites >= 2) parts += "揪好友一起做好習慣 $habitInvites 次 🌱"
        if (questsTogetherDays > 0) parts += "有 $questsTogetherDays 天跟好友一起完成每日小任務 ✅"
        if (claps > 0) parts += "幫好友拍拍手 $claps 次 👏"
        if (veggies > 0) parts += "揪好友多吃青菜 $veggies 次 🥦"
        if (eveningWalks > 0) parts += "揪好友飯後散步 $eveningWalks 次 🌙"
        if (brunches > 0) parts += "揪好友吃早午餐 $brunches 次 🥞"
        if (mealPreps > 0) parts += "揪好友準備下週便當 $mealPreps 次 🍱"
        if (slowEats > 0) parts += "提醒好友慢慢吃 $slowEats 次 🐢"
        if (cooks > 0) parts += "揪好友一起下廚 $cooks 次 🍳"
        if (stairs > 0) parts += "揪好友走樓梯 $stairs 次 🪜"
        if (tryNew > 0) parts += "揪好友試新菜色 $tryNew 次 🥗"
        if (picnics > 0) parts += "揪好友去野餐 $picnics 次 🧺"
        if (warmSoups > 0) parts += "提醒好友喝熱湯 $warmSoups 次 🍲"
        if (teaBreaks > 0) parts += "揪好友喝茶 $teaBreaks 次 🍵"
        if (bedtimeStretches > 0) parts += "揪好友睡前拉筋 $bedtimeStretches 次 🧘"
        if (waterBottles > 0) parts += "提醒好友帶水壺 $waterBottles 次 🫗"
        if (eyeRests > 0) parts += "提醒好友讓眼睛休息 $eyeRests 次 👀"
        if (groceries > 0) parts += "揪好友去買菜 $groceries 次 🛒"
        if (restDays > 0) parts += "提醒好友好好放鬆 $restDays 次 🛋️"
        if (bentos > 0) parts += "約好友帶便當 $bentos 次 🍱"
        if (postures > 0) parts += "提醒好友坐正 $postures 次 🪑"
        if (songs > 0) parts += "和好友交換歌單 $songs 次 🎵"
        if (familyCalls > 0) parts += "提醒好友打給家人 $familyCalls 次 📞"
        if (lunchNaps > 0) parts += "揪好友午休 $lunchNaps 次 😴"
        if (sunsets > 0) parts += "和好友一起看夕陽 $sunsets 次 🌇"
        if (journals > 0) parts += "揪好友寫一句日記 $journals 次 ✍️"
        if (freshAirs > 0) parts += "揪好友開窗透透氣 $freshAirs 次 🪟"
        if (tidyUps > 0) parts += "揪好友整理一下 $tidyUps 次 🧹"
        if (hobbies > 0) parts += "揪好友做喜歡的事 $hobbies 次 🎨"
        if (plantCares > 0) parts += "揪好友幫植物澆水 $plantCares 次 🪴"
        if (praises > 0) parts += "誇誇好友 $praises 次 🌟"
        if (readPages > 0) parts += "揪好友讀書 $readPages 次 📖"
        if (stargazes > 0) parts += "揪好友看星星 $stargazes 次 🌙"
        if (funnies > 0) parts += "跟好友分享好笑的事 $funnies 次 😄"
        if (recipes > 0) parts += "跟好友分享食譜 $recipes 次 🍳"
        if (thinkingOfYous > 0) parts += "跟好友說想到你了 $thinkingOfYous 次 💭"
        if (sceneries > 0) parts += "跟好友分享風景 $sceneries 次 🏞️"
        if (smiles > 0) parts += "送好友微笑 $smiles 次 🙂"
        if (weekendPlans > 0) parts += "跟好友聊週末計畫 $weekendPlans 次 🗓️"
        if (showRecs > 0) parts += "跟好友推薦好劇 $showRecs 次 🎬"
        if (learnNews > 0) parts += "跟好友一起學新東西 $learnNews 次 💡"
        if (lookForwards > 0) parts += "跟好友分享期待的事 $lookForwards 次 🌈"
        if (sharePhotos > 0) parts += "跟好友分享照片 $sharePhotos 次 📸"
        if (puzzles > 0) parts += "出謎題給好友 $puzzles 次 🧩"
        if (dreams > 0) parts += "跟好友聊小夢想 $dreams 次 🌠"
        if (gratefuls > 0) parts += "跟好友交換感謝的事 $gratefuls 次 🌻"
        if (places > 0) parts += "跟好友聊想去的地方 $places 次 🗺️"
        if (comfortItems > 0) parts += "跟好友分享療癒小物 $comfortItems 次 🧸"
        if (kindActs > 0) parts += "約好友做小善事 $kindActs 次 💝"
        if (quotesShared > 0) parts += "跟好友分享喜歡的話 $quotesShared 次 🔖"
        if (hometowns > 0) parts += "跟好友聊家鄉味 $hometowns 次 🏡"
        if (childhoods > 0) parts += "跟好友聊小時候 $childhoods 次 🪁"
        if (lifeTips > 0) parts += "跟好友交換生活小撇步 $lifeTips 次 🪄"
        if (seasons > 0) parts += "跟好友聊喜歡的季節 $seasons 次 🍂"
        if (smallWins > 0) parts += "跟好友分享小進步 $smallWins 次 👣"
        if (animalTalks > 0) parts += "跟好友聊喜歡的動物 $animalTalks 次 🐨"
        if (discoveries > 0) parts += "跟好友分享小發現 $discoveries 次 🔍"
        if (breakfastTalks > 0) parts += "跟好友聊喜歡的早餐 $breakfastTalks 次 🥐"
        if (scentTalks > 0) parts += "跟好友聊喜歡的香味 $scentTalks 次 🌸"
        if (colorTalks > 0) parts += "跟好友聊喜歡的顏色 $colorTalks 次 🖍️"
        if (weatherTalks > 0) parts += "跟好友聊喜歡的天氣 $weatherTalks 次 ⛅"
        if (habitTogetherDays > 0) parts += "有 $habitTogetherDays 天跟好友互相揪了同一種好習慣，好有默契 ✨"
        if (friendsCared >= 2) parts += "一共關心了 $friendsCared 位好友 🤝"
        if (groupAllDays > 0) parts += "好友分組全員到齊 $groupAllDays 天 🎉"
        if (teamDoneDays > 0) parts += "挑戰全員到齊 $teamDoneDays 天 🙌"
        if (friendsBack > 0) parts += "有 $friendsBack 位好友隔了幾天又回來記錄 👋"
        return parts.joinToString(" ")
    }
}
