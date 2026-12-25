package app.fitbite.core.domain

/**
 * 成就徽章：只獎勵「持續記錄」這類習慣，不獎勵吃得少或瘦得快。
 */
object Achievements {

    data class Stats(
        val totalEntries: Int,
        val loggedDays: Set<Long>,
        val breakfastDays: Int,
        val weighIns: Int,
        /** 送出過的好友互動次數（加油、戳一下…）。 */
        val interactionsSent: Int = 0,
        /** 每日小任務全部完成的天數。 */
        val questDays: Int = 0,
        /** 曾經同時有過的最多好友人數。 */
        val friendCount: Int = 0,
        /** 參加並走完的好友挑戰數。 */
        val challengesFinished: Int = 0,
        /** 和某位好友「同一天都有記錄」最長連續幾天。 */
        val bestDuoStreak: Int = 0,
        /** 送給好友夥伴的點心次數。 */
        val snacksSent: Int = 0,
        /** 兩人都喝水達標時送出「乾杯」的次數。 */
        val waterCheersSent: Int = 0,
        /** 對好久沒互動的好友「打招呼」的次數。 */
        val hellosSent: Int = 0,
        /** 最長連續幾天都有送好友互動。 */
        val careStreak: Int = 0,
        /** 預約早安叫醒的次數。 */
        val morningCallsSent: Int = 0,
        /** 送出生日祝福的次數。 */
        val birthdayWishesSent: Int = 0,
        /** 在聊天傳出的夥伴貼圖數。 */
        val stickersSent: Int = 0,
        val emojiRepliesSent: Int = 0,
        /** 送出「紀念日快樂」的次數。 */
        val anniversaryWishesSent: Int = 0,
        /** 和某位好友成為好友最久幾天。 */
        val longestFriendship: Int = 0,
        /** 有分組全員都記錄的天數。 */
        val groupAllDays: Int = 0,
        /** 幫好友的「這週小目標」加油的次數。 */
        val goalCheersSent: Int = 0,
        val holidayWishesSent: Int = 0,
        val holidayWishesReceived: Int = 0,
        val holidayKindsSent: Int = 0,
        /** 收過幾種不同節日的祝福。 */
        val holidayKindsReceived: Int = 0,
        /** 年末送出「謝謝今年」的次數。 */
        val yearThanksSent: Int = 0,
        val yearThanksReceived: Int = 0,
        /** 跟好友說早安的次數。 */
        val goodMorningsSent: Int = 0,
        val highFivesSent: Int = 0,
        val challengeCheersSent: Int = 0,
        val answerDays: Int = 0,
        val sameAnswers: Int = 0,
        val hugsSent: Int = 0,
        val thanksSent: Int = 0,
        val likesSent: Int = 0,
        val goodnightsSent: Int = 0,
        val sameMealsSent: Int = 0,
        val asksSent: Int = 0,
        val received: Int = 0,
        val happyTooSent: Int = 0,
        val eatWellSent: Int = 0,
        val recommendsSent: Int = 0,
        val mealInvitesSent: Int = 0,
        val walkInvitesSent: Int = 0,
        val stretchInvitesSent: Int = 0,
        val visitsSent: Int = 0,
        val pokesSent: Int = 0,
        val waterRemindersSent: Int = 0,
        val badgeCheersSent: Int = 0,
        val invitesReceived: Int = 0,
        val snacksReceived: Int = 0,
        val visitsReceived: Int = 0,
        val stretchesReceived: Int = 0,
        val weekendWishesSent: Int = 0,
        val weekendWishesReceived: Int = 0,
        val hugsReceived: Int = 0,
        val fruitInvitesSent: Int = 0,
        val fruitInvitesReceived: Int = 0,
        val breathesSent: Int = 0,
        val phoneDownsSent: Int = 0,
        val sunshinesSent: Int = 0,
        val goodThingsSent: Int = 0,
        val warmUpsSent: Int = 0,
        val warmUpsReceived: Int = 0,
        val coolDownsSent: Int = 0,
        val coolDownsReceived: Int = 0,
        val goodLucksSent: Int = 0,
        val wellDonesSent: Int = 0,
        val newWeeksSent: Int = 0,
        val newWeeksReceived: Int = 0,
        val wellDonesReceived: Int = 0,
        val veggiesSent: Int = 0,
        val veggiesReceived: Int = 0,
        val eveningWalksSent: Int = 0,
        val eveningWalksReceived: Int = 0,
        val brunchesSent: Int = 0,
        val brunchesReceived: Int = 0,
        val mealPrepsSent: Int = 0,
        val mealPrepsReceived: Int = 0,
        val slowEatsSent: Int = 0,
        val slowEatsReceived: Int = 0,
        val cooksSent: Int = 0,
        val cooksReceived: Int = 0,
        val stairsSent: Int = 0,
        val stairsReceived: Int = 0,
        val tryNewSent: Int = 0,
        val tryNewReceived: Int = 0,
        val picnicsSent: Int = 0,
        val picnicsReceived: Int = 0,
        val warmSoupsSent: Int = 0,
        val warmSoupsReceived: Int = 0,
        val teaBreaksSent: Int = 0,
        val teaBreaksReceived: Int = 0,
        val bedtimeStretchesSent: Int = 0,
        val bedtimeStretchesReceived: Int = 0,
        val waterBottlesSent: Int = 0,
        val waterBottlesReceived: Int = 0,
        val eyeRestsSent: Int = 0,
        val eyeRestsReceived: Int = 0,
        val groceriesSent: Int = 0,
        val groceriesReceived: Int = 0,
        val restDaysSent: Int = 0,
        val restDaysReceived: Int = 0,
        val bentosSent: Int = 0,
        val bentosReceived: Int = 0,
        val posturesSent: Int = 0,
        val posturesReceived: Int = 0,
        val songsSent: Int = 0,
        val songsReceived: Int = 0,
        val familyCallsSent: Int = 0,
        val familyCallsReceived: Int = 0,
        val lunchNapsSent: Int = 0,
        val lunchNapsReceived: Int = 0,
        val sunsetsSent: Int = 0,
        val sunsetsReceived: Int = 0,
        val journalsSent: Int = 0,
        val journalsReceived: Int = 0,
        val freshAirsSent: Int = 0,
        val freshAirsReceived: Int = 0,
        val tidyUpsSent: Int = 0,
        val tidyUpsReceived: Int = 0,
        val hobbiesSent: Int = 0,
        val hobbiesReceived: Int = 0,
        /** 送過幾種不同的互動（回謝不算）。 */
        val interactionKindsSent: Int = 0,
        /** 收過幾種不同的互動（回謝不算）。 */
        val interactionKindsReceived: Int = 0,
        val goodLucksReceived: Int = 0,
        val goodThingsReceived: Int = 0,
        /** 揪好友一起做好習慣（WeeklyRecap.HABIT_TYPES）的累計次數。 */
        val habitInvitesSent: Int = 0,
        /** 揪過好友做的好習慣有幾種（最多 WeeklyRecap.HABIT_TYPES.size）。 */
        val habitKindsSent: Int = 0,
        /** 跟好友互相揪了同一種好習慣的天數。 */
        val habitTogetherDays: Int = 0,
        val questsTogetherDays: Int = 0,
        val questsTogetherBestRun: Int = 0,
        val clapsSent: Int = 0,
        val clapsReceived: Int = 0,
        val breathesReceived: Int = 0,
        val phoneDownsReceived: Int = 0,
        val sunshinesReceived: Int = 0,
        /** 好友揪你一起做好習慣（WeeklyRecap.HABIT_TYPES）的累計次數。 */
        val habitInvitesReceived: Int = 0,
        val thanksReceived: Int = 0,
        val cheersReceived: Int = 0,
        /** 挑戰裡全員連續到齊最長幾天。 */
        val bestTeamStreak: Int = 0,
        /** 跟同一位好友連續互相關心最長幾天。 */
        val bestMutualStreak: Int = 0,
        /** 早午晚餐都有記錄的天數（只看有沒有吃，不看吃多少）。 */
        val threeMealDays: Int = 0,
    ) {
        val totalLoggedDays: Int get() = loggedDays.size
        val bestStreak: Int get() = longestRun(loggedDays)
    }

    data class Badge(
        val id: String,
        val title: String,
        val description: String,
        val current: Int,
        val goal: Int,
    ) {
        val unlocked: Boolean get() = current >= goal
        val fraction: Float get() = (current.toFloat() / goal).coerceIn(0f, 1f)
    }

    fun evaluate(stats: Stats): List<Badge> = listOf(
        Badge("first_log", "第一口", "記下第一筆飲食", stats.totalEntries, 1),
        Badge("days_3", "好的開始", "累積記錄 3 天", stats.totalLoggedDays, 3),
        Badge("streak_7", "一週不間斷", "連續記錄 7 天", stats.bestStreak, 7),
        Badge("breakfast_7", "早餐好朋友", "有 7 天記錄早餐", stats.breakfastDays, 7),
        Badge("weigh_4", "量體重", "記錄體重 4 次", stats.weighIns, 4),
        Badge("cheer_1", "打聲招呼", "送出第一個好友互動", stats.interactionsSent, 1),
        Badge("friends_1", "第一位好友", "加入第一位好友", stats.friendCount, 1),
        Badge("streak_14", "兩週習慣", "連續記錄 14 天", stats.bestStreak, 14),
        Badge("entries_100", "記錄達人", "累積 100 筆飲食", stats.totalEntries, 100),
        Badge("quest_7", "任務達人", "有 7 天完成所有每日小任務", stats.questDays, 7),
        Badge("clap_5", "掌聲鼓勵", "幫完成小任務的好友拍拍手 5 次", stats.clapsSent, 5),
        Badge("clap_recv_5", "被拍拍手", "完成小任務後收到好友拍拍手 5 次", stats.clapsReceived, 5),
        Badge("quests_together_5", "小任務好夥伴", "跟好友在同一天都完成每日小任務 5 天", stats.questsTogetherDays, 5),
        Badge("quests_together_run_7", "一起堅持一週", "連續 7 天跟好友一起完成每日小任務", stats.questsTogetherBestRun, 7),
        Badge("cheer_30", "好友啦啦隊", "送出 30 次好友互動", stats.interactionsSent, 30),
        Badge("friends_3", "三五好友", "同時有 3 位好友", stats.friendCount, 3),
        Badge("challenge_1", "一起走完", "和好友走完一次挑戰", stats.challengesFinished, 1),
        Badge("duo_3", "默契搭檔", "和一位好友連續 3 天都有記錄", stats.bestDuoStreak, 3),
        Badge("birthday_1", "生日快樂", "送出第一份生日祝福", stats.birthdayWishesSent, 1),
        Badge("snack_10", "點心小站", "送點心給好友的夥伴 10 次", stats.snacksSent, 10),
        Badge("morning_5", "早安鬧鐘", "預約 5 次早安叫醒", stats.morningCallsSent, 5),
        Badge("care_7", "天天關心", "連續 7 天都有送好友互動", stats.careStreak, 7),
        Badge("friendship_30", "好友滿月", "和一位好友成為好友滿 30 天", stats.longestFriendship, 30),
        Badge("anniv_wish_1", "記得紀念日", "在好友紀念日送出一次祝福", stats.anniversaryWishesSent, 1),
        Badge("group_all_1", "全員到齊", "有一個好友分組全員同一天都記錄", stats.groupAllDays, 1),
        Badge("goal_cheer_3", "小目標啦啦隊", "幫好友的這週小目標加油 3 次", stats.goalCheersSent, 3),
        Badge("holiday_3", "節日小天使", "在聖誕、新年、春節、元宵、端午或中秋送出 3 次祝福", stats.holidayWishesSent, 3),
        Badge("holiday_recv_5", "收到滿滿祝福", "在節日收到好友祝福 5 次", stats.holidayWishesReceived, 5),
        Badge("holiday_kinds_4", "節日收集家", "在 4 種不同的節日送出祝福", stats.holidayKindsSent, 4),
        Badge("holiday_kinds_10", "一年四季都記得你", "在 10 種不同的節日送出祝福", stats.holidayKindsSent, 10),
        Badge("holiday_kinds_20", "節日達人", "在 20 種不同的節日送出祝福", stats.holidayKindsSent, 20),
        Badge("holiday_kinds_25", "節日全勤生", "在 25 種不同的節日送出祝福", stats.holidayKindsSent, 25),
        Badge("holiday_kinds_30", "節日大滿貫", "在 30 種不同的節日送出祝福", stats.holidayKindsSent, 30),
        Badge("holiday_kinds_35", "節日百科全書", "在 35 種不同的節日送出祝福", stats.holidayKindsSent, 35),
        Badge("holiday_recv_kinds_5", "被記得的節日", "在 5 種不同的節日收到好友祝福", stats.holidayKindsReceived, 5),
        Badge("holiday_recv_kinds_10", "一整年都被祝福", "在 10 種不同的節日收到好友祝福", stats.holidayKindsReceived, 10),
        Badge("holiday_recv_kinds_15", "每個節日都有你", "在 15 種不同的節日收到好友祝福", stats.holidayKindsReceived, 15),
        Badge("holiday_recv_kinds_20", "四季都被想著", "在 20 種不同的節日收到好友祝福", stats.holidayKindsReceived, 20),
        Badge("holiday_recv_kinds_25", "節日祝福滿滿", "在 25 種不同的節日收到好友祝福", stats.holidayKindsReceived, 25),
        Badge("holiday_recv_kinds_30", "每個節日都被想起", "在 30 種不同的節日收到好友祝福", stats.holidayKindsReceived, 30),
        Badge("holiday_recv_kinds_35", "一年到頭被祝福", "在 35 種不同的節日收到好友祝福", stats.holidayKindsReceived, 35),
        Badge("team_streak_3", "默契小隊", "挑戰裡連續 3 天全員都完成", stats.bestTeamStreak, 3),
        Badge("mutual_streak_7", "天天惦記", "跟同一位好友連續 7 天互相關心", stats.bestMutualStreak, 7),
        Badge("good_morning_5", "早安使者", "跟好友說 5 次早安", stats.goodMorningsSent, 5),
        Badge("high_five_10", "擊掌達人", "跟好友擊掌 10 次", stats.highFivesSent, 10),
        Badge("hug_5", "抱抱專家", "在好友累了或有壓力時送 5 次抱抱", stats.hugsSent, 5),
        Badge("thanks_10", "謝謝你", "收到好友互動後回謝 10 次", stats.thanksSent, 10),
        Badge("like_10", "按讚高手", "幫好友的餐點或回答按讚 10 次", stats.likesSent, 10),
        Badge("goodnight_5", "晚安小月亮", "跟好友說 5 次晚安", stats.goodnightsSent, 5),
        Badge("same_meal_3", "飯友", "跟好友說「我也吃了」3 次", stats.sameMealsSent, 3),
        Badge("same_answer_3", "心有靈犀", "每日一問和好友回答一樣 3 次", stats.sameAnswers, 3),
        Badge("happy_too_5", "開心果", "好友心情很好時「一起開心」5 次", stats.happyTooSent, 5),
        Badge("eat_well_5", "好好吃飯小隊長", "好友說好餓時提醒「好好吃一餐」5 次", stats.eatWellSent, 5),
        Badge("recommend_5", "美食推薦家", "推薦食物給好友 5 次", stats.recommendsSent, 5),
        Badge("meal_invite_5", "揪飯好夥伴", "揪好友一起吃午餐或晚餐 5 次", stats.mealInvitesSent, 5),
        Badge("walk_3", "散步好夥伴", "週末揪好友一起散步 3 次", stats.walkInvitesSent, 3),
        Badge("fruit_5", "水果小隊", "下午揪好友一起吃水果 5 次", stats.fruitInvitesSent, 5),
        Badge("breathe_3", "深呼吸夥伴", "陪有壓力的好友一起深呼吸 3 次", stats.breathesSent, 3),
        Badge("habit_together_5", "好習慣默契", "跟好友互相揪了同一種好習慣 5 天", stats.habitTogetherDays, 5),
        Badge("habit_all", "好習慣全制霸", "動一動、吃水果、深呼吸、曬太陽、散步、放下手機都揪過好友", stats.habitKindsSent, WeeklyRecap.HABIT_TYPES.size),
        Badge("habit_20", "好習慣領隊", "揪好友一起做好習慣累計 20 次", stats.habitInvitesSent, 20),
        Badge("warm_up_5", "暖暖小隊", "冬天提醒好友穿暖 5 次", stats.warmUpsSent, 5),
        Badge("warm_up_recv_5", "被暖到了", "好友提醒你穿暖 5 次", stats.warmUpsReceived, 5),
        Badge("cool_down_5", "消暑小隊", "夏天提醒好友多喝水消暑 5 次", stats.coolDownsSent, 5),
        Badge("cool_down_recv_5", "被照顧的夏天", "好友提醒你多喝水消暑 5 次", stats.coolDownsReceived, 5),
        Badge("season_care_20", "四季暖心", "提醒好友穿暖或消暑合計 20 次", stats.warmUpsSent + stats.coolDownsSent, 20),
        Badge("good_luck_5", "幸運草使者", "平日早上祝好友順利 5 次", stats.goodLucksSent, 5),
        Badge("good_luck_recv_5", "好運滿滿", "好友祝你順利 5 次", stats.goodLucksReceived, 5),
        Badge("well_done_5", "辛苦你了", "平日傍晚跟好友說「辛苦了」5 次", stats.wellDonesSent, 5),
        Badge("day_care_20", "一整天的關心", "早上祝好友順利、傍晚說辛苦了，合計 20 次", stats.goodLucksSent + stats.wellDonesSent, 20),
        Badge("new_week_4", "週一好夥伴", "週一早上跟好友說「新的一週」4 次", stats.newWeeksSent, 4),
        Badge("new_week_recv_4", "被期待的一週", "好友在週一跟你說「新的一週」4 次", stats.newWeeksReceived, 4),
        Badge("well_done_recv_5", "被體貼的傍晚", "好友跟你說「辛苦了」5 次", stats.wellDonesReceived, 5),
        Badge("veggie_5", "青菜小隊長", "傍晚揪好友多吃一份青菜 5 次", stats.veggiesSent, 5),
        Badge("veggie_recv_5", "被揪吃青菜", "好友揪你多吃青菜 5 次", stats.veggiesReceived, 5),
        Badge("evening_walk_5", "晚風散步團", "平日晚上揪好友飯後散步 5 次", stats.eveningWalksSent, 5),
        Badge("evening_walk_recv_5", "被揪去散步", "好友揪你飯後散步 5 次", stats.eveningWalksReceived, 5),
        Badge("brunch_3", "早午餐好朋友", "週末早上揪好友吃早午餐 3 次", stats.brunchesSent, 3),
        Badge("brunch_recv_3", "被揪吃早午餐", "好友揪你吃早午餐 3 次", stats.brunchesReceived, 3),
        Badge("meal_prep_3", "便當好夥伴", "週日揪好友一起準備下週便當 3 次", stats.mealPrepsSent, 3),
        Badge("meal_prep_recv_3", "被揪備餐", "好友揪你一起準備便當 3 次", stats.mealPrepsReceived, 3),
        Badge("slow_eat_5", "慢食小烏龜", "中午提醒好友慢慢吃 5 次", stats.slowEatsSent, 5),
        Badge("slow_eat_recv_5", "被提醒慢慢吃", "好友提醒你慢慢吃 5 次", stats.slowEatsReceived, 5),
        Badge("cook_3", "週末小廚師", "週末揪好友一起下廚 3 次", stats.cooksSent, 3),
        Badge("cook_recv_3", "被揪下廚", "好友揪你一起下廚 3 次", stats.cooksReceived, 3),
        Badge("stairs_5", "樓梯小隊", "平日上午揪好友走樓梯 5 次", stats.stairsSent, 5),
        Badge("stairs_recv_5", "被揪走樓梯", "好友揪你走樓梯 5 次", stats.stairsReceived, 5),
        Badge("try_new_3", "美食探險家", "週三揪好友試新菜色 3 次", stats.tryNewSent, 3),
        Badge("try_new_recv_3", "被揪去冒險", "好友揪你試新菜色 3 次", stats.tryNewReceived, 3),
        Badge("picnic_3", "野餐籃隊長", "春秋週末揪好友野餐 3 次", stats.picnicsSent, 3),
        Badge("picnic_recv_3", "被揪去野餐", "好友揪你去野餐 3 次", stats.picnicsReceived, 3),
        Badge("warm_soup_5", "熱湯小天使", "冬天傍晚提醒好友喝碗熱湯 5 次", stats.warmSoupsSent, 5),
        Badge("warm_soup_recv_5", "被暖到的冬天", "好友提醒你喝碗熱湯 5 次", stats.warmSoupsReceived, 5),
        Badge("tea_break_5", "午茶小夥伴", "平日下午揪好友喝杯茶 5 次", stats.teaBreaksSent, 5),
        Badge("tea_break_recv_5", "被揪喝茶", "好友揪你喝杯茶 5 次", stats.teaBreaksReceived, 5),
        Badge("bedtime_stretch_5", "好眠伸展隊", "晚上揪好友睡前拉拉筋 5 次", stats.bedtimeStretchesSent, 5),
        Badge("bedtime_stretch_recv_5", "被揪早點休息", "好友揪你睡前拉拉筋 5 次", stats.bedtimeStretchesReceived, 5),
        Badge(
            "goodnight_trio", "晚安三部曲", "跟好友說過晚安、揪過放下手機、也揪過睡前拉拉筋",
            listOf(stats.goodnightsSent, stats.phoneDownsSent, stats.bedtimeStretchesSent).count { it > 0 }, 3,
        ),
        Badge("water_bottle_5", "水壺提醒員", "平日早上提醒好友帶水壺 5 次", stats.waterBottlesSent, 5),
        Badge("water_bottle_recv_5", "被提醒帶水壺", "好友提醒你帶水壺 5 次", stats.waterBottlesReceived, 5),
        Badge("eye_rest_5", "護眼小幫手", "平日上午提醒好友讓眼睛休息 5 次", stats.eyeRestsSent, 5),
        Badge("eye_rest_recv_5", "被提醒休息眼睛", "好友提醒你讓眼睛休息 5 次", stats.eyeRestsReceived, 5),
        Badge("grocery_5", "買菜小幫手", "週末揪好友一起去買菜 5 次", stats.groceriesSent, 5),
        Badge("grocery_recv_5", "被揪去買菜", "好友揪你一起去買菜 5 次", stats.groceriesReceived, 5),
        Badge("rest_day_5", "週日放鬆大使", "週日提醒好友好好放鬆 5 次", stats.restDaysSent, 5),
        Badge("rest_day_recv_5", "被提醒放鬆", "好友在週日提醒你好好放鬆 5 次", stats.restDaysReceived, 5),
        Badge("bento_5", "一起吃便當", "週日晚上約好友隔天一起帶便當 5 次", stats.bentosSent, 5),
        Badge("bento_recv_5", "被揪帶便當", "好友約你一起帶便當 5 次", stats.bentosReceived, 5),
        Badge("posture_5", "坐姿小教練", "平日早上提醒好友坐正、放鬆肩膀 5 次", stats.posturesSent, 5),
        Badge("posture_recv_5", "被提醒坐正", "好友提醒你坐正、放鬆肩膀 5 次", stats.posturesReceived, 5),
        Badge("song_5", "點歌小DJ", "晚上邀好友分享一首歌 5 次", stats.songsSent, 5),
        Badge("song_recv_5", "被邀請分享好歌", "好友邀你分享一首歌 5 次", stats.songsReceived, 5),
        Badge("call_family_5", "家人連線員", "週末提醒好友打給家人 5 次", stats.familyCallsSent, 5),
        Badge("call_family_recv_5", "被提醒想家", "好友提醒你打給家人 5 次", stats.familyCallsReceived, 5),
        Badge("lunch_nap_5", "午休小隊長", "平日中午揪好友午休一下 5 次", stats.lunchNapsSent, 5),
        Badge("lunch_nap_recv_5", "被揪去午休", "好友揪你午休一下 5 次", stats.lunchNapsReceived, 5),
        Badge("sunset_5", "夕陽同好會", "傍晚揪好友看看夕陽 5 次", stats.sunsetsSent, 5),
        Badge("sunset_recv_5", "被揪看天空", "好友揪你看看夕陽 5 次", stats.sunsetsReceived, 5),
        Badge("journal_5", "日記小夥伴", "睡前揪好友寫一句日記 5 次", stats.journalsSent, 5),
        Badge("journal_recv_5", "被揪寫日記", "好友揪你寫一句日記 5 次", stats.journalsReceived, 5),
        Badge("fresh_air_5", "開窗小隊", "早上揪好友開窗透透氣 5 次", stats.freshAirsSent, 5),
        Badge("fresh_air_recv_5", "被揪吸新鮮空氣", "好友揪你開窗透透氣 5 次", stats.freshAirsReceived, 5),
        Badge("tidy_up_5", "整理小幫手", "週末揪好友整理一下 5 次", stats.tidyUpsSent, 5),
        Badge("tidy_up_recv_5", "被揪整理房間", "好友揪你整理一下 5 次", stats.tidyUpsReceived, 5),
        Badge("hobby_5", "興趣推坑王", "週末揪好友做喜歡的事 5 次", stats.hobbiesSent, 5),
        Badge("hobby_recv_5", "被提醒寵自己", "好友揪你做喜歡的事 5 次", stats.hobbiesReceived, 5),
        Badge(
            "kitchen_trio", "廚房三重奏", "揪過好友備餐、下廚，也揪過試新菜色",
            listOf(stats.mealPrepsSent, stats.cooksSent, stats.tryNewSent).count { it > 0 }, 3,
        ),
        Badge(
            "kitchen_recv_trio", "被揪進廚房", "收過好友的一起備餐、一起下廚和揪試新菜",
            listOf(stats.mealPrepsReceived, stats.cooksReceived, stats.tryNewReceived).count { it > 0 }, 3,
        ),
        Badge(
            "move_five", "一起動起來", "揪過好友散步、飯後散步、動一動、走樓梯和曬太陽",
            listOf(stats.walkInvitesSent, stats.eveningWalksSent, stats.stretchInvitesSent, stats.stairsSent, stats.sunshinesSent).count { it > 0 }, 5,
        ),
        Badge(
            "seasons_recv_trio", "冷暖都有人記得", "收過好友的穿暖一點、消暑提醒和喝碗熱湯",
            listOf(stats.warmUpsReceived, stats.coolDownsReceived, stats.warmSoupsReceived).count { it > 0 }, 3,
        ),
        Badge(
            "move_recv_four", "好友帶我動起來", "收過好友的動一動、飯後散步、走樓梯和曬太陽",
            listOf(stats.stretchesReceived, stats.eveningWalksReceived, stats.stairsReceived, stats.sunshinesReceived).count { it > 0 }, 4,
        ),
        Badge(
            "rest_recv_trio", "被哄著好好休息", "收過好友的放下手機、睡前拉拉筋和一起深呼吸",
            listOf(stats.phoneDownsReceived, stats.bedtimeStretchesReceived, stats.breathesReceived).count { it > 0 }, 3,
        ),
        Badge(
            "meal_recv_four", "被揪好好吃飯", "收過好友的揪早午餐、揪野餐、慢慢吃和揪吃青菜",
            listOf(stats.brunchesReceived, stats.picnicsReceived, stats.slowEatsReceived, stats.veggiesReceived).count { it > 0 }, 4,
        ),
        Badge(
            "cheer_recv_trio", "一路被打氣", "收過好友的祝你順利、辛苦了和新的一週加油",
            listOf(stats.goodLucksReceived, stats.wellDonesReceived, stats.newWeeksReceived).count { it > 0 }, 3,
        ),
        Badge(
            "cheer_sent_trio", "一路幫你打氣", "送過好友祝你順利、辛苦了和新的一週加油",
            listOf(stats.goodLucksSent, stats.wellDonesSent, stats.newWeeksSent).count { it > 0 }, 3,
        ),
        Badge(
            "seasons_sent_trio", "冷暖都替你想到", "送過好友穿暖一點、消暑提醒和喝碗熱湯",
            listOf(stats.warmUpsSent, stats.coolDownsSent, stats.warmSoupsSent).count { it > 0 }, 3,
        ),
        Badge(
            "meal_sent_four", "揪你好好吃飯", "揪過好友吃早午餐、去野餐、慢慢吃和吃青菜",
            listOf(stats.brunchesSent, stats.picnicsSent, stats.slowEatsSent, stats.veggiesSent).count { it > 0 }, 4,
        ),
        Badge(
            "rest_sent_trio", "哄你好好休息", "送過好友放下手機、睡前拉拉筋和一起深呼吸",
            listOf(stats.phoneDownsSent, stats.bedtimeStretchesSent, stats.breathesSent).count { it > 0 }, 3,
        ),
        Badge(
            "eye_care_trio", "眼睛保養師", "提醒過好友讓眼睛休息、放下手機和出去曬太陽",
            listOf(stats.eyeRestsSent, stats.phoneDownsSent, stats.sunshinesSent).count { it > 0 }, 3,
        ),
        Badge(
            "eye_care_recv_trio", "眼睛被照顧著", "收過好友的讓眼睛休息、放下手機和曬太陽提醒",
            listOf(stats.eyeRestsReceived, stats.phoneDownsReceived, stats.sunshinesReceived).count { it > 0 }, 3,
        ),
        Badge(
            "grocery_to_table", "從買菜到上桌", "揪過好友一起買菜、一起備餐和一起下廚",
            listOf(stats.groceriesSent, stats.mealPrepsSent, stats.cooksSent).count { it > 0 }, 3,
        ),
        Badge(
            "grocery_to_table_recv", "一起從菜市場到餐桌", "收過好友揪你一起買菜、一起備餐和一起下廚",
            listOf(stats.groceriesReceived, stats.mealPrepsReceived, stats.cooksReceived).count { it > 0 }, 3,
        ),
        Badge(
            "slow_weekend", "週末慢活家", "揪過好友吃早午餐、一起買菜，也在週日提醒好友好好放鬆",
            listOf(stats.brunchesSent, stats.groceriesSent, stats.restDaysSent).count { it > 0 }, 3,
        ),
        Badge(
            "slow_weekend_recv", "被陪著慢慢過週末", "收過好友揪你吃早午餐、一起買菜，也被提醒週日好好放鬆",
            listOf(stats.brunchesReceived, stats.groceriesReceived, stats.restDaysReceived).count { it > 0 }, 3,
        ),
        Badge(
            "joy_four", "快樂製造機", "跟好友分享過好事、一起開心、拍拍手，也給過抱抱",
            listOf(stats.goodThingsSent, stats.happyTooSent, stats.clapsSent, stats.hugsSent).count { it > 0 }, 4,
        ),
        Badge(
            "joy_recv_trio", "被快樂包圍", "收過好友分享的好事、拍拍手和抱抱",
            listOf(stats.goodThingsReceived, stats.clapsReceived, stats.hugsReceived).count { it > 0 }, 3,
        ),
        Badge(
            "week_prep", "一週準備好了", "揪過好友一起買菜、一起備餐，也約好友帶便當",
            listOf(stats.groceriesSent, stats.mealPrepsSent, stats.bentosSent).count { it > 0 }, 3,
        ),
        Badge(
            "week_prep_recv", "被照顧好一整週", "收過好友揪你買菜、備餐，也被約一起帶便當",
            listOf(stats.groceriesReceived, stats.mealPrepsReceived, stats.bentosReceived).count { it > 0 }, 3,
        ),
        Badge(
            "desk_care_four", "上班族保健員", "提醒過好友坐正、讓眼睛休息、走走樓梯，也揪過喝杯茶",
            listOf(stats.posturesSent, stats.eyeRestsSent, stats.stairsSent, stats.teaBreaksSent).count { it > 0 }, 4,
        ),
        Badge(
            "desk_care_recv_four", "上班也被照顧", "收過好友提醒你坐正、讓眼睛休息、走走樓梯和喝杯茶",
            listOf(stats.posturesReceived, stats.eyeRestsReceived, stats.stairsReceived, stats.teaBreaksReceived).count { it > 0 }, 4,
        ),
        Badge(
            "evening_four", "晚上好時光", "晚上跟好友分享過小確幸、交換過歌、揪過散步，也說過晚安",
            listOf(stats.goodThingsSent, stats.songsSent, stats.eveningWalksSent, stats.goodnightsSent).count { it > 0 }, 4,
        ),
        Badge(
            "evening_recv_four", "晚上有人陪", "收過好友的小確幸邀請、分享歌邀請、散步邀約和睡前拉筋邀請",
            listOf(stats.goodThingsReceived, stats.songsReceived, stats.eveningWalksReceived, stats.bedtimeStretchesReceived).count { it > 0 }, 4,
        ),
        Badge(
            "weekend_heart_four", "週末暖心人", "週末提醒過好友打給家人、好好放鬆、吃頓早午餐，也揪過去買菜",
            listOf(stats.familyCallsSent, stats.restDaysSent, stats.brunchesSent, stats.groceriesSent).count { it > 0 }, 4,
        ),
        Badge(
            "weekend_heart_recv_four", "週末被惦記", "收過好友提醒你打給家人、好好放鬆、吃早午餐和去買菜",
            listOf(stats.familyCallsReceived, stats.restDaysReceived, stats.brunchesReceived, stats.groceriesReceived).count { it > 0 }, 4,
        ),
        Badge(
            "midday_trio", "午間充電站", "中午揪過好友慢慢吃、午休一下，也揪過喝杯茶",
            listOf(stats.slowEatsSent, stats.lunchNapsSent, stats.teaBreaksSent).count { it > 0 }, 3,
        ),
        Badge(
            "midday_recv_trio", "中午被照顧", "收過好友揪你慢慢吃、午休一下和喝杯茶",
            listOf(stats.slowEatsReceived, stats.lunchNapsReceived, stats.teaBreaksReceived).count { it > 0 }, 3,
        ),
        Badge(
            "outdoor_four", "戶外好夥伴", "揪過好友曬太陽、看夕陽、飯後散步，也揪過去野餐",
            listOf(stats.sunshinesSent, stats.sunsetsSent, stats.eveningWalksSent, stats.picnicsSent).count { it > 0 }, 4,
        ),
        Badge(
            "outdoor_recv_four", "被揪去戶外", "收過好友揪你曬太陽、看夕陽、散步和野餐",
            listOf(stats.sunshinesReceived, stats.sunsetsReceived, stats.eveningWalksReceived, stats.picnicsReceived).count { it > 0 }, 4,
        ),
        Badge(
            "bedtime_four", "好眠四步曲", "睡前揪過好友寫一句日記、放下手機、拉拉筋，也說過晚安",
            listOf(stats.journalsSent, stats.phoneDownsSent, stats.bedtimeStretchesSent, stats.goodnightsSent).count { it > 0 }, 4,
        ),
        Badge(
            "bedtime_recv_four", "睡前被陪著", "收過好友揪你寫日記、放下手機、拉拉筋和深呼吸",
            listOf(stats.journalsReceived, stats.phoneDownsReceived, stats.bedtimeStretchesReceived, stats.breathesReceived).count { it > 0 }, 4,
        ),
        Badge(
            "morning_fresh_four", "清爽早晨", "早上揪過好友開窗透透氣、帶水壺、暖身，也說過早安",
            listOf(stats.freshAirsSent, stats.waterBottlesSent, stats.warmUpsSent, stats.goodMorningsSent).count { it > 0 }, 4,
        ),
        Badge(
            "morning_fresh_recv_four", "早上被叫醒", "收過好友揪你開窗、帶水壺、暖身和祝你好運",
            listOf(stats.freshAirsReceived, stats.waterBottlesReceived, stats.warmUpsReceived, stats.goodLucksReceived).count { it > 0 }, 4,
        ),
        Badge(
            "home_reset_trio", "週末居家整頓", "揪過好友整理一下、一起下廚，也一起備餐",
            listOf(stats.tidyUpsSent, stats.cooksSent, stats.mealPrepsSent).count { it > 0 }, 3,
        ),
        Badge(
            "home_reset_recv_trio", "家裡也被照顧", "收過好友揪你整理一下、一起下廚和備餐",
            listOf(stats.tidyUpsReceived, stats.cooksReceived, stats.mealPrepsReceived).count { it > 0 }, 3,
        ),
        Badge(
            "me_time_trio", "寵自己小組", "揪過好友做喜歡的事、好好放鬆，也分享過一首歌",
            listOf(stats.hobbiesSent, stats.restDaysSent, stats.songsSent).count { it > 0 }, 3,
        ),
        Badge(
            "me_time_recv_trio", "被提醒對自己好", "收過好友揪你做喜歡的事、好好放鬆和分享一首歌",
            listOf(stats.hobbiesReceived, stats.restDaysReceived, stats.songsReceived).count { it > 0 }, 3,
        ),
        Badge(
            "hydration_trio", "補水三寶", "提醒過好友喝水、帶水壺，也揪過好友喝杯茶",
            listOf(stats.waterRemindersSent, stats.waterBottlesSent, stats.teaBreaksSent).count { it > 0 }, 3,
        ),
        Badge("kinds_15", "關心百寶箱", "用 15 種不同的方式關心好友", stats.interactionKindsSent, 15),
        Badge("kinds_recv_10", "被滿滿關心", "收過好友 10 種不同的關心", stats.interactionKindsReceived, 10),
        Badge("good_thing_5", "小確幸分享家", "晚上邀好友分享好事 5 次", stats.goodThingsSent, 5),
        Badge("good_thing_recv_5", "收集小確幸", "好友邀你分享好事 5 次", stats.goodThingsReceived, 5),
        Badge("sunshine_5", "曬太陽小隊", "平日中午揪好友出去曬太陽 5 次", stats.sunshinesSent, 5),
        Badge("phone_down_5", "早睡小隊", "晚上揪好友一起放下手機 5 次", stats.phoneDownsSent, 5),
        Badge("stretch_5", "伸展小隊長", "平日下午揪好友起來動一動 5 次", stats.stretchInvitesSent, 5),
        Badge("visit_10", "串門子達人", "帶夥伴去拜訪好友 10 次", stats.visitsSent, 10),
        Badge("poke_10", "記錄小鬧鐘", "戳好友提醒記錄 10 次", stats.pokesSent, 10),
        Badge("water_10", "喝水提醒員", "提醒好友喝水 10 次", stats.waterRemindersSent, 10),
        Badge("badge_cheer_3", "恭喜達人", "恭喜好友解鎖新徽章 3 次", stats.badgeCheersSent, 3),
        Badge("invited_5", "人氣飯友", "收到好友揪吃飯或散步 5 次", stats.invitesReceived, 5),
        Badge("snack_recv_5", "夥伴好開心", "夥伴收到好友送的點心 5 次", stats.snacksReceived, 5),
        Badge("visit_recv_10", "熱鬧小屋", "好友的夥伴來串門子 10 次", stats.visitsReceived, 10),
        Badge("weekend_5", "週末祝福使者", "週五傍晚祝好友週末愉快 5 次", stats.weekendWishesSent, 5),
        Badge("weekend_recv_5", "被祝福的週末", "收到好友的週末祝福 5 次", stats.weekendWishesReceived, 5),
        Badge("hug_recv_5", "被暖暖抱住", "收到好友的抱抱 5 次", stats.hugsReceived, 5),
        Badge("fruit_recv_5", "水果被惦記", "好友揪你吃水果 5 次", stats.fruitInvitesReceived, 5),
        Badge("breathe_recv_3", "被溫柔陪伴", "有壓力時收到好友陪你深呼吸 3 次", stats.breathesReceived, 3),
        Badge("habit_recv_20", "好習慣好夥伴", "好友揪你一起做好習慣累計 20 次", stats.habitInvitesReceived, 20),
        Badge("sunshine_recv_5", "被陽光照顧", "好友揪你午休曬太陽 5 次", stats.sunshinesReceived, 5),
        Badge("phone_down_recv_5", "被催早睡", "好友揪你早點放下手機 5 次", stats.phoneDownsReceived, 5),
        Badge("stretch_recv_5", "被揪著動一動", "好友揪你起來動一動 5 次", stats.stretchesReceived, 5),
        Badge("thanks_recv_10", "暖心好友", "你的關心被好友回謝 10 次", stats.thanksReceived, 10),
        Badge("cheer_recv_10", "被大家打氣", "收到好友的加油或抱抱 10 次", stats.cheersReceived, 10),
        Badge("received_30", "被愛滿滿", "收到好友的關心 30 次", stats.received, 30),
        Badge("ask_5", "好奇寶寶", "「問問」好友今日一問的答案 5 次", stats.asksSent, 5),
        Badge("answer_7", "每日一問常客", "回答 7 天每日一問", stats.answerDays, 7),
        Badge("challenge_cheer_5", "挑戰啦啦隊", "幫一起挑戰的好友加油 5 次", stats.challengeCheersSent, 5),
        Badge("year_thanks_3", "感恩的心", "年末向好友說「謝謝今年」3 次", stats.yearThanksSent, 3),
        Badge("year_thanks_recv_3", "被感謝的一年", "年末收到好友的「謝謝今年」3 次", stats.yearThanksReceived, 3),
        Badge("hello_3", "重新聯絡", "主動跟好久沒互動的好友打招呼 3 次", stats.hellosSent, 3),
        Badge("cheers_5", "喝水夥伴", "和好友一起喝水達標並乾杯 5 次", stats.waterCheersSent, 5),
        Badge("sticker_10", "貼圖達人", "在聊天傳 10 張夥伴貼圖", stats.stickersSent, 10),
        Badge("emoji_reply_10", "秒回表情", "在聊天用表情回覆好友 10 次", stats.emojiRepliesSent, 10),
        Badge("meals_7", "好好吃飯", "有 7 天早午晚餐都有記錄", stats.threeMealDays, 7),
        Badge("streak_30", "一個月", "連續記錄 30 天", stats.bestStreak, 30),
        Badge("weigh_12", "穩定追蹤", "記錄體重 12 次", stats.weighIns, 12),
        Badge("days_100", "百日紀錄", "累積記錄 100 天", stats.totalLoggedDays, 100),
        Badge("cheer_100", "暖心朋友", "送出 100 次好友互動", stats.interactionsSent, 100),
        Badge("friends_8", "熱鬧小隊", "同時有 8 位好友", stats.friendCount, 8),
        Badge("challenge_5", "挑戰常客", "和好友走完 5 次挑戰", stats.challengesFinished, 5),
        Badge("duo_14", "最佳拍檔", "和一位好友連續 14 天都有記錄", stats.bestDuoStreak, 14),
        Badge("duo_30", "形影不離", "和一位好友連續 30 天都有記錄", stats.bestDuoStreak, 30),
        Badge("streak_100", "百日不間斷", "連續記錄 100 天", stats.bestStreak, 100),
        Badge("meals_30", "三餐規律", "有 30 天早午晚餐都有記錄", stats.threeMealDays, 30),
        Badge("answer_30", "每日一問達人", "回答 30 天每日一問", stats.answerDays, 30),
        Badge("friendship_100", "百日之交", "和一位好友成為好友滿 100 天", stats.longestFriendship, 100),
        Badge("days_365", "一整年", "累積記錄 365 天", stats.totalLoggedDays, 365),
    )

    /** 最長連續天數。 */
    fun longestRun(days: Set<Long>): Int {
        var best = 0
        for (d in days) {
            if (d - 1 in days) continue // 只從每段的第一天開始數
            var len = 1
            while (d + len in days) len++
            if (len > best) best = len
        }
        return best
    }

    /**
     * 跟上次記住的已解鎖徽章比，找出新解鎖的。
     * [seen] 是 null 代表第一次檢查：先記住現況，不通知（避免一次跳一堆舊徽章）。
     */
    fun newlyUnlocked(badges: List<Badge>, seen: Set<String>?): List<Badge> =
        if (seen == null) emptyList() else badges.filter { it.unlocked && it.id !in seen }
}
