package app.fitbite.core.domain

/**
 * 「我們的小檔案」：整理你和一位好友一路走來的點滴。只用好友本來就分享的資料和本機紀錄。
 */
object FriendMemories {

    /** 一起記錄過的日子裡，最長連續幾天。 */
    fun longestRun(days: Set<Long>): Int {
        var best = 0
        var run = 0
        var prev: Long? = null
        for (d in days.sorted()) {
            run = if (prev != null && d == prev + 1) run + 1 else 1
            if (run > best) best = run
            prev = d
        }
        return best
    }

    fun lines(
        friend: FriendStatus,
        today: Long,
        duoDays: Set<Long>,
        interactionDays: Set<Long> = emptySet(),
        challenges: List<Challenge> = emptyList(),
        myWeekGoal: WeekGoal? = null,
        myUid: String? = null,
        sameAnswers: Int = 0,
    ): List<String> = buildList {
        FriendDays.daysTogether(friend.friendSinceDay, today)?.let { add("🤝 成為好友第 $it 天") }
        FriendDays.upcomingLine(FriendDays.daysTogether(friend.friendSinceDay, today))?.let { add(it) }
        val together = duoDays.count { it <= today }
        if (together > 0) {
            val best = longestRun(duoDays)
            add(if (best >= 2) "📅 一起記錄過 $together 天，最長連續 $best 天" else "📅 一起記錄過 $together 天")
        } else {
            add("📅 還沒有同一天一起記錄過，今天就開始吧")
        }
        DuoStreak.of(duoDays, today).takeIf { it >= 2 }?.let { add("🔥 現在一起連續 $it 天") }
        goalLine(friend.weekGoalOn(today), myWeekGoal)?.let { add(it) }
        interactionLine(interactionDays, today)?.let { add(it) }
        challengeLine(challenges, friend.uid, today)?.let { add(it) }
        challengeDaysLine(challenges, myUid, friend.uid, today)?.let { add(it) }
        if (sameAnswers > 0) add("💭 每日一問回答一樣過 $sameAnswers 次")
        lastLine(interactionDays.filter { it <= today }.maxOrNull(), today)?.let { add(it) }
        if (!friend.paused && friend.streak > 0) add("⭐ ${friend.name} 目前連續記錄 ${friend.streak} 天")
        Birthday.parse(friend.birthday)?.let { md ->
            val until = Birthday.daysUntil(friend.birthday, today)
            val tail = when (until) {
                0 -> "（就是今天 🎂）"
                null -> ""
                else -> "（還有 $until 天）"
            }
            add("🎂 生日 ${Birthday.label(md)}$tail")
        }
    }

    /** 這週的小目標：跟自己一樣就特別說一聲。 */
    fun goalLine(friendGoal: WeekGoal?, myGoal: WeekGoal?): String? = when {
        friendGoal == null -> null
        friendGoal == myGoal -> "🌱 這週你們的小目標都是「${friendGoal.text}」"
        else -> "🌱 這週的小目標：${friendGoal.text}"
    }

    /** 這 30 天有幾天互相送過或收過互動。 */
    fun interactionLine(days: Set<Long>, today: Long): String? {
        val n = days.count { it in (today - 29)..today }
        return if (n > 0) "💌 這 30 天有 $n 天互相關心" else null
    }

    /** 分享到 LINE 等 App 的文字；不放備註、收到的互動這類只有自己看得到的內容。 */
    fun shareText(friendName: String, lines: List<String>): String =
        (listOf("我和 $friendName 在 FitBite 的小檔案：") + lines.filterNot { it.startsWith("📝") || it.startsWith("📨") }).joinToString("\n")

    /** 最近收到這位好友最多的幾種互動（回謝不算，至少 2 次才列）；以 📨 開頭，分享時不帶出去。 */
    fun topReceived(types: List<FriendInteraction>, limit: Int = 3): String? {
        val top = types.filter { it != FriendInteraction.THANKS }
            .groupingBy { it }.eachCount()
            .filterValues { it >= 2 }
            .entries.sortedByDescending { it.value }
            .take(limit)
        if (top.isEmpty()) return null
        return "📨 對方最近最常送你：" + top.joinToString("、") { "${it.key.label.removePrefix("說")} ×${it.value}" }
    }

    /** 這位好友最近揪你一起做好習慣（伸展、水果、深呼吸…）幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun habitsReceived(types: List<FriendInteraction>): String? =
        types.count { it in WeeklyRecap.HABIT_TYPES }.takeIf { it >= 2 }
            ?.let { "📨 對方最近揪你一起做好習慣 $it 次 🌱" }

    /** 這位好友最近提醒你天冷穿暖幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun warmUpsReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.WARM_UP }.takeIf { it >= 2 }
            ?.let { "📨 對方最近提醒你穿暖 $it 次 🧣" }

    /** 這位好友最近提醒你天熱多喝水幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun coolDownsReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.COOL_DOWN }.takeIf { it >= 2 }
            ?.let { "📨 對方最近提醒你消暑 $it 次 🧊" }

    /** 這位好友最近祝你順利幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun goodLucksReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.GOOD_LUCK }.takeIf { it >= 2 }
            ?.let { "📨 對方最近祝你順利 $it 次 🍀" }

    /** 這位好友今年年末有沒有跟你說「謝謝今年」，以 📨 開頭不分享。 */
    fun yearThanksReceived(types: List<FriendInteraction>): String? =
        if (FriendInteraction.YEAR_THANKS in types) "📨 對方謝謝你今年的陪伴 🙏" else null

    /** 這位好友最近跟你說辛苦了幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun wellDonesReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.WELL_DONE }.takeIf { it >= 2 }
            ?.let { "📨 對方最近跟你說辛苦了 $it 次 🍵" }

    /** 這位好友最近在週一跟你說「新的一週」幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun newWeeksReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.NEW_WEEK }.takeIf { it >= 2 }
            ?.let { "📨 對方最近 $it 個週一都跟你說新的一週一起慢慢來 🌱" }

    /** 這位好友最近揪你晚餐多吃青菜幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun veggiesReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.VEGGIE }.takeIf { it >= 2 }
            ?.let { "📨 對方最近揪你多吃青菜 $it 次 🥦" }

    /** 這位好友最近揪你飯後散步幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun eveningWalksReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.EVENING_WALK }.takeIf { it >= 2 }
            ?.let { "📨 對方最近揪你飯後散步 $it 次 🌙" }

    /** 這位好友最近揪你吃早午餐幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun brunchesReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.BRUNCH }.takeIf { it >= 2 }
            ?.let { "📨 對方最近揪你吃早午餐 $it 次 🥞" }

    /** 這位好友最近揪你準備便當幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun mealPrepsReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.MEAL_PREP }.takeIf { it >= 2 }
            ?.let { "📨 對方最近揪你準備便當 $it 次 🍱" }

    /** 這位好友最近提醒你慢慢吃幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun slowEatsReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.SLOW_EAT }.takeIf { it >= 2 }
            ?.let { "📨 對方最近提醒你慢慢吃 $it 次 🐢" }

    /** 這位好友最近揪你下廚幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun cooksReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.COOK }.takeIf { it >= 2 }
            ?.let { "📨 對方最近揪你下廚 $it 次 🍳" }

    /** 這位好友最近揪你走樓梯幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun stairsReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.STAIRS }.takeIf { it >= 2 }
            ?.let { "📨 對方最近揪你走樓梯 $it 次 🪜" }

    /** 這位好友最近揪你試新菜色幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun tryNewReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.TRY_NEW }.takeIf { it >= 2 }
            ?.let { "📨 對方最近揪你試新菜色 $it 次 🥗" }

    /** 這位好友最近揪你野餐幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun picnicsReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.PICNIC }.takeIf { it >= 2 }
            ?.let { "📨 對方最近揪你去野餐 $it 次 🧺" }

    /** 這位好友最近送過你幾種互動（回謝不算）；4 種以上才顯示，以 📨 開頭不分享。 */
    fun kindsReceived(types: List<FriendInteraction>): String? =
        types.filter { it != FriendInteraction.THANKS }.distinct().size.takeIf { it >= 4 }
            ?.let { "📨 對方最近用 $it 種方式關心你 💝" }

    /** 這位好友最近提醒你喝熱湯幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun warmSoupsReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.WARM_SOUP }.takeIf { it >= 2 }
            ?.let { "📨 對方最近提醒你喝熱湯 $it 次 🍲" }

    /** 這位好友最近揪你喝茶幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun teaBreaksReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.TEA_BREAK }.takeIf { it >= 2 }
            ?.let { "📨 對方最近揪你喝茶 $it 次 🍵" }

    /** 這位好友最近揪你睡前拉筋幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun bedtimeStretchesReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.BEDTIME_STRETCH }.takeIf { it >= 2 }
            ?.let { "📨 對方最近揪你睡前拉筋 $it 次 🧘" }

    /** 這位好友最近提醒你帶水壺幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun waterBottlesReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.WATER_BOTTLE }.takeIf { it >= 2 }
            ?.let { "📨 對方最近提醒你帶水壺 $it 次 🫗" }

    /** 這位好友最近提醒你讓眼睛休息幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun eyeRestsReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.EYE_REST }.takeIf { it >= 2 }
            ?.let { "📨 對方最近提醒你讓眼睛休息 $it 次 👀" }

    /** 這位好友最近揪你去買菜幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun groceriesReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.GROCERY }.takeIf { it >= 2 }
            ?.let { "📨 對方最近揪你去買菜 $it 次 🛒" }

    /** 這位好友最近提醒你好好放鬆幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun restDaysReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.REST_DAY }.takeIf { it >= 2 }
            ?.let { "📨 對方最近提醒你好好放鬆 $it 次 🛋️" }

    /** 這位好友最近約你帶便當幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun bentosReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.BENTO }.takeIf { it >= 2 }
            ?.let { "📨 對方最近約你帶便當 $it 次 🍱" }

    /** 這位好友最近提醒你坐正幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun posturesReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.POSTURE }.takeIf { it >= 2 }
            ?.let { "📨 對方最近提醒你坐正 $it 次 🪑" }

    /** 這位好友最近邀你分享歌幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun songsReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.SONG }.takeIf { it >= 2 }
            ?.let { "📨 對方最近邀你分享歌 $it 次 🎵" }

    /** 這位好友最近提醒你打給家人幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun familyCallsReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.CALL_FAMILY }.takeIf { it >= 2 }
            ?.let { "📨 對方最近提醒你打給家人 $it 次 📞" }

    /** 這位好友最近揪你午休幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun lunchNapsReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.LUNCH_NAP }.takeIf { it >= 2 }
            ?.let { "📨 對方最近揪你午休 $it 次 😴" }

    /** 這位好友最近揪你看夕陽幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun sunsetsReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.SUNSET }.takeIf { it >= 2 }
            ?.let { "📨 對方最近揪你看夕陽 $it 次 🌇" }

    /** 這位好友最近揪你寫日記幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun journalsReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.JOURNAL }.takeIf { it >= 2 }
            ?.let { "📨 對方最近揪你寫日記 $it 次 ✍️" }

    /** 這位好友最近揪你開窗幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun freshAirsReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.FRESH_AIR }.takeIf { it >= 2 }
            ?.let { "📨 對方最近揪你開窗透透氣 $it 次 🪟" }

    /** 這位好友最近揪你整理幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun tidyUpsReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.TIDY_UP }.takeIf { it >= 2 }
            ?.let { "📨 對方最近揪你整理一下 $it 次 🧹" }

    /** 這位好友最近揪你做喜歡的事幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun hobbiesReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.HOBBY }.takeIf { it >= 2 }
            ?.let { "📨 對方最近揪你做喜歡的事 $it 次 🎨" }

    /** 這位好友最近揪你幫植物澆水幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun plantCaresReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.PLANT_CARE }.takeIf { it >= 2 }
            ?.let { "📨 對方最近揪你幫植物澆水 $it 次 🪴" }

    /** 這位好友最近誇誇你幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun praisesReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.PRAISE }.takeIf { it >= 2 }
            ?.let { "📨 對方最近誇你很棒 $it 次 🌟" }

    /** 這位好友最近揪你讀書幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun readPagesReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.READ_PAGES }.takeIf { it >= 2 }
            ?.let { "📨 對方最近揪你讀幾頁書 $it 次 📖" }

    /** 這位好友最近揪你看星星幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun stargazesReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.STARGAZE }.takeIf { it >= 2 }
            ?.let { "📨 對方最近揪你看看星星 $it 次 🌙" }

    /** 這位好友最近跟你分享好笑的事幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun funniesReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.FUNNY }.takeIf { it >= 2 }
            ?.let { "📨 對方最近跟你分享好笑的事 $it 次 😄" }

    /** 這位好友最近跟你分享食譜幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun recipesReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.RECIPE }.takeIf { it >= 2 }
            ?.let { "📨 對方最近跟你分享食譜 $it 次 🍳" }

    /** 這位好友最近說想到你幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun thinkingOfYouReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.THINKING_OF_YOU }.takeIf { it >= 2 }
            ?.let { "📨 對方最近說想到你 $it 次 💭" }

    /** 這位好友最近送你微笑幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun smilesReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.SEND_SMILE }.takeIf { it >= 2 }
            ?.let { "📨 對方最近送你微笑 $it 次 🙂" }

    /** 這位好友最近出謎題給你幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun puzzlesReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.PUZZLE }.takeIf { it >= 2 }
            ?.let { "📨 對方最近出謎題給你 $it 次 🧩" }

    /** 這位好友最近跟你聊天氣幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun weatherTalksReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.WEATHER_TALK }.takeIf { it >= 2 }
            ?.let { "📨 對方最近跟你聊天氣 $it 次 ⛅" }

    /** 這位好友最近跟你聊顏色幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun colorTalksReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.COLOR_TALK }.takeIf { it >= 2 }
            ?.let { "📨 對方最近跟你聊顏色 $it 次 🖍️" }

    /** 這位好友最近跟你聊香味幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun scentTalksReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.SCENT_TALK }.takeIf { it >= 2 }
            ?.let { "📨 對方最近跟你聊香味 $it 次 🌸" }

    /** 這位好友最近跟你聊早餐幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun breakfastTalksReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.BREAKFAST_TALK }.takeIf { it >= 2 }
            ?.let { "📨 對方最近跟你聊早餐 $it 次 🥐" }

    /** 這位好友最近跟你分享小發現幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun discoveriesReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.DISCOVERY }.takeIf { it >= 2 }
            ?.let { "📨 對方最近跟你分享小發現 $it 次 🔍" }

    /** 這位好友最近跟你聊動物幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun animalTalksReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.ANIMAL_TALK }.takeIf { it >= 2 }
            ?.let { "📨 對方最近跟你聊動物 $it 次 🐨" }

    /** 這位好友最近跟你分享小進步幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun smallWinsReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.SMALL_WIN }.takeIf { it >= 2 }
            ?.let { "📨 對方最近跟你分享小進步 $it 次 👣" }

    /** 這位好友最近跟你聊喜歡的季節幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun seasonsReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.SEASON }.takeIf { it >= 2 }
            ?.let { "📨 對方最近跟你聊喜歡的季節 $it 次 🍂" }

    /** 這位好友最近跟你分享小撇步幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun lifeTipsReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.LIFE_TIP }.takeIf { it >= 2 }
            ?.let { "📨 對方最近跟你分享小撇步 $it 次 🪄" }

    /** 這位好友最近跟你聊小時候幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun childhoodsReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.CHILDHOOD }.takeIf { it >= 2 }
            ?.let { "📨 對方最近跟你聊小時候 $it 次 🪁" }

    /** 這位好友最近跟你聊家鄉味幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun hometownsReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.HOMETOWN }.takeIf { it >= 2 }
            ?.let { "📨 對方最近跟你聊家鄉味 $it 次 🏡" }

    /** 這位好友最近跟你分享喜歡的話幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun quotesSharedReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.SHARE_QUOTE }.takeIf { it >= 2 }
            ?.let { "📨 對方最近跟你分享喜歡的話 $it 次 🔖" }

    /** 這位好友最近約你做小善事幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun kindActsReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.KIND_ACT }.takeIf { it >= 2 }
            ?.let { "📨 對方最近約你做小善事 $it 次 💝" }

    /** 這位好友最近跟你分享療癒小物幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun comfortItemsReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.COMFORT_ITEM }.takeIf { it >= 2 }
            ?.let { "📨 對方最近跟你分享療癒小物 $it 次 🧸" }

    /** 這位好友最近跟你聊想去的地方幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun placesReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.DREAM_PLACE }.takeIf { it >= 2 }
            ?.let { "📨 對方最近跟你聊想去的地方 $it 次 🗺️" }

    /** 這位好友最近跟你交換感謝的事幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun gratefulsReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.GRATEFUL }.takeIf { it >= 2 }
            ?.let { "📨 對方最近跟你交換感謝的事 $it 次 🌻" }

    /** 這位好友最近跟你聊小夢想幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun dreamsReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.DREAM }.takeIf { it >= 2 }
            ?.let { "📨 對方最近跟你聊小夢想 $it 次 🌠" }

    /** 這位好友最近約你分享照片幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun photosReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.SHARE_PHOTO }.takeIf { it >= 2 }
            ?.let { "📨 對方最近約你分享照片 $it 次 📸" }

    /** 這位好友最近跟你分享期待的事幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun lookForwardsReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.LOOK_FORWARD }.takeIf { it >= 2 }
            ?.let { "📨 對方最近跟你分享期待的事 $it 次 🌈" }

    /** 這位好友最近約你學點新東西幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun learnNewReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.LEARN_NEW }.takeIf { it >= 2 }
            ?.let { "📨 對方最近約你學點新東西 $it 次 💡" }

    /** 這位好友最近跟你推薦好劇幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun showRecsReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.SHOW_REC }.takeIf { it >= 2 }
            ?.let { "📨 對方最近跟你推薦好劇 $it 次 🎬" }

    /** 這位好友最近找你聊週末計畫幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun weekendPlansReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.WEEKEND_PLAN }.takeIf { it >= 2 }
            ?.let { "📨 對方最近找你聊週末計畫 $it 次 🗓️" }

    /** 這位好友最近跟你分享風景幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun sceneriesReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.SCENERY }.takeIf { it >= 2 }
            ?.let { "📨 對方最近跟你分享風景 $it 次 🏞️" }

    /** 這位好友最近最常送你的互動（回謝不算）；同一種 3 次以上才顯示，以 📨 開頭不分享。 */
    fun topReceived(types: List<FriendInteraction>): String? =
        types.filter { it != FriendInteraction.THANKS }
            .groupingBy { it }.eachCount()
            .maxByOrNull { it.value }
            ?.takeIf { it.value >= 3 }
            ?.let { "📨 對方最常送你「${it.key.label}」（${it.value} 次）" }

    /** 這位好友最近幫你拍拍手幾次；2 次以上才顯示，以 📨 開頭不分享。 */
    fun clapsReceived(types: List<FriendInteraction>): String? =
        types.count { it == FriendInteraction.QUEST_CLAP }.takeIf { it >= 2 }
            ?.let { "📨 對方最近幫你拍拍手 $it 次 👏" }

    /** 最近收到這位好友的幾則互動（新的在前），每則一行：「📨 昨天：…」。 */
    fun recentReceived(items: List<Pair<Long, String>>, today: Long, limit: Int = 5): List<String> =
        items.sortedByDescending { it.first }.take(limit).map { (day, text) ->
            val whenText = when (val gap = today - day) {
                0L -> "今天"
                1L -> "昨天"
                else -> "$gap 天前"
            }
            "📨 $whenText：$text"
        }

    /** 和這位好友一起參加過幾個挑戰（自己看得到的挑戰裡有對方）。 */
    fun challengeLine(challenges: List<Challenge>, friendUid: String, today: Long): String? {
        val shared = challenges.filter { c -> c.members.any { it.uid == friendUid } }
        if (shared.isEmpty()) return null
        val active = shared.count { it.isActive(today) }
        return if (active > 0) "🏁 一起參加過 ${shared.size} 個挑戰（進行中 $active 個）" else "🏁 一起參加過 ${shared.size} 個挑戰"
    }

    /** 在一起參加的挑戰裡，兩個人同一天都打勾的天數。 */
    fun challengeDaysLine(challenges: List<Challenge>, myUid: String?, friendUid: String, today: Long): String? {
        if (myUid == null) return null
        val days = challenges.flatMap { c ->
            val me = c.members.firstOrNull { it.uid == myUid } ?: return@flatMap emptyList()
            val f = c.members.firstOrNull { it.uid == friendUid } ?: return@flatMap emptyList()
            me.doneDays.intersect(f.doneDays).filter { it <= today }
        }.toSet()
        return if (days.isEmpty()) null else "✅ 在挑戰裡一起打勾 ${days.size} 天"
    }

    /** 上次互動（送或收）是什麼時候。 */
    fun lastLine(lastDay: Long?, today: Long): String? = when (val gap = lastDay?.let { today - it }) {
        null -> null
        0L -> "💬 今天有互動過"
        1L -> "💬 上次互動是昨天"
        else -> "💬 上次互動是 $gap 天前"
    }
}
