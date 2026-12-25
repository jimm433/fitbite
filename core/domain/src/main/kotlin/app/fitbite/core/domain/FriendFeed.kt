package app.fitbite.core.domain

/**
 * 好友今天的動態：從好友狀態整理成一則則短句（不含任何數字型的飲食資料）。
 */
object FriendFeed {
    /** 今天互相揪了同一種好習慣。 */
    fun habitTogetherLine(type: FriendInteraction): String = "$HABIT_TOGETHER_PREFIX${type.label}」，一起做好習慣 🌱"

    const val HABIT_TOGETHER_PREFIX = "今天你們互相揪了「"

    /** 收到的互動旁要不要多一顆「聊聊」：邀你分享好事、或好久不見來打招呼時，直接到聊天說說。 */
    fun opensChat(type: FriendInteraction): Boolean =
        type == FriendInteraction.GOOD_THING || type == FriendInteraction.HELLO || type == FriendInteraction.SONG


    /** 幾天沒記錄才提一句；太久（可能已經不用了）就不再提。 */
    const val MISSING_DAYS = 3L
    const val MISSING_MAX_DAYS = 14L
    val MUTUAL_MILESTONES = setOf(7, 14, 30)

    data class Item(val uid: String, val name: String, val mascot: String, val text: String, val highlight: Boolean = false)

    /** [duoStreaks]：和每位好友一起記錄的連續天數（uid → 天數），到里程碑那天會置頂一則。 */
    /** [myMood]：自己今天的心情，好友心情一樣時會多一句「跟你一樣」。 */
    fun today(
        friends: List<FriendStatus>,
        today: Long,
        duoStreaks: Map<String, Int> = emptyMap(),
        myMood: Mood? = null,
        myAnswer: String? = null,
        myWaterDone: Boolean = false,
        interactionStreaks: Map<String, Int> = emptyMap(),
        lastInteractions: Map<String, Long?> = emptyMap(),
        iLoggedToday: Boolean = true,
        welcomedBack: Set<String> = emptySet(),
        myWeekGoal: WeekGoal? = null,
        challenges: List<Challenge> = emptyList(),
        hugged: Set<String>? = null,
        /** 今天已提醒過「好好吃一餐」的好友；null 時不提醒。 */
        ateWellSent: Set<String>? = null,
        /** 今天已送過「一起開心」的好友；null 時不提醒。 */
        happySent: Set<String>? = null,
        myMeals: List<String> = emptyList(),
        /** 今天我還沒關心過的好友，你們連續互相關心了幾天。 */
        mutualStreaksToKeep: Map<String, Int> = emptyMap(),
        /** 今天也互相關心了的好友，連續幾天（到 7、14、30 天時置頂一則）。 */
        mutualStreaksToday: Map<String, Int> = emptyMap(),
        /** 今天祝我週末愉快、我還沒回祝的好友。 */
        weekendWishesToReturn: Set<String> = emptySet(),
        /** 今天揪我動一動、我還沒回應的好友。 */
        stretchesToAnswer: Set<String> = emptySet(),
        /** 今天揪我吃飯、散步，或跟我說早安晚安、我還沒回應的好友（uid → 哪一種）。 */
        invitesToAnswer: Map<String, FriendInteraction> = emptyMap(),
        /** 今天跟我互相揪了同一種好習慣的好友（uid → 哪一種）。 */
        habitsTogether: Map<String, FriendInteraction> = emptyMap(),
    ): List<Item> = buildList {
        // 生日不算進度，暫停分享時也照樣提醒。
        friends.filter { Birthday.isToday(it.birthday, today) }.forEach { f ->
            add(Item(f.uid, f.name, f.mascot, "今天生日 🎂 去說聲生日快樂吧", highlight = true))
        }
        // 生日前 1～3 天提一句，好讓大家準備祝福。
        friends.forEach { f ->
            when (Birthday.daysUntil(f.birthday, today)) {
                1 -> add(Item(f.uid, f.name, f.mascot, "明天生日 🎂 記得送上祝福"))
                2, 3 -> add(Item(f.uid, f.name, f.mascot, "再 ${Birthday.daysUntil(f.birthday, today)} 天就是生日了 🎂"))
                else -> Unit
            }
        }
        friends.filterNot { it.paused }.forEach { f ->
            duoStreaks[f.uid]?.takeIf { DuoStreak.isMilestone(it) }?.let {
                add(Item(f.uid, f.name, f.mascot, "你們一起記錄 $it 天了 🤝", highlight = true))
            }
            // 好友今天記了、自己還沒：記一下就能延續一起記錄的天數（只看有沒有記，不看吃多少）。
            if (!iLoggedToday && f.loggedOn(today)) {
                duoStreaks[f.uid]?.takeIf { it >= 3 }?.let {
                    add(Item(f.uid, f.name, f.mascot, "今天記錄了，你也記一下，你們就一起記錄 ${it + 1} 天了 🔥"))
                }
            }
            FriendSquad.milestoneOf(f, today)?.let { add(Item(f.uid, f.name, f.mascot, "連續記錄 $it 天了 🎉", highlight = true)) }
            // 隔了幾天又回來記錄：不提空了幾天，只歡迎回來。
            if (f.uid in welcomedBack && f.loggedOn(today)) {
                add(Item(f.uid, f.name, f.mascot, "回來記錄了，歡迎回來 👋", highlight = true))
            }
            // 好一陣子沒互動的好友今天有記錄：正好打聲招呼。
            if (f.loggedOn(today) && InteractionStreak.wantsHello(lastInteractions[f.uid], today)) {
                add(Item(f.uid, f.name, f.mascot, "今天有記錄，你們好一陣子沒互動了，打聲招呼吧 👋"))
            }
            // 連續互相關心中、今天還沒關心對方：溫和提一句，不催。
            mutualStreaksToday[f.uid]?.takeIf { it in MUTUAL_MILESTONES }?.let {
                add(Item(f.uid, f.name, f.mascot, "你們連續互相關心 $it 天了 💞", highlight = true))
            }
            invitesToAnswer[f.uid]?.let { inviteLine(it) }?.let { add(Item(f.uid, f.name, f.mascot, it)) }
            habitsTogether[f.uid]?.let { add(Item(f.uid, f.name, f.mascot, habitTogetherLine(it))) }
            if (f.uid in stretchesToAnswer) {
                add(Item(f.uid, f.name, f.mascot, "揪你起來動一動 🙆 回一聲好吧"))
            }
            if (f.uid in weekendWishesToReturn) {
                add(Item(f.uid, f.name, f.mascot, "祝你週末愉快 🎉 也回祝一聲吧"))
            }
            mutualStreaksToKeep[f.uid]?.takeIf { it >= 2 }?.let {
                add(Item(f.uid, f.name, f.mascot, "你們已經連續 $it 天互相關心，今天也關心一下吧 💞"))
            }
            interactionStreaks[f.uid]?.takeIf { it >= 7 && DuoStreak.isMilestone(it) }?.let {
                add(Item(f.uid, f.name, f.mascot, "你們連續互動 $it 天了 ✨", highlight = true))
            }
            val days = FriendDays.daysTogether(f.friendSinceDay, today)
            if (days == 1) add(Item(f.uid, f.name, f.mascot, "今天成為好友了，打聲招呼吧 👋", highlight = true))
            // 明天是好友紀念日：先提一句，好讓你準備。
            if (days != null && FriendDays.isAnniversary(days + 1)) {
                val next = days + 1
                val text = if ((next - 1) % 365 == 0) "明天就是你們成為好友滿 ${(next - 1) / 365} 年 🎈" else "明天就是你們成為好友第 $next 天 🎈"
                add(Item(f.uid, f.name, f.mascot, text))
            }
            if (FriendDays.isAnniversary(days)) {
                FriendDays.label(days)?.let { add(Item(f.uid, f.name, f.mascot, it, highlight = true)) }
            }
            f.badgeOn(today)?.let { add(Item(f.uid, f.name, f.mascot, "解鎖了徽章「$it」🏅", highlight = true)) }
            if (f.questsDoneOn(today)) add(Item(f.uid, f.name, f.mascot, "今天的小任務都完成了 ✅ 幫對方拍拍手吧"))
            f.answerOn(today)?.let {
                val same = sameAnswer(it, myAnswer)
                add(Item(f.uid, f.name, f.mascot, "回答今日一問：$it" + if (same) "（跟你一樣！）" else "", highlight = same))
            }
            val meals = f.mealsOn(today)
            if (meals.isNotEmpty()) {
                // 跟自己今天分享的餐點有一樣的：特別標出來。
                val common = MealShare.commonLine(MealShare.common(myMeals, meals))
                if (common != null) add(Item(f.uid, f.name, f.mascot, "$common 🍽️", highlight = true))
                else add(Item(f.uid, f.name, f.mascot, MealShare.summary(meals)))
            }
            // 今天剛設定這週的小目標：提一句，好讓大家幫忙加油。
            val goal = f.weekGoalOn(today)
            if (goal != null && goal == myWeekGoal) {
                // 跟自己這週的小目標一樣：整週都提一句，一起互相打氣。
                add(Item(f.uid, f.name, f.mascot, "這週的小目標跟你一樣：${goal.text}，一起加油 🤝", highlight = true))
            } else if (goal != null && f.weekGoalDay == today) {
                add(Item(f.uid, f.name, f.mascot, "這週的小目標：${goal.text}，幫忙加油吧 🌱"))
            }
            // 一起進行中的挑戰今天打勾了：只說有沒有完成，不提數字。
            challenges.firstOrNull { c ->
                c.isActive(today) && c.members.any { it.uid == f.uid && today in it.doneDays }
            }?.let { c ->
                val all = c.everyoneDone(today)
                add(Item(f.uid, f.name, f.mascot, if (all) "挑戰打勾了，今天大家都到齊 🙌" else "挑戰今天打勾了 ✅", highlight = all))
            }
            f.moodOn(today)?.let {
                val same = if (it == myMood) "，跟你一樣" else ""
                // 說累了或有壓力、今天還沒抱過：順便提醒送個抱抱（hugged 為 null 時不提醒）。
                val hug = when {
                    (it == Mood.TIRED || it == Mood.STRESSED) && hugged != null && f.uid !in hugged -> "，送個抱抱吧 🤗"
                    // 說好餓、今天還沒提醒過：提醒對方好好吃一餐。
                    it == Mood.HUNGRY && ateWellSent != null && f.uid !in ateWellSent -> "，提醒對方好好吃一餐吧 🍚"
                    // 心情很好、今天還沒一起開心過（跟你一樣時已經有一句，就不再加）。
                    it == Mood.GREAT && same.isEmpty() && happySent != null && f.uid !in happySent -> "，一起開心一下吧 😄"
                    else -> ""
                }
                add(Item(f.uid, f.name, f.mascot, "今天心情 ${it.emoji} ${it.label}$same$hug"))
            }
            if (f.waterDoneOn(today)) {
                if (myWaterDone) {
                    add(Item(f.uid, f.name, f.mascot, "喝水達標了，你們今天都喝夠水了 💧", highlight = true))
                } else {
                    add(Item(f.uid, f.name, f.mascot, "喝水達標了 💧"))
                }
            }
            // 好幾天沒記錄：只是提醒你關心一下，不顯示天數以外的資料，也不催促。
            f.lastLoggedDay?.let { last ->
                val gap = today - last
                if (gap in MISSING_DAYS..MISSING_MAX_DAYS) {
                    add(Item(f.uid, f.name, f.mascot, "好幾天沒看到你了，有空聊聊嗎？", highlight = false))
                }
            }
            FriendSquad.nearMilestoneOf(f, today)?.let {
                add(Item(f.uid, f.name, f.mascot, "再記錄一天就連續 $it 天了，一起幫忙加油 💪"))
            }
            if (f.loggedOn(today) && FriendSquad.milestoneOf(f, today) == null && meals.isEmpty()) {
                add(Item(f.uid, f.name, f.mascot, "今天有記錄 ✓"))
            }
        }
    }.sortedByDescending { it.highlight }

    /** 今日一問的回答一樣（忽略空白、大小寫與結尾標點）。 */
    /** 邀約動態的一句話；不是邀約就回 null。 */
    fun inviteLine(type: FriendInteraction): String? = when (type) {
        FriendInteraction.LUNCH -> "揪你中午一起吃 🥗 回一聲吧"
        FriendInteraction.DINNER -> "揪你晚上一起吃 🍲 回一聲吧"
        FriendInteraction.WEEKEND_WALK -> "揪你週末一起散步 🚶 回一聲吧"
        FriendInteraction.FRUIT -> "揪你一起吃點水果 🍎 回一聲吧"
        FriendInteraction.VEGGIE -> "揪你晚餐多吃一份青菜 🥦 回一聲吧"
        FriendInteraction.EVENING_WALK -> "揪你飯後一起散散步 🌙 回一聲吧"
        FriendInteraction.BRUNCH -> "揪你週末一起吃早午餐 🥞 回一聲吧"
        FriendInteraction.MEAL_PREP -> "揪你一起準備下週的便當 🍱 回一聲吧"
        FriendInteraction.SLOW_EAT -> "提醒你慢慢吃、好好嚐嚐味道 🐢 回一聲吧"
        FriendInteraction.COOK -> "揪你週末一起下廚 🍳 回一聲吧"
        FriendInteraction.STAIRS -> "揪你今天走一段樓梯 🪜 回一聲吧"
        FriendInteraction.TRY_NEW -> "揪你今天試一道新菜色 🥗 回一聲吧"
        FriendInteraction.PICNIC -> "揪你週末一起去野餐 🧺 回一聲吧"
        FriendInteraction.WARM_SOUP -> "提醒你晚餐喝碗熱湯暖暖身 🍲 回一聲吧"
        FriendInteraction.TEA_BREAK -> "揪你下午喝杯茶休息一下 🍵 回一聲吧"
        FriendInteraction.BEDTIME_STRETCH -> "揪你睡前拉拉筋放鬆一下 🧘 回一聲吧"
        FriendInteraction.WATER_BOTTLE -> "提醒你出門記得帶水壺 🫗 回一聲吧"
        FriendInteraction.EYE_REST -> "提醒你讓眼睛休息一下 👀 回一聲吧"
        FriendInteraction.GROCERY -> "揪你週末一起去買菜 🛒 回一聲吧"
        FriendInteraction.REST_DAY -> "提醒你週日好好放鬆一下 🛋️ 回一聲吧"
        FriendInteraction.BENTO -> "約你明天一起帶便當 🍱 回一聲吧"
        FriendInteraction.POSTURE -> "提醒你坐正、放鬆肩膀 🪑 回一聲吧"
        FriendInteraction.SONG -> "想聽你今天喜歡的歌 🎵 回一聲吧"
        FriendInteraction.CALL_FAMILY -> "提醒你打通電話給家人 📞 回一聲吧"
        FriendInteraction.LUNCH_NAP -> "揪你午休一下 😴 回一聲吧"
        FriendInteraction.SUNSET -> "揪你抬頭看看夕陽 🌇 回一聲吧"
        FriendInteraction.JOURNAL -> "揪你睡前寫一句小日記 ✍️ 回一聲吧"
        FriendInteraction.FRESH_AIR -> "揪你早上開窗透透氣 🪟 回一聲吧"
        FriendInteraction.TIDY_UP -> "揪你週末一起整理一下 🧹 回一聲吧"
        FriendInteraction.HOBBY -> "揪你週末晚上做點喜歡的事 🎨 回一聲吧"
        FriendInteraction.PLANT_CARE -> "揪你週末幫植物澆澆水 🪴 回一聲吧"
        FriendInteraction.PRAISE -> "誇你今天也很棒 🌟 回一聲吧"
        FriendInteraction.READ_PAGES -> "揪你週末一起讀幾頁書 📖 回一聲吧"
        FriendInteraction.STARGAZE -> "揪你抬頭看看今晚的月亮 🌙 回一聲吧"
        FriendInteraction.FUNNY -> "想跟你分享一件好笑的事 😄 回一聲吧"
        FriendInteraction.RECIPE -> "跟你分享一道簡單料理 🍳 回一聲吧"
        FriendInteraction.THINKING_OF_YOU -> "剛剛想到你了 💭 回一聲吧"
        FriendInteraction.SEND_SMILE -> "送你一個微笑 🙂 回一聲吧"
        FriendInteraction.PUZZLE -> "出個小謎題給你 🧩 回一聲吧"
        FriendInteraction.WEATHER_TALK -> "想聽你聊聊喜歡的天氣 ⛅ 回一聲吧"
        FriendInteraction.COLOR_TALK -> "想聽你聊聊喜歡的顏色 🖍️ 回一聲吧"
        FriendInteraction.SCENT_TALK -> "想聽你聊聊喜歡的香味 🌸 回一聲吧"
        FriendInteraction.BREAKFAST_TALK -> "想聽你聊聊喜歡的早餐 🥐 回一聲吧"
        FriendInteraction.DISCOVERY -> "想聽你分享最近的小發現 🔍 回一聲吧"
        FriendInteraction.ANIMAL_TALK -> "想聽你聊聊喜歡的動物 🐨 回一聲吧"
        FriendInteraction.SMALL_WIN -> "想聽你分享這週的小進步 👣 回一聲吧"
        FriendInteraction.SEASON -> "想聽你聊聊喜歡的季節 🍂 回一聲吧"
        FriendInteraction.LIFE_TIP -> "想跟你交換一個生活小撇步 🪄 回一聲吧"
        FriendInteraction.CHILDHOOD -> "想聽你聊聊小時候 🪁 回一聲吧"
        FriendInteraction.HOMETOWN -> "想聽你聊聊家鄉味 🏡 回一聲吧"
        FriendInteraction.SHARE_QUOTE -> "想聽你最近喜歡的一句話 🔖 回一聲吧"
        FriendInteraction.KIND_ACT -> "約你今天一起做一件小善事 💝 回一聲吧"
        FriendInteraction.COMFORT_ITEM -> "想看看讓你覺得療癒的小東西 🧸 回一聲吧"
        FriendInteraction.DREAM_PLACE -> "想聽你最近想去哪裡走走 🗺️ 回一聲吧"
        FriendInteraction.GRATEFUL -> "想跟你交換一件今天感謝的事 🌻 回一聲吧"
        FriendInteraction.DREAM -> "想聽聽你最近的小夢想 🌠 回一聲吧"
        FriendInteraction.SHARE_PHOTO -> "想看你今天拍的照片 📸 回一聲吧"
        FriendInteraction.LOOK_FORWARD -> "跟你分享今天期待的事 🌈 回一聲吧"
        FriendInteraction.LEARN_NEW -> "邀你一起學點新東西 💡 回一聲吧"
        FriendInteraction.SHOW_REC -> "推薦你一部好看的 🎬 回一聲吧"
        FriendInteraction.WEEKEND_PLAN -> "想聽聽你的週末計畫 🗓️ 回一聲吧"
        FriendInteraction.SCENERY -> "跟你分享路上看到的風景 🏞️ 回一聲吧"
        FriendInteraction.BREATHE -> "陪你一起深呼吸 🍃 回一聲吧"
        FriendInteraction.WARM_UP -> "提醒你天冷穿暖一點 🧣 回一聲吧"
        FriendInteraction.COOL_DOWN -> "提醒你天熱多喝水 🧊 回一聲吧"
        FriendInteraction.GOOD_THING -> "想聽你今天的小確幸 🌟 回一聲吧"
        FriendInteraction.SUNSHINE -> "揪你午休出去曬曬太陽 🌤️ 回一聲吧"
        FriendInteraction.PHONE_DOWN -> "揪你一起早點放下手機 📵 回一聲吧"
        FriendInteraction.GOOD_MORNING -> "跟你說早安 ☀️ 也回一聲早安吧"
        FriendInteraction.GOODNIGHT -> "跟你說晚安 🌙 也回一聲晚安吧"
        else -> null
    }

    fun sameAnswer(a: String?, b: String?): Boolean {
        fun norm(s: String?) = s.orEmpty().lowercase().replace(Regex("\\s+"), "").trimEnd('!', '！', '.', '。', '~', '～')
        val x = norm(a)
        return x.isNotEmpty() && x == norm(b)
    }
}
