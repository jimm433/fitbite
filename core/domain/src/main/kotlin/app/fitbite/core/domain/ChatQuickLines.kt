package app.fitbite.core.domain

/** 聊天的快速回覆：依時間和好友今天的狀態換幾句最貼切的放前面。 */
object ChatQuickLines {

    val BASE = listOf("加油！", "今天吃什麼？", "我記錄了 ✓", "一起去走走？", "記得喝水", "晚安～")

    /** 對方最後傳來一則訊息（不是自己傳的）時，可以一鍵回的表情。 */
    val REACTIONS = listOf("❤️", "👍", "😂", "🥰", "👏")

    fun reactionsFor(lastFromFriend: Boolean?): List<String> = if (lastFromFriend == true) REACTIONS else emptyList()

    fun forFriend(
        friend: FriendStatus?,
        today: Long,
        hour: Int,
        lastInteraction: Long? = null,
        welcomedBack: Boolean = false,
        myWeekGoal: WeekGoal? = null,
        challenges: List<Challenge> = emptyList(),
        myAnswer: String? = null,
        myMood: Mood? = null,
        receivedToday: List<FriendInteraction> = emptyList(),
        myMeals: List<String> = emptyList(),
        mutualDays: Int = 0,
        mutualStreak: Int = 0,
        myQuestsDone: Boolean = false,
    ): List<String> {
        val front = buildList {
            friend?.let { challengeLine(challenges, it.uid, today) }?.let { add(it) }
            thanksLine(receivedToday)?.let { add(it) }
            // 隔了幾天又回來記錄：只歡迎，不問為什麼沒記。
            if (welcomedBack) add("歡迎回來！一起慢慢來 😊")
            if (InteractionStreak.wantsHello(lastInteraction, today)) add("好久不見！最近好嗎？")
            // 這 7 天常常互相關心：說一聲謝謝。
            if (mutualStreak >= 3) {
                add("我們已經連續 $mutualStreak 天互相關心了 🔥 明天也要喔")
            } else if (mutualDays >= 3) {
                add("這週我們常常互相關心耶 💞 謝謝你")
            }
            if (friend != null && Birthday.isToday(friend.birthday, today)) add("生日快樂 🎂")
            if (friend != null && Birthday.daysUntil(friend.birthday, today) in 1..3) add("生日快到了，先祝你生日快樂 🎁")
            friend?.let { anniversaryLine(FriendDays.daysTogether(it.friendSinceDay, today)) }?.let { add(it) }
            friend?.let { anniversaryEveLine(FriendDays.daysTogether(it.friendSinceDay, today + 1)) }?.let { add(it) }
            sameMoodLine(myMood, friend?.moodOn(today))?.let { add(it) }
            askCheerLine(myMood, friend?.moodOn(today))?.let { add(it) }
            when (friend?.moodOn(today)) {
                Mood.TIRED -> {
                    add("辛苦了，抱一個")
                    add("今天早點休息喔 🌙")
                }
                Mood.STRESSED -> {
                    add("辛苦了，抱一個")
                    add("壓力大的時候，記得深呼吸 🍃")
                }
                Mood.OK -> add("今天還不錯就好 🙂")
                Mood.HUNGRY -> {
                    add("快去吃點好吃的！")
                    // 你今天分享過餐點：推薦一道給說好餓的好友（只說吃什麼，不提份量）。
                    myMeals.firstOrNull()?.let { add("我今天吃了「$it」，推薦給你 😋") }
                }
                Mood.GREAT -> add("看你心情很好耶 😄")
                else -> Unit
            }
            if (friend?.questsDoneOn(today) == true) {
                add(if (myQuestsDone) "我們今天小任務都完成了，明天也一起 🤝" else "你今天小任務都完成了耶，好厲害 ✅")
            }
            friend?.answerOn(today)?.let { answerLine(it, myAnswer) }?.let { add(it) }
            // 你回答了、對方還沒：在聊天裡也能問問。
            if (friend != null && myAnswer != null && DailyQuestion.canAsk(true, friend, today)) add("今天的每日一問你會怎麼回答？💭")
            friend?.let { MealShare.common(myMeals, it.mealsOn(today)).firstOrNull() }?.let { add("我們今天都吃了「$it」耶 🍽️") }
            if (friend != null && friend.mealsOn(today).isNotEmpty()) add("你今天吃的看起來好好吃")
            if (friend != null && !friend.paused && friend.waterDoneOn(today)) add("今天喝水達標耶 💧")
            if (friend?.badgeOn(today) != null) add("恭喜拿到新徽章 🏅")
            friend?.weekGoalOn(today)?.let {
                if (it == myWeekGoal) add("我們這週都選了「${it.label}」，一起努力 🤝")
                else add("這週「${it.label}」一起加油 🌱")
            }
            // 連續記錄里程碑：只看天數，不提吃多少。
            if (friend != null && !friend.paused) {
                FriendSquad.milestoneOf(friend, today)?.let { add("連續記錄 $it 天，好厲害 🎉") }
                FriendSquad.nearMilestoneOf(friend, today)?.let { add("再一天就連續 $it 天了，加油 🔥") }
            }
            when (hour) {
                in 5..10 -> add("早安！")
                in 11..13 -> add("午餐吃了嗎？")
                in 17..19 -> add("晚餐吃什麼？")
                else -> Unit
            }
            // 平日下午：坐久了，一起起來伸展一下。
            if (hour in FriendInteraction.STRETCH_HOURS && !FriendInteraction.isWeekend(today)) add("坐好久了，一起起來動一動吧 🙆")
            if (hour in FriendInteraction.FRUIT_HOURS && FriendInteraction.isWeekend(today)) add("下午了，一起吃點水果吧 🍎")
            if (hour in FriendInteraction.SUNSHINE_HOURS && !FriendInteraction.isWeekend(today)) add("午休一起出去曬曬太陽吧 🌤️")
            if (hour in FriendInteraction.GOOD_LUCK_HOURS && !FriendInteraction.isWeekend(today)) add("今天也祝你一切順利 🍀")
            if (hour in FriendInteraction.WELL_DONE_HOURS && !FriendInteraction.isWeekend(today)) add("今天辛苦了，晚上好好休息 🍵")
            if (hour in FriendInteraction.MEAL_PREP_HOURS && FriendInteraction.isSunday(today)) add("下週想帶什麼便當？一起想想 🍱")
            if (hour in FriendInteraction.SLOW_EAT_HOURS) add("午餐吃什麼？記得慢慢吃 🐢")
            if (hour in FriendInteraction.COOK_HOURS && FriendInteraction.isWeekend(today)) add("週末要不要自己煮點什麼？🍳")
            if (hour in FriendInteraction.STAIRS_HOURS && !FriendInteraction.isWeekend(today)) add("等等一起走一段樓梯吧 🪜")
            if (hour in FriendInteraction.TRY_NEW_HOURS && FriendInteraction.isWednesday(today)) add("今天有想試的新菜色嗎？🥗")
            if (hour in FriendInteraction.PICNIC_HOURS && FriendInteraction.isWeekend(today) && FriendInteraction.isMildSeason(today)) add("天氣不錯，要不要一起去野餐？🧺")
            if (hour in FriendInteraction.WARM_SOUP_HOURS && FriendInteraction.isWinter(today)) add("天冷了，晚餐喝碗熱湯吧 🍲")
            if (hour in FriendInteraction.TEA_BREAK_HOURS && !FriendInteraction.isWeekend(today)) add("下午了，一起泡杯茶休息一下？🍵")
            if (hour in FriendInteraction.BEDTIME_STRETCH_HOURS) add("睡前一起拉拉筋再睡吧 🧘")
            if (hour in FriendInteraction.WATER_BOTTLE_HOURS && !FriendInteraction.isWeekend(today)) add("出門記得帶水壺喔 🫗")
            if (hour in FriendInteraction.EYE_REST_HOURS && !FriendInteraction.isWeekend(today)) add("看螢幕久了，一起看看遠方休息眼睛吧 👀")
            if (hour in FriendInteraction.GROCERY_HOURS && FriendInteraction.isWeekend(today)) add("要不要一起去買菜，挑點新鮮蔬果？🛒")
            if (hour in FriendInteraction.REST_DAY_HOURS && FriendInteraction.isSunday(today)) add("週日了，今天就慢慢來、好好放鬆吧 🛋️")
            if (hour in FriendInteraction.BENTO_HOURS && FriendInteraction.isSunday(today)) add("明天要不要一起帶便當？🍱")
            if (hour in FriendInteraction.POSTURE_HOURS && !FriendInteraction.isWeekend(today)) add("記得坐正、放鬆一下肩膀喔 🪑")
            if (hour in FriendInteraction.SONG_HOURS) add("今天有聽到什麼好歌嗎？分享給我 🎵")
            if (hour in FriendInteraction.CALL_FAMILY_HOURS && FriendInteraction.isWeekend(today)) add("週末有空記得打給家人喔 📞")
            if (hour in FriendInteraction.LUNCH_NAP_HOURS && !FriendInteraction.isWeekend(today)) add("吃飽記得閉眼休息一下 😴")
            if (hour in FriendInteraction.SUNSET_HOURS) add("今天的天空你看了嗎？好美 🌇")
            if (hour in FriendInteraction.JOURNAL_HOURS) add("今天用一句話形容會是什麼？✍️")
            if (hour in FriendInteraction.FRESH_AIR_HOURS) add("早安！今天窗外天氣怎麼樣？🪟")
            if (hour in FriendInteraction.TIDY_UP_HOURS && FriendInteraction.isWeekend(today)) add("週末整理完，心情也清爽了嗎？🧹")
            if (hour in FriendInteraction.HOBBY_HOURS && FriendInteraction.isWeekend(today)) add("最近有沒有讓你開心的小興趣？🎨")
            if (hour in FriendInteraction.PLANT_CARE_HOURS && FriendInteraction.isWeekend(today)) add("你家的植物最近長得好嗎？🪴")
            if (hour in FriendInteraction.PRAISE_HOURS && !FriendInteraction.isWeekend(today)) add("今天有沒有一件小事，做得很棒？🌟")
            if (hour in FriendInteraction.READ_PAGES_HOURS && FriendInteraction.isWeekend(today)) add("最近在讀什麼書嗎？📖")
            if (hour in FriendInteraction.STARGAZE_HOURS && FriendInteraction.isWeekend(today)) add("你那邊今晚看得到月亮嗎？🌙")
            if (hour in FriendInteraction.FUNNY_HOURS && !FriendInteraction.isWeekend(today)) add("今天有什麼讓你笑出來的事嗎？😄")
            if (hour in FriendInteraction.RECIPE_HOURS && FriendInteraction.isWeekend(today)) add("最近有沒有喜歡的簡單料理？🍳")
            if (hour in FriendInteraction.THINKING_OF_YOU_HOURS && !FriendInteraction.isWeekend(today)) add("午安～今天過得還好嗎？💭")
            if (hour in FriendInteraction.SCENERY_HOURS && FriendInteraction.isWeekend(today)) add("週末有出門走走嗎？看到什麼好風景？🏞️")
            if (hour in FriendInteraction.SEND_SMILE_HOURS && !FriendInteraction.isWeekend(today)) add("早上忙不忙？給你一個微笑 🙂")
            if (hour in FriendInteraction.WEEKEND_PLAN_HOURS && java.time.LocalDate.ofEpochDay(today).dayOfWeek == java.time.DayOfWeek.FRIDAY) add("快週末了！有什麼計畫嗎？🗓️")
            if (hour in FriendInteraction.SHOW_REC_HOURS && FriendInteraction.isWeekend(today)) add("最近有在追什麼劇嗎？推薦一下 🎬")
            if (hour in FriendInteraction.LEARN_NEW_HOURS && !FriendInteraction.isWeekend(today)) add("今天有學到什麼新東西嗎？💡")
            if (hour in FriendInteraction.LOOK_FORWARD_HOURS && !FriendInteraction.isWeekend(today)) add("早安！今天有什麼期待的事嗎？🌈")
            if (hour in FriendInteraction.SHARE_PHOTO_HOURS && !FriendInteraction.isWeekend(today)) add("今天有拍到什麼好看的嗎？📸")
            if (hour in FriendInteraction.PUZZLE_HOURS && FriendInteraction.isWeekend(today)) add("來猜個謎題吧，猜不到我再公布答案 🧩")
            if (hour in FriendInteraction.DREAM_HOURS && FriendInteraction.isWeekend(today)) add("最近有什麼想做的小事嗎？說來聽聽 🌠")
            if (hour in FriendInteraction.GRATEFUL_HOURS && !FriendInteraction.isWeekend(today)) add("今天有什麼想感謝的小事嗎？🌻")
            if (hour in FriendInteraction.DREAM_PLACE_HOURS && FriendInteraction.isWeekend(today)) add("最近有想去哪裡走走嗎？🗺️")
            if (hour in FriendInteraction.COMFORT_ITEM_HOURS && !FriendInteraction.isWeekend(today)) add("最近有什麼讓你覺得療癒的小東西嗎？🧸")
            if (hour in FriendInteraction.KIND_ACT_HOURS && FriendInteraction.isWeekend(today)) add("今天想做一件什麼小小的好事呢？💝")
            if (hour in FriendInteraction.SHARE_QUOTE_HOURS && FriendInteraction.isWeekend(today)) add("最近有讀到什麼喜歡的句子嗎？🔖")
            if (hour in FriendInteraction.HOMETOWN_HOURS && FriendInteraction.isWeekend(today)) add("最近有沒有特別想念的家鄉味呢？🏡")
            if (hour in FriendInteraction.CHILDHOOD_HOURS && !FriendInteraction.isWeekend(today)) add("小時候最喜歡玩什麼呢？🪁")
            if (hour in FriendInteraction.LIFE_TIP_HOURS && !FriendInteraction.isWeekend(today)) add("最近有學到什麼好用的生活小撇步嗎？🪄")
            if (hour in FriendInteraction.SEASON_HOURS && !FriendInteraction.isWeekend(today)) add("你最喜歡哪個季節呢？🍂")
            if (hour in FriendInteraction.SMALL_WIN_HOURS && FriendInteraction.isWeekend(today)) add("這週有什麼小小的進步想分享嗎？👣")
            if (hour in FriendInteraction.ANIMAL_TALK_HOURS && !FriendInteraction.isWeekend(today)) add("你最喜歡什麼動物呢？🐨")
            if (hour in FriendInteraction.DISCOVERY_HOURS && FriendInteraction.isWeekend(today)) add("最近有什麼有趣的小發現嗎？🔍")
            if (hour in FriendInteraction.BREAKFAST_TALK_HOURS && FriendInteraction.isWeekend(today)) add("週末早上最想吃什麼早餐呢？🥐")
            if (hour in FriendInteraction.SCENT_TALK_HOURS && !FriendInteraction.isWeekend(today)) add("你最喜歡什麼香味呢？🌸")
            if (hour in FriendInteraction.COLOR_TALK_HOURS && !FriendInteraction.isWeekend(today)) add("你最喜歡什麼顏色呢？🖍️")
            if (hour in FriendInteraction.WEATHER_TALK_HOURS && FriendInteraction.isWeekend(today)) add("你最喜歡什麼樣的天氣呢？⛅")
            if (hour in FriendInteraction.BRUNCH_HOURS && FriendInteraction.isWeekend(today)) add("週末早上好，早午餐吃什麼？🥞")
            if (hour in FriendInteraction.EVENING_WALK_HOURS && !FriendInteraction.isWeekend(today)) add("吃飽了嗎？一起出去散散步吧 🌙")
            if (hour in FriendInteraction.VEGGIE_HOURS && FriendInteraction.isWeekend(today)) add("晚餐一起多吃一份青菜吧 🥦")
            if (hour in FriendInteraction.NEW_WEEK_HOURS && FriendInteraction.isMonday(today)) add("新的一週開始了，一起慢慢來 🌱")
            if (hour in FriendInteraction.WARM_UP_HOURS && FriendInteraction.isWinter(today)) add("天冷了，記得穿暖一點、喝杯溫的 🧣")
            if (hour in FriendInteraction.COOL_DOWN_HOURS && FriendInteraction.isSummer(today)) add("天氣好熱，記得多喝水、待在涼快的地方 🧊")
            if (hour in FriendInteraction.GOOD_THING_HOURS) add("今天有什麼小確幸嗎？跟我說說 🌟")
            if (hour in FriendInteraction.PHONE_DOWN_HOURS) add("今晚一起早點放下手機休息吧 📵")
            weekLine(today, hour)?.let { add(it) }
            monthLine(today)?.let { add(it) }
        }
        // 晚上才說晚安。
        val base = if (hour in 21..23 || hour in 0..3) BASE else BASE - "晚安～"
        return (front + base).distinct()
    }

    /** 自己今天說累了或有壓力（對方心情不一樣時）：可以跟好友討個打氣。 */
    fun askCheerLine(mine: Mood?, theirs: Mood?): String? = when {
        mine == theirs -> null
        mine == Mood.TIRED -> "我今天有點累，幫我打打氣 🥺"
        mine == Mood.STRESSED -> "我今天壓力有點大，陪我聊聊 🥺"
        // 自己心情很好：分享給好友（對方累了就分一點好心情給對方）。
        mine == Mood.GREAT && (theirs == Mood.TIRED || theirs == Mood.STRESSED) -> "分你一點我的好心情，打起精神 ✨"
        mine == Mood.GREAT -> "我今天心情超好，分享給你 😄"
        // 自己說好餓：問好友推薦吃什麼（只問吃什麼，不談份量）。
        mine == Mood.HUNGRY -> "我好餓，有推薦吃什麼嗎？🍽️"
        else -> null
    }

    /** 對方今天送過互動：回一句謝謝（抱抱、加油優先）。對方只是回謝就不再回謝。 */
    fun thanksLine(received: List<FriendInteraction>): String? {
        val got = received.filter { it != FriendInteraction.THANKS }
        return when {
            got.isEmpty() -> null
            FriendInteraction.BIRTHDAY in got -> "謝謝你的生日祝福 🎂"
            FriendInteraction.ANNIVERSARY in got -> "紀念日快樂！謝謝你一直陪著我 🎉"
            FriendInteraction.BIRTHDAY_SOON in got -> "謝謝你記得我的生日 🎁"
            got.any { it in HOLIDAY_WISHES } ->
                got.first { it in HOLIDAY_WISHES }
                    .let { "也祝你${it.label}！" }
            FriendInteraction.YEAR_THANKS in got -> "也謝謝你這一年的陪伴 🙏"
            FriendInteraction.WEEK_THANKS in got -> "也謝謝你這週的陪伴 💛"
            FriendInteraction.HELLO in got -> "好久不見！最近都好嗎 😊"
            FriendInteraction.BADGE_CHEER in got -> "謝謝你的恭喜，好開心 🏅"
            FriendInteraction.QUEST_CLAP in got -> "謝謝你的拍拍手，明天也一起完成 👏"
            FriendInteraction.HIGH_FIVE in got -> "耶，擊掌 🙌 一起繼續加油"
            FriendInteraction.HUG in got -> "謝謝你的抱抱，好多了 🤗"
            got.any { it in CHEERS } -> "謝謝你的加油，我會努力的 💪"
            got.any { it == FriendInteraction.MEAL_LIKE || it == FriendInteraction.ANSWER_LIKE } -> "謝謝你的讚 😊"
            FriendInteraction.ASK_ANSWER in got -> "收到！我也去回答今日一問 💭"
            FriendInteraction.EAT_WELL in got -> "收到！我去好好吃一餐 🍙"
            FriendInteraction.HAPPY_TOO in got -> "有你一起開心，心情更好了 😄"
            FriendInteraction.MORNING in got -> "收到，早餐會好好吃 ☀️"
            FriendInteraction.GOODNIGHT in got -> "謝謝你，你也早點休息，晚安 🌙"
            FriendInteraction.RECOMMEND in got -> "謝謝推薦，下次吃吃看 😋"
            FriendInteraction.SNACK in got -> "謝謝你的點心，夥伴好開心 🍪"
            FriendInteraction.LUNCH in got || FriendInteraction.DINNER in got -> "好呀，一起好好吃 🍽️"
            FriendInteraction.WATER in got -> "收到，馬上去喝杯水 💧"
            FriendInteraction.WEEKEND_WALK in got -> "好呀，一起出去走走 🚶"
            FriendInteraction.STRETCH in got -> "好，我也起來伸展一下 🙆"
            FriendInteraction.HAPPY_WEEKEND in got -> "謝謝，你也週末愉快 🎉"
            FriendInteraction.FRUIT in got -> "好呀，我也去吃點水果 🍎"
            FriendInteraction.VEGGIE in got -> "好呀，晚餐我多夾一份青菜 🥦"
            FriendInteraction.EVENING_WALK in got -> "好呀，我也出去走走 🌙"
            FriendInteraction.BRUNCH in got -> "好呀，我也去好好吃一頓 🥞"
            FriendInteraction.MEAL_PREP in got -> "好呀，我下週想帶便當 🍱"
            FriendInteraction.SLOW_EAT in got -> "好，我會慢慢吃 🐢"
            FriendInteraction.COOK in got -> "好呀，煮好拍給你看 🍳"
            FriendInteraction.STAIRS in got -> "好，我去走一段樓梯 🪜"
            FriendInteraction.TRY_NEW in got -> "好呀，試了跟你說好不好吃 🥗"
            FriendInteraction.PICNIC in got -> "好呀，我帶水果 🧺"
            FriendInteraction.WARM_SOUP in got -> "好，今晚喝碗熱湯 🍲"
            FriendInteraction.TEA_BREAK in got -> "好呀，泡杯茶休息一下 🍵"
            FriendInteraction.BEDTIME_STRETCH in got -> "好，拉完筋就睡 🧘"
            FriendInteraction.WATER_BOTTLE in got -> "帶了！今天一起多喝水 🫗"
            FriendInteraction.EYE_REST in got -> "好，看一下遠方休息眼睛 👀"
            FriendInteraction.GROCERY in got -> "好啊，買點新鮮蔬果回來 🛒"
            FriendInteraction.REST_DAY in got -> "謝謝，今天就慢慢來 🛋️"
            FriendInteraction.BENTO in got -> "好啊，明天中午一起吃便當 🍱"
            FriendInteraction.POSTURE in got -> "謝謝提醒，肩膀放鬆了 🪑"
            FriendInteraction.SONG in got -> "好啊，我想想今天聽了什麼 🎵"
            FriendInteraction.CALL_FAMILY in got -> "謝謝提醒，等等就打給家人 📞"
            FriendInteraction.LUNCH_NAP in got -> "好，午休一下再繼續 😴"
            FriendInteraction.SUNSET in got -> "剛剛看了，今天的天空好美 🌇"
            FriendInteraction.JOURNAL in got -> "好，我寫一句今天的心情 ✍️"
            FriendInteraction.FRESH_AIR in got -> "窗戶打開了，空氣好舒服 🪟"
            FriendInteraction.TIDY_UP in got -> "好，我也整理 10 分鐘 🧹"
            FriendInteraction.HOBBY in got -> "好主意，我去做點喜歡的事 🎨"
            FriendInteraction.PLANT_CARE in got -> "澆好水了，葉子綠油油 🪴"
            FriendInteraction.PRAISE in got -> "被你誇到心情變好了，謝謝 🌟"
            FriendInteraction.READ_PAGES in got -> "讀了幾頁，心靜下來了 📖"
            FriendInteraction.STARGAZE in got -> "抬頭看了一下，今晚的天空好美 🌙"
            FriendInteraction.FUNNY in got -> "笑出來了，謝謝你的好笑小事 😄"
            FriendInteraction.RECIPE in got -> "收到食譜了，改天來試試看 🍳"
            FriendInteraction.THINKING_OF_YOU in got -> "被想到好開心，我也想到你 💭"
            FriendInteraction.SEND_SMILE in got -> "收到微笑了，也回你一個 🙂"
            FriendInteraction.PUZZLE in got -> "收到謎題了，我想想 🧩"
            FriendInteraction.WEATHER_TALK in got -> "謝謝你跟我聊天氣，聽了心情好好 ⛅"
            FriendInteraction.COLOR_TALK in got -> "謝謝你跟我聊顏色，感覺心情也變亮了 🖍️"
            FriendInteraction.SCENT_TALK in got -> "謝謝你跟我聊香味，好像也聞到了 🌸"
            FriendInteraction.BREAKFAST_TALK in got -> "謝謝你跟我聊早餐，聽了好幸福 🥐"
            FriendInteraction.DISCOVERY in got -> "謝謝你分享小發現，好有趣 🔍"
            FriendInteraction.ANIMAL_TALK in got -> "謝謝你跟我聊動物，好療癒 🐨"
            FriendInteraction.SMALL_WIN in got -> "謝謝你分享小進步，真的很棒 👣"
            FriendInteraction.SEASON in got -> "謝謝你跟我聊季節，好有畫面 🍂"
            FriendInteraction.LIFE_TIP in got -> "謝謝你的小撇步，學到了 🪄"
            FriendInteraction.CHILDHOOD in got -> "謝謝你跟我聊小時候，好可愛的回憶 🪁"
            FriendInteraction.HOMETOWN in got -> "謝謝你跟我聊家鄉味，聽了好溫暖 🏡"
            FriendInteraction.SHARE_QUOTE in got -> "收到了，這句話真好 🔖"
            FriendInteraction.KIND_ACT in got -> "收到了，今天也一起做點好事 💝"
            FriendInteraction.COMFORT_ITEM in got -> "收到了，看了也覺得好療癒 🧸"
            FriendInteraction.DREAM_PLACE in got -> "收到了，希望你很快就能去 🗺️"
            FriendInteraction.GRATEFUL in got -> "收到了，謝謝你跟我分享 🌻"
            FriendInteraction.DREAM in got -> "收到了，你的小夢想一定可以實現 🌠"
            FriendInteraction.SHARE_PHOTO in got -> "收到照片了，謝謝分享 📸"
            FriendInteraction.LOOK_FORWARD in got -> "收到你的期待了，祝你今天順順的 🌈"
            FriendInteraction.LEARN_NEW in got -> "收到學習邀請了，一起加油 💡"
            FriendInteraction.SHOW_REC in got -> "收到推薦了，有空來看看 🎬"
            FriendInteraction.WEEKEND_PLAN in got -> "週末計畫聽起來不錯，玩得開心 🗓️"
            FriendInteraction.SCENERY in got -> "風景好美，謝謝你分享 🏞️"
            FriendInteraction.WARM_UP in got -> "謝謝提醒，我有穿暖，你也是喔 🧣"
            FriendInteraction.COOL_DOWN in got -> "謝謝提醒，我有喝水，你也別中暑喔 🧊"
            FriendInteraction.GOOD_THING in got -> "今天的小確幸，就是收到你的訊息 🌟"
            FriendInteraction.SUNSHINE in got -> "好，我也出去曬曬太陽 🌤️"
            FriendInteraction.GOOD_LUCK in got -> "謝謝，你今天也一切順利 🍀"
            FriendInteraction.WELL_DONE in got -> "謝謝，你也辛苦了，好好休息 🍵"
            FriendInteraction.NEW_WEEK in got -> "謝謝，這週我們一起慢慢來 🌱"
            FriendInteraction.PHONE_DOWN in got -> "好，我也準備放下手機了，晚安 📵"
            FriendInteraction.BREATHE in got -> "謝謝你，深呼吸之後好多了 🍃"
            FriendInteraction.GOOD_MORNING in got -> "早安 ☀️ 今天也一起加油"
            FriendInteraction.WATER_CHEERS in got -> "乾杯 🥤 明天也一起喝夠水"
            FriendInteraction.SAME_MEAL in got -> "真的好有默契 😆"
            FriendInteraction.POKE in got -> "收到，現在就去記錄 ✍️"
            FriendInteraction.VISIT in got -> "謝謝你帶夥伴來玩 🐾 下次換我去找你"
            else -> "謝謝你今天的關心 😊"
        }
    }

    private val CHEERS = setOf(
        FriendInteraction.CHEER, FriendInteraction.GOAL_CHEER, FriendInteraction.CHALLENGE_CHEER,
        FriendInteraction.QUOTE, FriendInteraction.ALMOST,
    )

    /** 兩個人今天心情一樣：說出來（累或有壓力時互相打氣）。 */
    fun sameMoodLine(mine: Mood?, theirs: Mood?): String? {
        if (mine == null || mine != theirs) return null
        return when (mine) {
            Mood.TIRED, Mood.STRESSED -> "我今天也${mine.label}，一起撐過去 💪"
            else -> "我今天也${mine.label} ${mine.emoji}，好巧！"
        }
    }

    /** 對方今天回答了每日一問：一樣就說一樣，不一樣就接一句（太長的回答截短）。 */
    fun answerLine(friendAnswer: String, myAnswer: String?): String =
        if (FriendFeed.sameAnswer(friendAnswer, myAnswer)) {
            "我們今天的回答一樣耶 😆"
        } else {
            val short = friendAnswer.trim().let { if (it.length > 12) it.take(12) + "…" else it }
            "看到你回答「$short」，好有趣！"
        }

    /** 和這位好友一起在進行中的挑戰：今天全員完成就慶祝，對方完成了就謝謝，否則互相打氣。 */
    fun challengeLine(challenges: List<Challenge>, friendUid: String, today: Long): String? {
        val shared = challenges.filter { c -> c.isActive(today) && c.members.any { it.uid == friendUid } }
        if (shared.isEmpty()) {
            // 剛一起走完挑戰（3 天內）：謝謝對方，約下次。
            val justDone = challenges.any { c ->
                c.isFinished(today) && today - c.endDay <= 3 && c.members.any { it.uid == friendUid }
            }
            return if (justDone) "這次挑戰辛苦了，下次再一起 💪" else null
        }
        return when {
            shared.any { it.everyoneDone(today) } -> "今天挑戰大家都完成了 🙌"
            shared.any { c -> c.members.any { it.uid == friendUid && today in it.doneDays } } -> "看到你挑戰打勾了，我也要跟上 💪"
            else -> "挑戰今天也一起加油 💪"
        }
    }

    /** 週五傍晚說辛苦了、週末白天說週末愉快。1970-01-01 是星期四。 */
    fun weekLine(today: Long, hour: Int): String? = when (Math.floorMod(today + 3, 7L).toInt()) {
        4 -> if (hour in 17..23) "這週辛苦了 🙌" else null
        5, 6 -> if (hour in 9..20) "週末愉快，好好休息 🌿" else null
        else -> null
    }

    /** 每月 1 號、1 月 1 號、平安夜、聖誕節、跨年夜的一句話。 */
    private val HOLIDAY_WISHES = setOf(
        FriendInteraction.XMAS, FriendInteraction.NEW_YEAR, FriendInteraction.LUNAR_NEW_YEAR,
        FriendInteraction.LANTERN, FriendInteraction.DRAGON_BOAT, FriendInteraction.MID_AUTUMN,
        FriendInteraction.WINTER_SOLSTICE, FriendInteraction.CHILDREN_DAY, FriendInteraction.EARTH_DAY, FriendInteraction.WATER_DAY, FriendInteraction.HEALTH_DAY, FriendInteraction.TEACHERS_DAY, FriendInteraction.FRIENDSHIP_DAY, FriendInteraction.FOOD_DAY, FriendInteraction.HEART_DAY, FriendInteraction.KINDNESS_DAY, FriendInteraction.HAPPINESS_DAY, FriendInteraction.SMILE_DAY, FriendInteraction.YOGA_DAY, FriendInteraction.SIGHT_DAY, FriendInteraction.SLEEP_DAY, FriendInteraction.LAUGHTER_DAY, FriendInteraction.BIKE_DAY, FriendInteraction.ENVIRONMENT_DAY, FriendInteraction.OCEAN_DAY, FriendInteraction.BOOK_DAY, FriendInteraction.DIABETES_DAY, FriendInteraction.MENTAL_HEALTH_DAY, FriendInteraction.HELLO_DAY, FriendInteraction.GRATITUDE_DAY, FriendInteraction.ANIMAL_DAY, FriendInteraction.FAMILY_DAY, FriendInteraction.VOLUNTEER_DAY, FriendInteraction.TEA_DAY, FriendInteraction.VEG_DAY, FriendInteraction.HUG_DAY, FriendInteraction.BAG_FREE_DAY, FriendInteraction.BEE_DAY, FriendInteraction.DANCE_DAY, FriendInteraction.PICNIC_DAY, FriendInteraction.FATHERS_DAY, FriendInteraction.MOTHERS_DAY, FriendInteraction.PHOTO_DAY, FriendInteraction.EMOJI_DAY, FriendInteraction.WILDLIFE_DAY, FriendInteraction.NATURE_DAY, FriendInteraction.WOMENS_DAY, FriendInteraction.MILK_DAY, FriendInteraction.YOUTH_DAY, FriendInteraction.MOUNTAIN_DAY, FriendInteraction.PENGUIN_DAY, FriendInteraction.DOG_DAY, FriendInteraction.POLAR_BEAR_DAY, FriendInteraction.THEATRE_DAY, FriendInteraction.SPACE_DAY, FriendInteraction.TURTLE_DAY, FriendInteraction.JAZZ_DAY, FriendInteraction.CAT_DAY, FriendInteraction.WEATHER_DAY, FriendInteraction.SLOTH_DAY, FriendInteraction.LITERACY_DAY, FriendInteraction.CHESS_DAY, FriendInteraction.SCIENCE_DAY, FriendInteraction.ART_DAY, FriendInteraction.TREE_DAY, FriendInteraction.MATH_DAY, FriendInteraction.CHARITY_DAY, FriendInteraction.TOLERANCE_DAY, FriendInteraction.LION_DAY, FriendInteraction.GORILLA_DAY, FriendInteraction.JELLYFISH_DAY, FriendInteraction.OWL_DAY, FriendInteraction.WIND_DAY,
    )

    fun monthLine(today: Long): String? {
        val date = java.time.LocalDate.ofEpochDay(today)
        return when {
            date.monthValue == 12 && date.dayOfMonth == 24 -> "平安夜快樂 🌟"
            date.monthValue == 12 && date.dayOfMonth == 25 -> "聖誕快樂 🎄"
            date.monthValue == 12 && date.dayOfMonth == 31 -> "今年辛苦了，明年也一起加油 🎆"
            date.monthValue == 12 && date.dayOfMonth in 26..30 -> "謝謝你今年的陪伴 🙏"
            FriendInteraction.holidayOn(today) == null && FriendInteraction.holidayOn(today + 1) != null ->
                FriendInteraction.holidayOn(today + 1)!!.let { "提前祝你${it.label} ${FriendInteraction.holidayEmoji(today + 1) ?: ""}".trim() }
            FriendInteraction.isLunarNewYear(today) -> "新春快樂，過年也別忘了好好吃飯 🧧"
            FriendInteraction.holidayOn(today) == FriendInteraction.LANTERN -> "元宵快樂，今年也一起慢慢來 🏮"
            FriendInteraction.holidayOn(today) == FriendInteraction.DRAGON_BOAT -> "端午安康 🐉"
            FriendInteraction.holidayOn(today) == FriendInteraction.MID_AUTUMN -> "中秋快樂，今晚一起看月亮 🌕"
            FriendInteraction.holidayOn(today) == FriendInteraction.WINTER_SOLSTICE -> "冬至快樂，今天吃湯圓了嗎 🥣"
            FriendInteraction.holidayOn(today) == FriendInteraction.CHILDREN_DAY -> "兒童節快樂，今天也要開開心心的 🎈"
            FriendInteraction.holidayOn(today) == FriendInteraction.EARTH_DAY -> "地球日快樂，今天記得帶環保杯 🌍"
            FriendInteraction.holidayOn(today) == FriendInteraction.WATER_DAY -> "今天是世界水資源日，你喝水了嗎 💧"
            FriendInteraction.holidayOn(today) == FriendInteraction.TEACHERS_DAY -> "教師節快樂，謝謝你常常分享好方法 📚"
            FriendInteraction.holidayOn(today) == FriendInteraction.FRIENDSHIP_DAY -> "友誼日快樂，有你一起記錄真好 🤝"
            FriendInteraction.holidayOn(today) == FriendInteraction.FOOD_DAY -> "今天世界糧食日，一起好好吃每一餐 🌾"
            FriendInteraction.holidayOn(today) == FriendInteraction.HEART_DAY -> "今天世界心臟日，一起出去走走吧 ❤️"
            FriendInteraction.holidayOn(today) == FriendInteraction.KINDNESS_DAY -> "今天世界善待日，也對自己好一點 🌼"
            FriendInteraction.holidayOn(today) == FriendInteraction.HAPPINESS_DAY -> "今天國際幸福日，你今天開心的事是什麼？😊"
            FriendInteraction.holidayOn(today) == FriendInteraction.SMILE_DAY -> "今天世界微笑日，送你一個微笑 🙂"
            FriendInteraction.holidayOn(today) == FriendInteraction.YOGA_DAY -> "今天國際瑜伽日，一起伸展一下吧 🧘‍♀️"
            FriendInteraction.holidayOn(today) == FriendInteraction.SIGHT_DAY -> "今天世界視覺日，記得讓眼睛休息一下 👓"
            FriendInteraction.holidayOn(today) == FriendInteraction.SLEEP_DAY -> "今天世界睡眠日，今晚一起早點睡吧 💤"
            FriendInteraction.holidayOn(today) == FriendInteraction.LAUGHTER_DAY -> "今天世界大笑日，分享一件讓你笑出來的事吧 😆"
            FriendInteraction.holidayOn(today) == FriendInteraction.BIKE_DAY -> "今天世界自行車日，找個時間一起騎騎車吧 🚲"
            FriendInteraction.holidayOn(today) == FriendInteraction.ENVIRONMENT_DAY -> "今天世界環境日，記得帶環保杯喔 🌱"
            FriendInteraction.holidayOn(today) == FriendInteraction.OCEAN_DAY -> "今天世界海洋日，喝飲料一起不用吸管吧 🌊"
            FriendInteraction.holidayOn(today) == FriendInteraction.BOOK_DAY -> "今天世界閱讀日，睡前一起看幾頁書吧 📖"
            FriendInteraction.holidayOn(today) == FriendInteraction.DIABETES_DAY -> "今天世界糖尿病日，一起多喝白開水吧 💙"
            FriendInteraction.holidayOn(today) == FriendInteraction.MENTAL_HEALTH_DAY -> "今天世界心理健康日，最近還好嗎？想聊隨時找我 🫶"
            FriendInteraction.holidayOn(today) == FriendInteraction.HELLO_DAY -> "今天世界問候日，哈囉！最近過得好嗎 👋"
            FriendInteraction.holidayOn(today) == FriendInteraction.GRATITUDE_DAY -> "今天世界感恩日，謝謝你一直在 🙏"
            FriendInteraction.holidayOn(today) == FriendInteraction.ANIMAL_DAY -> "今天世界動物日，你的夥伴今天好嗎 🐾"
            FriendInteraction.holidayOn(today) == FriendInteraction.FAMILY_DAY -> "今天國際家庭日，記得跟家人說聲愛你 🏡"
            FriendInteraction.holidayOn(today) == FriendInteraction.VOLUNTEER_DAY -> "今天國際志工日，謝謝你常常幫我 🤲"
            FriendInteraction.holidayOn(today) == FriendInteraction.TEA_DAY -> "今天國際茶日，你喜歡喝什麼茶？🍵"
            FriendInteraction.holidayOn(today) == FriendInteraction.VEG_DAY -> "今天世界蔬食日，你今天吃了什麼菜？🥦"
            FriendInteraction.holidayOn(today) == FriendInteraction.HUG_DAY -> "今天國際擁抱日，隔著螢幕抱抱你 🫂"
            FriendInteraction.holidayOn(today) == FriendInteraction.BAG_FREE_DAY -> "今天國際無塑袋日，你帶環保袋了嗎？🛍️"
            FriendInteraction.holidayOn(today) == FriendInteraction.BEE_DAY -> "今天世界蜜蜂日，吃了什麼水果嗎？🐝"
            FriendInteraction.holidayOn(today) == FriendInteraction.DANCE_DAY -> "今天國際舞蹈日，最近有聽到想跳舞的歌嗎？💃"
            FriendInteraction.holidayOn(today) == FriendInteraction.PICNIC_DAY -> "今天國際野餐日，想去哪裡坐坐？🧺"
            FriendInteraction.holidayOn(today) == FriendInteraction.FATHERS_DAY -> "今天父親節，有跟家人聊聊天嗎？👔"
            FriendInteraction.holidayOn(today) == FriendInteraction.MOTHERS_DAY -> "今天母親節，有跟家人聊聊天嗎？💐"
            FriendInteraction.holidayOn(today) == FriendInteraction.PHOTO_DAY -> "今天世界攝影日，有拍到什麼好看的嗎？📷"
            FriendInteraction.holidayOn(today) == FriendInteraction.EMOJI_DAY -> "今天世界表情符號日，用一個表情說說你的心情？😀"
            FriendInteraction.holidayOn(today) == FriendInteraction.WILDLIFE_DAY -> "今天世界野生動植物日，路上有看到可愛的小動物嗎？🦒"
            FriendInteraction.holidayOn(today) == FriendInteraction.NATURE_DAY -> "今天世界自然保育日，附近有喜歡的公園或綠地嗎？🌳"
            FriendInteraction.holidayOn(today) == FriendInteraction.WOMENS_DAY -> "婦女節快樂！今天也記得對自己好一點 🌷"
            FriendInteraction.holidayOn(today) == FriendInteraction.MILK_DAY -> "今天世界牛奶日，你喜歡牛奶還是豆漿？🥛"
            FriendInteraction.holidayOn(today) == FriendInteraction.YOUTH_DAY -> "今天國際青年日，最近有什麼想嘗試的新事情嗎？✨"
            FriendInteraction.holidayOn(today) == FriendInteraction.MOUNTAIN_DAY -> "今天國際山岳日，你有喜歡的步道嗎？⛰️"
            FriendInteraction.holidayOn(today) == FriendInteraction.PENGUIN_DAY -> "今天世界企鵝日，你覺得企鵝哪裡最可愛？🐧"
            FriendInteraction.holidayOn(today) == FriendInteraction.DOG_DAY -> "今天國際狗狗日，你喜歡什麼樣的狗狗？🐶"
            FriendInteraction.holidayOn(today) == FriendInteraction.POLAR_BEAR_DAY -> "今天國際北極熊日，最近天氣還冷嗎？🐻‍❄️"
            FriendInteraction.holidayOn(today) == FriendInteraction.THEATRE_DAY -> "今天世界戲劇日，你最近有看什麼表演嗎？🎭"
            FriendInteraction.holidayOn(today) == FriendInteraction.SPACE_DAY -> "今天國際太空日，你想去太空看看嗎？🚀"
            FriendInteraction.holidayOn(today) == FriendInteraction.TURTLE_DAY -> "今天世界海龜日，你今天有慢慢來嗎？🐢"
            FriendInteraction.holidayOn(today) == FriendInteraction.JAZZ_DAY -> "今天國際爵士樂日，最近有在聽什麼音樂嗎？🎷"
            FriendInteraction.holidayOn(today) == FriendInteraction.CAT_DAY -> "今天國際貓咪日，你喜歡貓咪嗎？🐱"
            FriendInteraction.holidayOn(today) == FriendInteraction.WEATHER_DAY -> "今天世界氣象日，你那邊天氣怎麼樣？🌦️"
            FriendInteraction.holidayOn(today) == FriendInteraction.SLOTH_DAY -> "今天國際樹懶日，今天有好好休息嗎？🦥"
            FriendInteraction.holidayOn(today) == FriendInteraction.LITERACY_DAY -> "今天國際識字日，最近有寫下什麼話嗎？✏️"
            FriendInteraction.holidayOn(today) == FriendInteraction.CHESS_DAY -> "今天國際象棋日，你喜歡玩什麼桌遊呢？♟️"
            FriendInteraction.holidayOn(today) == FriendInteraction.SCIENCE_DAY -> "今天世界科學日，最近有發現什麼有趣的事嗎？🔬"
            FriendInteraction.holidayOn(today) == FriendInteraction.ART_DAY -> "今天世界藝術日，最近有看到喜歡的作品嗎？🖼️"
            FriendInteraction.holidayOn(today) == FriendInteraction.TREE_DAY -> "今天植樹節，身邊有喜歡的植物嗎？🌲"
            FriendInteraction.holidayOn(today) == FriendInteraction.MATH_DAY -> "今天國際數學日，來玩個小謎題嗎？🔢"
            FriendInteraction.holidayOn(today) == FriendInteraction.CHARITY_DAY -> "今天國際慈善日，最近有被誰溫暖到嗎？🕊️"
            FriendInteraction.holidayOn(today) == FriendInteraction.TOLERANCE_DAY -> "今天國際包容日，也對自己溫柔一點吧 🧡"
            FriendInteraction.holidayOn(today) == FriendInteraction.LION_DAY -> "今天世界獅子日，最近有什麼勇敢的小事嗎？🦁"
            FriendInteraction.holidayOn(today) == FriendInteraction.GORILLA_DAY -> "今天世界大猩猩日，給自己一個大大的擁抱吧 🦍"
            FriendInteraction.holidayOn(today) == FriendInteraction.JELLYFISH_DAY -> "今天世界水母日，一起放鬆一下肩膀吧 🪼"
            FriendInteraction.holidayOn(today) == FriendInteraction.OWL_DAY -> "今天國際貓頭鷹日，今晚一起早點睡吧 🦉"
            FriendInteraction.holidayOn(today) == FriendInteraction.WIND_DAY -> "今天世界風日，要不要一起出去吹吹風 🌬️"
            FriendInteraction.holidayOn(today) == FriendInteraction.HEALTH_DAY -> "今天是世界衛生日，記得好好吃飯、早點休息 💚"
            date.dayOfMonth != 1 -> null
            date.monthValue == 1 -> "新年快樂！今年也一起慢慢來 🎊"
            else -> "新的一個月，一起加油 ✨"
        }
    }

    /** 明天是好友紀念日時的一句話；tomorrowDays 是明天成為好友第幾天。 */
    fun anniversaryEveLine(tomorrowDays: Int?): String? {
        if (!FriendDays.isAnniversary(tomorrowDays)) return null
        val d = tomorrowDays!!
        return if ((d - 1) % 365 == 0) "明天我們就認識滿 ${(d - 1) / 365} 年了耶 🎈" else "明天就是我們成為好友第 $d 天了耶 🎈"
    }

    /** 好友紀念日當天的一句話。 */
    fun anniversaryLine(days: Int?): String? {
        if (!FriendDays.isAnniversary(days)) return null
        val d = days!!
        return if ((d - 1) % 365 == 0) "成為好友滿 ${(d - 1) / 365} 年，謝謝你一直都在 🎉" else "成為好友第 $d 天快樂 🎉"
    }
}
