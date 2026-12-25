package app.fitbite.core.domain

import kotlin.random.Random

/** 好友代碼：6 碼，避開容易看錯的 0/O、1/I/L。 */
object FriendCode {
    private const val ALPHABET = "23456789ABCDEFGHJKMNPQRSTUVWXYZ"
    const val LENGTH = 6

    fun generate(random: Random = Random.Default): String =
        buildString { repeat(LENGTH) { append(ALPHABET[random.nextInt(ALPHABET.length)]) } }

    /** 使用者輸入的代碼：去空白與連字號、轉大寫；不合法回 null。 */
    fun normalize(input: String): String? {
        val code = input.uppercase().filterNot { it.isWhitespace() || it == '-' }
        return code.takeIf { c -> c.length == LENGTH && c.all { it in ALPHABET } }
    }

    private val TOKEN = Regex("(?<![A-Za-z0-9])([A-Za-z0-9]{3}[ -]?[A-Za-z0-9]{3})(?![A-Za-z0-9])")

    /** 從整段貼上的訊息（例如朋友從 LINE 傳來的邀請）找出代碼；找不到回 null。 */
    fun extract(text: String): String? {
        normalize(text)?.let { return it }
        return TOKEN.findAll(text).mapNotNull { normalize(it.value) }.lastOrNull()
    }

    private const val QR_PREFIX = "fitbite:friend:"

    /** 面對面加好友時 QR code 的內容。 */
    fun qrPayload(code: String): String = QR_PREFIX + code

    /** 從掃到的內容取出代碼；也接受直接掃到 6 碼代碼。 */
    fun fromQr(text: String?): String? {
        val raw = text?.trim() ?: return null
        return normalize(if (raw.startsWith(QR_PREFIX, ignoreCase = true)) raw.substring(QR_PREFIX.length) else raw)
    }
}

/** 兩人好友關係的文件 ID：兩個 uid 排序後以底線相接，雙方算出來一樣。 */
fun friendshipId(a: String, b: String): String = if (a < b) "${a}_$b" else "${b}_$a"

/** 好友看得到的狀態。刻意不含體重、熱量等數字。 */
data class FriendStatus(
    val uid: String,
    val name: String,
    val mascot: String,
    val petLevel: Int,
    val streak: Int,
    /** 最後一次有記錄的日子（epoch day）。 */
    val lastLoggedDay: Long?,
    /** 喝水達標的日子（epoch day）。 */
    val waterDoneDay: Long?,
    /** 對方暫停分享狀態時，只顯示名稱與夥伴。 */
    val paused: Boolean = false,
    /** 今天的心情（Mood 名稱）與設定的日子。 */
    val mood: String? = null,
    val moodDay: Long? = null,
    /** 對方自己選擇分享的今天餐點名稱（不含熱量）。 */
    val meals: List<String> = emptyList(),
    val mealsDay: Long? = null,
    /** 成為好友的日子（epoch day），來自 friendships.since。 */
    val friendSinceDay: Long? = null,
    /** 今日一問的回答與回答的日子。 */
    val answer: String? = null,
    val answerDay: Long? = null,
    /** 對方 App 最後一次同步狀態的時間（毫秒）。 */
    val updatedAtMillis: Long? = null,
    /** 生日（MM-DD，不含年份）。 */
    val birthday: String? = null,
    /** 最近解鎖的成就徽章名稱與解鎖的日子。 */
    val badge: String? = null,
    val badgeDay: Long? = null,
    /** 這週的小目標（WeekGoal 名稱）與設定的日子。 */
    val weekGoal: String? = null,
    val weekGoalDay: Long? = null,
    /** 每日小任務全部完成的日子（epoch day）。 */
    val questsDay: Long? = null,
) {
    /** 今天的每日小任務都完成了（暫停分享時不顯示）。 */
    fun questsDoneOn(today: Long): Boolean = !paused && questsDay == today

    /** 這週的小目標（暫停分享時不顯示）。 */
    fun weekGoalOn(today: Long): WeekGoal? = if (paused) null else WeekGoal.current(weekGoal, weekGoalDay, today)

    /** 今天解鎖的徽章名稱（暫停分享時不顯示）。 */
    fun badgeOn(today: Long): String? =
        if (paused || badgeDay != today) null else badge?.takeIf { it.isNotBlank() }

    fun answerOn(today: Long): String? =
        if (paused || answerDay != today) null else answer?.takeIf { it.isNotBlank() }

    fun mealsOn(today: Long): List<String> = if (paused || mealsDay != today) emptyList() else meals

    fun moodOn(today: Long): Mood? = if (paused) null else Mood.today(mood, moodDay, today)

    fun loggedOn(today: Long): Boolean = lastLoggedDay == today
    fun waterDoneOn(today: Long): Boolean = waterDoneDay == today

    /** App 看得出來的小目標今天做到了沒：喝夠水看喝水達標；其他習慣不猜。 */
    fun goalDoneOn(today: Long): Boolean = when (weekGoalOn(today)) {
        WeekGoal.WATER -> waterDoneOn(today)
        else -> false
    }

    /** 好友今天的狀態一句話，例如「今天記錄了 · 連續 12 天 · 喝水達標」。 */
    fun summary(today: Long): String {
        if (paused) return "暫停分享中"
        val parts = mutableListOf<String>()
        parts += if (loggedOn(today)) "今天記錄了" else "今天還沒記錄"
        // 連續天數以對方最後記錄日為準；超過一天休息日沒記就不算連續。
        val activeStreak = if (Streak.stillActive(lastLoggedDay, today)) streak else 0
        if (activeStreak > 0) parts += "連續 $activeStreak 天"
        if (waterDoneOn(today)) parts += "喝水達標"
        if (questsDoneOn(today)) parts += "小任務完成 ✅"
        moodOn(today)?.let { parts += "心情 ${it.emoji} ${it.label}" }
        weekGoalOn(today)?.let { parts += "小目標 ${it.text}" + if (goalDoneOn(today)) " ✓" else "" }
        return parts.joinToString(" · ")
    }
}

/** 朋友之間可以送的互動。每種對同一個朋友一天限送一次，避免洗版。 */
enum class FriendInteraction(val label: String, val message: String) {
    CHEER("加油", "幫你加油！"),
    /** 好友這週設了小目標時才出現（WeekGoal）。 */
    GOAL_CHEER("小目標加油", "幫你這週的小目標加油 🌱"),
    CHALLENGE_CHEER("挑戰加油", "我們的挑戰今天也一起打勾吧 💪"),
    POKE("戳一下", "戳了你一下：今天記得記錄喔"),
    WATER("喝水", "提醒你起來喝杯水"),
    VISIT("拜訪", "帶著夥伴來找你玩"),
    HIGH_FIVE("擊掌", "跟你擊掌，恭喜連續記錄！"),
    HUG("抱抱", "給你一個抱抱，辛苦了"),
    /** 好友分享了今天的餐點時才出現。只誇「有好好吃飯」，不評論份量或熱量。 */
    MEAL_LIKE("讚餐點", "看到你今天的餐點，有好好吃飯真棒！"),
    /** 好友回答了今日一問時才出現。 */
    ANSWER_LIKE("讚回答", "覺得你今天的回答很讚！"),
    /** 你回答了今日一問、好友還沒回答時才出現（DailyQuestion.canAsk）。 */
    ASK_ANSWER("問問你", "我回答今天的每日一問了，好想知道你的答案 💭"),
    /** 從最近吃過的食物挑一道推薦給好友；從好友卡選單送，不出現在建議按鈕裡。 */
    RECOMMEND("推薦食物", "推薦你一道食物"),
    /** 兩人今天分享的餐點有一樣的東西時才出現（由好友卡另外加按鈕）。 */
    SAME_MEAL("我也吃了", "今天跟你吃了一樣的東西，好有默契！"),
    /** 好友今天生日時才出現。 */
    BIRTHDAY("生日快樂", "祝你生日快樂 🎂"),
    /** 送好友的夥伴一份小點心（PetSnack）；從好友卡選單送。 */
    SNACK("送點心", "送你的夥伴一份點心"),
    /** 預約隔天早上叫好友起床吃早餐（MorningCall）；從好友卡選單送。 */
    MORNING("叫你吃早餐", "叫你起床吃早餐囉 ☀️ 早餐要好好吃"),
    /** 好友再記錄一天就到連續里程碑時才出現（FriendSquad.nearMilestoneOf）。 */
    ALMOST("快到了", "再記錄一天就到連續里程碑了，幫你加油 🔥"),
    /** 上午 10 點到中午 1 點，揪好友中午一起吃得清爽一點。 */
    LUNCH("揪午餐", "中午一起吃清爽一點吧 🥗"),
    /** 傍晚 5 點到 8 點，揪好友晚餐好好吃、慢慢吃。 */
    DINNER("揪晚餐", "晚餐一起好好吃、慢慢吃吧 🍲"),
    /** 早上 6 點到 10 點，跟好友說聲早安。 */
    GOOD_MORNING("說早安", "早安 ☀️ 今天也一起好好吃飯"),
    /** 晚上 9 點到 12 點，跟好友說晚安、提醒早點睡。 */
    GOODNIGHT("說晚安", "今天辛苦了，早點休息，晚安 🌙"),
    /** 週末白天（早上 8 點到下午 5 點），揪好友出去走走。 */
    WEEKEND_WALK("揪散步", "週末一起出去走走吧 🚶"),
    /** 週日下午到晚上，謝謝好友這一週的陪伴。 */
    WEEK_THANKS("謝謝這週", "謝謝你這週的陪伴，下週也一起加油 💛"),
    /** 好友今天解鎖新徽章時才出現。 */
    BADGE_CHEER("恭喜徽章", "恭喜你解鎖新徽章 🏅"),
    /** 你和好友今天都喝水達標時才出現（由好友卡另外加按鈕）。 */
    WATER_CHEERS("乾杯", "今天我們都喝夠水了，乾杯 🥤"),
    /** 送好友今天的打氣句（DailyQuote）；從好友卡選單送。 */
    QUOTE("送打氣句", "送你一句打氣的話"),
    /** 好友今天心情「很棒」時才出現。 */
    HAPPY_TOO("一起開心", "看到你今天心情很好，我也跟著開心 😊"),
    /** 好友今天說「好餓」時才出現：鼓勵好好吃一餐，不叫人忍。 */
    EAT_WELL("好好吃一餐", "肚子餓就好好吃一餐吧，記得吃飽 🍙"),
    /** 好友生日前 1–3 天才出現。 */
    BIRTHDAY_SOON("預祝生日", "你的生日快到了，先預祝生日快樂 🎁"),
    /** 好友紀念日（第 7、30、100… 天或滿週年）當天才出現。 */
    ANNIVERSARY("紀念日快樂", "今天是我們的好友紀念日，謝謝你一直都在 🎉"),
    /** 12/24、12/25 才出現。 */
    XMAS("聖誕快樂", "祝你聖誕快樂 🎄"),
    /** 12/31、1/1 才出現。 */
    NEW_YEAR("新年快樂", "新年快樂，新的一年也一起加油 🎊"),
    /** 農曆除夕到初三才出現。 */
    LUNAR_NEW_YEAR("新春快樂", "新春快樂，祝你新的一年健康順利 🧧"),
    /** 元宵節當天（農曆正月十五）。 */
    LANTERN("元宵快樂", "元宵節快樂，祝你今年事事圓滿 🏮"),
    /** 端午節當天（農曆五月初五）。 */
    DRAGON_BOAT("端午安康", "端午節快樂，祝你平安健康 🐉"),
    /** 中秋節當天（農曆八月十五）。 */
    MID_AUTUMN("中秋快樂", "中秋節快樂，今晚一起看看月亮吧 🌕"),
    /** 4/4 兒童節：今天也當個快樂的小孩。 */
    CHILDREN_DAY("兒童節快樂", "兒童節快樂，今天也當個開心的小孩 🎈"),
    /** 3/22 世界水資源日：一起多喝一杯水。 */
    WATER_DAY("世界水日快樂", "今天是世界水資源日，一起多喝一杯水吧 💧"),
    /** 4/7 世界衛生日：今天一起好好照顧自己。 */
    HEALTH_DAY("世界衛生日", "今天是世界衛生日，一起好好照顧自己 💚"),
    /** 9/28 教師節：謝謝好友常常教自己新東西。 */
    TEACHERS_DAY("教師節快樂", "教師節快樂，謝謝你常常教我好方法 📚"),

    /** 7/30 國際友誼日：謝謝好友一直在。 */
    FRIENDSHIP_DAY("友誼日快樂", "友誼日快樂，謝謝你一直陪我好好吃飯 🤝"),

    /** 10/16 世界糧食日：一起珍惜每一餐。 */
    FOOD_DAY("世界糧食日", "世界糧食日，一起珍惜每一餐、好好吃飯 🌾"),

    /** 9/29 世界心臟日：一起照顧心臟、輕鬆動一動。 */
    HEART_DAY("世界心臟日", "世界心臟日，一起照顧好心臟，今天輕鬆走走吧 ❤️"),

    /** 11/13 世界善待日：對朋友、也對自己溫柔一點。 */
    KINDNESS_DAY("世界善待日", "世界善待日，今天也要對自己溫柔一點喔 🌼"),

    /** 3/20 國際幸福日：分享一件讓自己開心的小事。 */
    HAPPINESS_DAY("國際幸福日", "國際幸福日，今天也找一件讓自己開心的小事吧 😊"),

    /** 10 月第一個週五 世界微笑日：送好友一個微笑。 */
    SMILE_DAY("世界微笑日", "世界微笑日，送你一個大大的微笑 🙂"),

    /** 6/21 國際瑜伽日：一起伸展、深呼吸。 */
    YOGA_DAY("國際瑜伽日", "國際瑜伽日，今天一起伸展一下、深呼吸吧 🧘‍♀️"),

    /** 10 月第二個週四 世界視覺日：提醒好友照顧眼睛。 */
    SIGHT_DAY("世界視覺日", "世界視覺日，今天記得讓眼睛多休息、看看遠方 👓"),

    /** 3 月春分前的週五 世界睡眠日：揪好友今晚早點睡。 */
    SLEEP_DAY("世界睡眠日", "世界睡眠日，今晚一起早點睡、好好休息吧 💤"),

    /** 5 月第一個週日 世界大笑日：分享一件讓你笑出來的事。 */
    LAUGHTER_DAY("世界大笑日", "世界大笑日，今天一起大笑一下吧 😆"),

    /** 6/3 世界自行車日：揪好友騎騎車、動一動。 */
    BIKE_DAY("世界自行車日", "世界自行車日，有空一起去騎騎車吧 🚲"),

    /** 6/5 世界環境日：一起帶環保杯、少一點浪費。 */
    ENVIRONMENT_DAY("世界環境日", "世界環境日，今天一起帶環保杯、少用一次性餐具吧 🌱"),

    /** 6/8 世界海洋日：一起少用一根吸管。 */
    OCEAN_DAY("世界海洋日", "世界海洋日，今天喝飲料一起不用吸管吧 🌊"),

    /** 4/23 世界閱讀日：睡前放下手機，一起看幾頁書。 */
    BOOK_DAY("世界閱讀日", "世界閱讀日，今晚放下手機一起看幾頁書吧 📖"),

    /** 11/14 世界糖尿病日：今天一起把一杯含糖飲料換成白開水。 */
    DIABETES_DAY("世界糖尿病日", "世界糖尿病日，今天一起喝杯白開水代替含糖飲料吧 💙"),

    /** 10/10 世界心理健康日：問候彼此最近好不好。 */
    MENTAL_HEALTH_DAY("世界心理健康日", "世界心理健康日，最近還好嗎？累了就休息一下，我在這裡 🫶"),

    /** 11/21 世界問候日：跟好友打聲招呼。 */
    HELLO_DAY("世界問候日", "世界問候日，跟你說聲哈囉，今天也辛苦了 👋"),

    /** 9/21 世界感恩日：謝謝好友一直陪著。 */
    GRATITUDE_DAY("世界感恩日", "世界感恩日，謝謝你一直陪著我 🙏"),

    /** 10/4 世界動物日：幫彼此的夥伴問聲好。 */
    ANIMAL_DAY("世界動物日", "世界動物日，幫我跟你的夥伴問聲好 🐾"),

    /** 5/15 國際家庭日：祝好友和家人都好。 */
    FAMILY_DAY("國際家庭日", "國際家庭日，祝你和家人都平安健康 🏡"),

    /** 12/5 國際志工日：謝謝彼此平常的小小幫忙。 */
    VOLUNTEER_DAY("國際志工日", "國際志工日，謝謝你平常總是幫大家 🤲"),

    /** 5/21 國際茶日：一起泡杯無糖茶、慢慢喝。 */
    TEA_DAY("國際茶日", "國際茶日，一起泡杯無糖好茶慢慢喝 🍵"),

    /** 11/1 世界蔬食日：今天一起多吃一份蔬菜。 */
    VEG_DAY("世界蔬食日", "世界蔬食日，今天一起多吃一份蔬菜吧 🥦"),

    /** 1/21 國際擁抱日：送好友一個大大的擁抱。 */
    HUG_DAY("國際擁抱日", "國際擁抱日，送你一個大大的擁抱 🫂"),

    /** 7/3 國際無塑袋日：一起帶環保袋出門。 */
    BAG_FREE_DAY("國際無塑袋日", "國際無塑袋日，今天一起帶環保袋出門吧 🛍️"),

    /** 5/20 世界蜜蜂日：謝謝勤勞的小蜜蜂，一起吃點蔬果。 */
    BEE_DAY("世界蜜蜂日", "世界蜜蜂日，今天一起多吃一份蔬果，謝謝小蜜蜂 🐝"),

    /** 4/29 國際舞蹈日：放首歌一起動一動。 */
    DANCE_DAY("國際舞蹈日", "國際舞蹈日，放首喜歡的歌一起跳一下吧 💃"),

    /** 6/18 國際野餐日：帶點簡單的食物，到戶外坐坐。 */
    PICNIC_DAY("國際野餐日", "國際野餐日，找塊草地一起坐坐、吃點東西吧 🧺"),

    /** 8/8 父親節：一起跟照顧我們的家人說聲謝謝。 */
    FATHERS_DAY("父親節", "父親節，今天一起跟照顧我們的家人說聲謝謝吧 👔"),

    /** 5 月第二個週日 母親節：一起跟照顧我們的家人說聲謝謝。 */
    MOTHERS_DAY("母親節", "母親節，今天一起跟照顧我們的家人說聲謝謝吧 💐"),

    /** 8/19 世界攝影日：拍一張今天的小風景。 */
    PHOTO_DAY("世界攝影日", "世界攝影日，一起拍一張今天看到的小風景吧 📷"),

    /** 7/17 世界表情符號日：用一個表情說說今天的心情。 */
    EMOJI_DAY("世界表情符號日", "世界表情符號日，用一個表情跟我說說今天的心情吧 😀"),

    /** 3/3 世界野生動植物日：一起出門走走，看看身邊的花草和小動物。 */
    WILDLIFE_DAY("世界野生動植物日", "世界野生動植物日，今天出門看看路邊的花草和小動物吧 🦒"),

    /** 7/28 世界自然保育日：找一棵樹、一片草地，一起親近大自然。 */
    NATURE_DAY("世界自然保育日", "世界自然保育日，今天找個綠綠的地方走走吧 🌳"),

    /** 3/8 國際婦女節：謝謝身邊每一位努力生活的人。 */
    WOMENS_DAY("婦女節快樂", "婦女節快樂，謝謝身邊每一位努力生活的人 🌷"),

    /** 6/1 世界牛奶日：一起喝杯牛奶或豆漿，補充一點蛋白質和鈣。 */
    MILK_DAY("世界牛奶日", "世界牛奶日，今天一起喝杯牛奶或豆漿吧 🥛"),

    /** 8/12 國際青年日：一起保持年輕的心，做一件有活力的小事。 */
    YOUTH_DAY("國際青年日", "國際青年日，一起保持年輕的心，今天做件有活力的小事吧 ✨"),

    /** 12/11 國際山岳日：約好友找個步道或小山走走。 */
    MOUNTAIN_DAY("國際山岳日", "國際山岳日，找個步道或小山一起走走吧 ⛰️"),

    /** 4/25 世界企鵝日：像企鵝一樣搖搖擺擺、開心過一天。 */
    PENGUIN_DAY("世界企鵝日", "世界企鵝日，今天也像企鵝一樣搖搖擺擺、開心過一天 🐧"),

    /** 8/26 國際狗狗日：像狗狗一樣開開心心過一天。 */
    DOG_DAY("國際狗狗日", "國際狗狗日，今天也像狗狗一樣開心搖尾巴吧 🐶"),

    /** 2/27 國際北極熊日：天氣還冷，提醒對方穿暖照顧自己。 */
    POLAR_BEAR_DAY("國際北極熊日", "國際北極熊日，天氣冷也要穿暖、好好照顧自己 🐻‍❄️"),

    /** 3/27 世界戲劇日：當自己生活的主角。 */
    THEATRE_DAY("世界戲劇日", "世界戲劇日，今天也當自己生活的主角，好好過一天 🎭"),

    /** 4/12 國際太空日：抬頭看看天空，想像宇宙有多大。 */
    SPACE_DAY("國際太空日", "國際太空日，今晚抬頭看看天空，想像一下宇宙有多大 🚀"),

    /** 5/23 世界海龜日：像海龜一樣慢慢來，也想想乾淨的海洋。 */
    TURTLE_DAY("世界海龜日", "世界海龜日，今天就像海龜一樣慢慢來，不用急 🐢"),

    /** 4/30 國際爵士樂日：放一首喜歡的音樂，讓心情輕鬆一點。 */
    JAZZ_DAY("國際爵士樂日", "國際爵士樂日，放一首輕鬆的音樂，讓今天慢慢放鬆 🎷"),

    /** 10/29 國際貓咪日：像貓咪一樣找個舒服的地方，好好休息一下。 */
    CAT_DAY("國際貓咪日", "國際貓咪日，今天也像貓咪一樣，找個舒服的地方好好休息 🐱"),

    /** 3/23 世界氣象日：看看今天的天氣，出門記得照顧好自己。 */
    WEATHER_DAY("世界氣象日", "世界氣象日，看看今天的天氣，記得照顧好自己 🌦️"),

    /** 10/20 國際樹懶日：放慢腳步也很好 */
    SLOTH_DAY("國際樹懶日", "國際樹懶日，今天一起慢慢來、好好休息 🦥"),

    /** 9/8 國際識字日：用文字傳遞心意 */
    LITERACY_DAY("國際識字日", "國際識字日，寫一句話送給你 ✏️"),

    /** 7/20 國際象棋日：一起動動腦 */
    CHESS_DAY("國際象棋日", "國際象棋日，改天一起下盤棋、動動腦吧 ♟️"),

    /** 11/10 世界科學日：一起保持好奇心 */
    SCIENCE_DAY("世界科學日", "世界科學日，一起保持好奇心、發現生活小驚喜 🔬"),

    /** 4/15 世界藝術日：一起欣賞美好 */
    ART_DAY("世界藝術日", "世界藝術日，一起欣賞一件美美的作品吧 🖼️"),

    /** 3/12 植樹節：一起種下綠意 */
    TREE_DAY("植樹節", "植樹節快樂，一起為生活種下一點綠意吧 🌲"),

    /** 3/14 國際數學日：3/14 國際數學日：一起動動腦 */
    MATH_DAY("國際數學日", "國際數學日快樂，一起動動腦、玩點小數字遊戲吧 🔢"),

    /** 9/5 國際慈善日：9/5 國際慈善日：一起分享善意 */
    CHARITY_DAY("國際慈善日", "國際慈善日快樂，一起把小小的善意分享出去吧 🕊️"),

    /** 11/16 國際包容日：11/16 國際包容日：互相接納 */
    TOLERANCE_DAY("國際包容日", "國際包容日快樂，謝謝你一直接納不完美的我 🧡"),

    /** 8/10 世界獅子日：8/10 世界獅子日：一起勇敢一點 */
    LION_DAY("世界獅子日", "世界獅子日快樂，今天也一起勇敢一點點吧 🦁"),

    /** 9/24 世界大猩猩日：9/24 世界大猩猩日：溫柔又強壯 */
    GORILLA_DAY("世界大猩猩日", "世界大猩猩日快樂，今天也一起當個溫柔又強壯的人吧 🦍"),

    /** 11/3 世界水母日：11/3 世界水母日：一起放鬆漂一下 */
    JELLYFISH_DAY("世界水母日", "世界水母日快樂，今天也一起放鬆、慢慢漂吧 🪼"),

    /** 8/4 國際貓頭鷹日：像貓頭鷹一樣好好照顧自己的作息。 */
    OWL_DAY("國際貓頭鷹日", "今天國際貓頭鷹日，早點休息、好好睡一覺 🦉"),

    /** 6/15 世界風日：出門吹吹風，讓心情也透透氣。 */
    WIND_DAY("世界風日", "今天世界風日，出門吹吹風、走一走吧 🌬️"),
    /** 4/22 世界地球日：一起做一件對地球好的小事。 */
    EARTH_DAY("地球日快樂", "地球日快樂，今天一起少用一個塑膠袋 🌍"),
    /** 冬至當天：一起吃碗湯圓。 */
    WINTER_SOLSTICE("冬至快樂", "冬至快樂，記得吃碗熱熱的湯圓 🥣"),
    /** 12/26–12/30 年末才出現：謝謝好友這一年的陪伴。 */
    YEAR_THANKS("謝謝今年", "謝謝你今年的陪伴，明年也一起好好吃飯 🙏"),
    /** 好一陣子沒互動時才出現在好友卡上。 */
    HELLO("打招呼", "好久不見，想你了 👋 最近好嗎？"),
    /** 平日下午 2 點到 5 點：坐久了，揪好友一起起來伸展一下（不談運動量）。 */
    STRETCH("動一動", "坐好久了吧？一起起來伸展一下 🙆"),
    /** 週五傍晚到晚上：祝好友週末愉快。 */
    HAPPY_WEEKEND("週末愉快", "這週辛苦了，祝你週末愉快 🎉"),
    /** 下午 3 點到 5 點：揪好友一起吃點水果（不談份量）。 */
    FRUIT("揪吃水果", "下午了，一起吃點水果吧 🍎"),
    /** 傍晚 5 點到 8 點：揪好友晚餐一起多吃一份青菜（不談份量、不談熱量）。 */
    VEGGIE("揪吃青菜", "晚餐一起多吃一份青菜吧 🥦"),
    /** 平日晚上 7 點到 9 點：揪好友飯後一起散散步（不談消耗、不談熱量）。 */
    EVENING_WALK("飯後散步", "吃飽了，一起出去散散步吧 🌙🚶"),
    /** 週末早上 9 點到 11 點：揪好友好好吃頓早午餐（不談份量）。 */
    BRUNCH("揪早午餐", "週末了，一起好好吃頓早午餐吧 🥞"),
    /** 週日下午 3 點到 6 點：揪好友一起想想下週要吃什麼、準備便當（不談份量）。 */
    MEAL_PREP("揪備餐", "週日了，一起想想下週要帶什麼便當吧 🍱"),

    /** 中午 12 點到 2 點：提醒好友吃飯慢慢來、好好嚐嚐味道（不談份量）。 */
    SLOW_EAT("慢慢吃", "吃飯慢慢來，好好嚐嚐今天的味道吧 🐢"),

    /** 週末下午 2 點到 5 點：揪好友試著自己煮一道菜（不談份量）。 */
    COOK("揪下廚", "週末一起試著自己煮一道菜吧 🍳"),

    /** 平日上午 10 點到 12 點：揪好友今天走一段樓梯，輕鬆動一下就好。 */
    STAIRS("揪走樓梯", "今天試試走一段樓梯吧，慢慢走就好 🪜"),

    /** 週三下午 4 點到 7 點：揪好友今天試一道沒吃過的菜，小小冒險一下（不談份量）。 */
    TRY_NEW("試新菜色", "週三小冒險：今天試一道沒吃過的菜吧 🥗"),

    /** 春秋（3–5、9–11 月）週末上午 10 點到下午 1 點：揪好友出門野餐、曬曬太陽。 */
    PICNIC("揪野餐", "天氣舒服，週末找個地方野餐吧 🧺"),

    /** 冬天（12–2 月）傍晚 5 點到 8 點：提醒好友晚餐來碗熱湯暖暖身。 */
    WARM_SOUP("喝碗熱湯", "天冷了，晚餐來碗熱湯暖暖身吧 🍲"),

    /** 平日下午 3 點到 5 點：揪好友喝杯無糖茶、休息一下。 */
    TEA_BREAK("揪喝杯茶", "下午了，來杯無糖茶休息一下吧 🍵"),

    /** 每天晚上 9 點到 11 點：揪好友睡前拉拉筋、放鬆一下。 */
    BEDTIME_STRETCH("睡前拉拉筋", "睡前拉拉筋放鬆一下，今晚好好睡 🧘"),

    /** 平日早上 7 點到 9 點：提醒好友出門記得帶水壺。 */
    WATER_BOTTLE("帶水壺", "出門記得帶水壺，今天也慢慢喝水喔 🫗"),

    /** 平日上午 10 點到 12 點：提醒好友看螢幕久了，讓眼睛休息一下。 */
    EYE_REST("讓眼睛休息", "看螢幕久了，讓眼睛休息一下，看看遠方 👀"),

    /** 週末傍晚 4 點到 6 點：揪好友一起去買菜，買點新鮮蔬果。 */
    GROCERY("揪買菜", "週末一起去買菜吧，挑點新鮮的蔬菜水果 🛒"),

    /** 週日上午 10 點到 12 點：提醒好友今天好好放鬆、休息一下。 */
    REST_DAY("好好放鬆", "週日了，今天就好好放鬆、休息一下吧 🛋️"),

    /** 週日晚上 8 點到 10 點：約好友明天一起帶便當。 */
    BENTO("揪帶便當", "明天一起帶便當吧，自己準備的最安心 🍱"),

    /** 平日上午 9 點到 11 點：剛開始工作，提醒好友坐正、放鬆肩膀。 */
    POSTURE("坐正一下", "坐正一下、放鬆肩膀，深呼吸再繼續 🪑"),

    /** 每天晚上 8 點到 10 點：邀好友分享一首今天喜歡的歌，放鬆一下。 */
    SONG("分享一首歌", "今天聽到什麼好歌？分享一首給我吧 🎵"),

    /** 週末下午 2 點到 4 點：提醒好友打通電話給家人。 */
    CALL_FAMILY("打給家人", "週末下午，找個時間打通電話給家人吧 📞"),

    /** 平日中午 12 點到 2 點：揪好友飯後閉眼休息一下。 */
    LUNCH_NAP("午休一下", "吃飽了嗎？閉上眼睛午休 15 分鐘吧 😴"),

    /** 每天傍晚 5 點到 7 點：揪好友抬頭看看天空、夕陽。 */
    SUNSET("看看夕陽", "傍晚了，抬頭看看天空和夕陽吧 🌇"),

    /** 每天晚上 9 點到 11 點：揪好友寫一句今天的心情小日記。 */
    JOURNAL("寫一句日記", "睡前寫一句今天的小日記吧，好壞都可以 ✍️"),

    /** 每天早上 8 點到 10 點：揪好友開窗透透氣、吸口新鮮空氣。 */
    FRESH_AIR("開窗透透氣", "早安！打開窗戶吸口新鮮空氣吧 🪟"),

    /** 週末早上 10 點到 12 點：揪好友花 10 分鐘整理房間或冰箱。 */
    TIDY_UP("整理一下", "週末早上，一起花 10 分鐘整理房間或冰箱吧 🧹"),

    /** 週末晚上 7 點到 9 點：揪好友留點時間做自己喜歡的事。 */
    HOBBY("做喜歡的事", "週末晚上，留一點時間做自己喜歡的事吧 🎨"),

    /** 週末下午 4 點到 6 點：揪好友幫家裡的植物澆澆水。 */
    PLANT_CARE("幫植物澆水", "週末下午，一起幫家裡的植物澆澆水吧 🪴"),

    /** 平日下午 3 點到 5 點：送好友一句真心的稱讚。 */
    PRAISE("誇誇你", "下午了，想跟你說：你真的很棒 🌟"),

    /** 週末下午 2 點到 4 點：一起放下手機讀幾頁書。 */
    READ_PAGES("讀幾頁書", "週末下午，一起放下手機讀幾頁書吧 📖"),

    /** 週末晚上 8 點到 10 點：一起抬頭看看星星和月亮。 */
    STARGAZE("看看星星", "週末晚上，一起抬頭看看今晚的月亮和星星吧 🌙"),

    /** 平日晚上 8 點到 10 點：分享今天一件好笑的小事。 */
    FUNNY("分享好笑的事", "晚上了，跟你分享今天一件好笑的小事 😄"),

    /** 週末上午 11 點到下午 1 點：分享一道最近喜歡的簡單料理。 */
    RECIPE("分享食譜", "週末了，跟你分享一道最近喜歡的簡單料理 🍳"),

    /** 平日下午 1 點到 3 點：沒什麼事，只是想到對方，傳一聲問候。 */
    THINKING_OF_YOU("想到你了", "沒什麼事，只是剛剛想到你，希望你今天順順的 💭"),

    /** 平日上午 10 點到 12 點：上班上課中，送對方一個微笑打打氣。 */
    SEND_SMILE("送個微笑", "忙碌的早上，送你一個微笑，今天也辛苦了 🙂"),

    /** 週末下午 1 點到 3 點：出個小謎題跟對方動動腦。 */
    PUZZLE("猜個謎題", "週末午後動動腦，我出個小謎題給你猜猜看 🧩"),

    /** 週末午後聊聊喜歡的天氣，晴天雨天都可以。 */
    WEATHER_TALK("聊喜歡的天氣", "週末午後，跟我聊聊你最喜歡什麼樣的天氣吧 ⛅"),

    /** 平日下午聊聊喜歡的顏色，輕鬆的小話題。 */
    COLOR_TALK("聊喜歡的顏色", "平日傍晚前，跟我聊聊你最喜歡的顏色吧 🖍️"),

    /** 平日上午聊聊喜歡的香味，咖啡、雨後或洗好的衣服都可以。 */
    SCENT_TALK("聊喜歡的香味", "平日上午，跟我聊聊你最喜歡的香味吧 🌸"),

    /** 週末早上聊聊喜歡的早餐，只聊喜好不聊份量。 */
    BREAKFAST_TALK("聊喜歡的早餐", "週末早上，跟我聊聊你最喜歡的早餐吧 🥐"),

    /** 週末午後分享生活中的小發現，什麼都可以。 */
    DISCOVERY("分享一個小發現", "週末午後，跟我分享一個最近的小發現吧 🔍"),

    /** 平日午後一起聊聊喜歡的動物，輕鬆的小話題。 */
    ANIMAL_TALK("聊喜歡的動物", "平日午後，跟我聊聊你最喜歡的動物吧 🐨"),

    /** 週末晚上分享這週任何一個小進步（不比較、不看數字） */
    SMALL_WIN("分享一個小進步", "週末晚上，跟我分享這週的一個小進步吧，什麼都算 👣"),

    /** 平日傍晚聊聊最喜歡的季節和那時候的回憶 */
    SEASON("聊喜歡的季節", "平日傍晚，跟我聊聊你最喜歡哪個季節吧 🍂"),

    /** 平日中午互相交換一個生活小撇步 */
    LIFE_TIP("交換生活小撇步", "平日中午，跟我交換一個生活小撇步吧 🪄"),

    /** 平日晚上聊聊小時候的有趣回憶 */
    CHILDHOOD("聊小時候", "平日晚上，跟我聊聊一個小時候的有趣回憶吧 🪁"),

    /** 週末傍晚聊聊想念的家鄉味道，分享回憶不談熱量 */
    HOMETOWN("聊家鄉味", "週末傍晚，跟我聊聊你最想念的家鄉味吧 🏡"),

    /** 週末下午 4 點到 6 點：跟對方分享一句最近喜歡的話。 */
    SHARE_QUOTE("分享一句喜歡的話", "週末下午，跟我分享一句最近喜歡的話吧 🔖"),

    /** 週末上午 11 點到中午 12 點：約對方今天各做一件小小的好事。 */
    KIND_ACT("做一件小善事", "週末早上，我們今天各做一件小小的好事吧 💝"),

    /** 平日下午 4 點到 6 點：跟對方分享一個讓自己覺得療癒的小東西。 */
    COMFORT_ITEM("分享療癒小物", "下午有點累了嗎？跟我分享一個讓你覺得療癒的小東西吧 🧸"),

    /** 週末下午 3 點到 5 點：聊聊下次想去走走的地方。 */
    DREAM_PLACE("聊想去的地方", "週末午後，聊聊下次想去走走的地方吧 🗺️"),

    /** 平日晚上 9 點到 11 點：睡前跟對方交換一件今天值得感謝的小事。 */
    GRATEFUL("說一件感謝的事", "今天辛苦了，睡前想想一件值得感謝的小事吧 🌻"),

    /** 週末晚上 9 點到 11 點：放鬆聊聊最近想做的小事或小夢想。 */
    DREAM("聊聊小夢想", "週末晚上放慢一點，聊聊最近想做的一件小事吧 🌠"),

    /** 平日傍晚 6 點到 8 點：下班下課後，約對方分享一張今天拍的照片。 */
    SHARE_PHOTO("分享一張照片", "今天有拍到什麼嗎？我們互相分享一張照片吧 📸"),

    /** 平日早上 7 點到 9 點：跟對方分享一件今天期待的小事。 */
    LOOK_FORWARD("分享期待的事", "新的一天，跟你分享一件我今天期待的小事 🌈"),

    /** 平日晚上 8 點到 10 點：約對方花 10 分鐘一起學點新東西。 */
    LEARN_NEW("學點新東西", "晚上花 10 分鐘學一點新東西吧，我們一起 💡"),

    /** 週末晚上 7 點到 9 點：推薦對方一部最近喜歡的劇或電影。 */
    SHOW_REC("推薦好劇", "週末晚上放鬆一下，推薦你一部我最近喜歡的劇 🎬"),

    /** 週五中午 12 點到下午 2 點：聊聊這個週末想做什麼。 */
    WEEKEND_PLAN("聊週末計畫", "快週末了！這個週末有什麼想做的事嗎？🗓️"),

    /** 週末下午 3 點到 5 點：分享出門看到的一片好風景。 */
    SCENERY("分享風景", "週末出門走走，跟你分享一下我看到的好風景 🏞️"),
    /** 對方今天說有壓力：揪對方一起深呼吸（不催、不問原因）。 */
    /** 晚上 10 點後：揪好友一起早點放下手機休息。 */
    PHONE_DOWN("放下手機", "今晚一起早點放下手機，好好休息吧 📵"),
    BREATHE("一起深呼吸", "壓力大的時候，我們一起慢慢深呼吸三次吧 🍃"),
    /** 平日中午：揪好友午休出去走走、曬曬太陽（不談步數）。 */
    SUNSHINE("曬太陽", "午休出去走走、曬曬太陽吧 🌤️"),
    /** 晚上 7 點到 9 點：邀好友分享今天的一件小確幸（不比較、不打分）。 */
    GOOD_THING("分享好事", "今天也有好事發生嗎？跟我分享一件小確幸吧 🌟"),
    /** 冬天（12～2 月）早上：提醒好友天冷穿暖一點、喝杯溫的。 */
    WARM_UP("穿暖一點", "天冷了，記得穿暖一點、喝杯溫的 🧣"),
    /** 夏天（6～8 月）下午：提醒好友天熱多喝水、待在涼快的地方。 */
    COOL_DOWN("消暑提醒", "天氣好熱，記得多喝水、待在涼快的地方 🧊"),
    /** 平日早上：祝好友今天上班上課一切順利。 */
    GOOD_LUCK("祝你順利", "今天也祝你一切順利 🍀"),
    /** 好友今天的每日小任務都完成了：幫對方拍拍手。 */
    QUEST_CLAP("拍拍手", "今天的小任務都完成了，幫你拍拍手 👏"),
    /** 平日傍晚下班下課時：跟好友說聲今天辛苦了。 */
    WELL_DONE("辛苦了", "今天辛苦了，晚上好好休息 🍵"),
    /** 週一早上：跟好友說新的一週一起慢慢來。 */
    NEW_WEEK("新的一週", "新的一週開始了，一起慢慢來 🌱"),
    /** 收到互動後回一句謝謝；不出現在好友卡的建議按鈕裡。 */
    THANKS("回謝", "謝謝你！"),
    ;

    companion object {
        fun fromKey(key: String?): FriendInteraction? = entries.firstOrNull { it.name == key }

        /** 「揪午餐」出現的時段。 */
        val LUNCH_HOURS = 10..12

        /** 「揪晚餐」出現的時段。 */
        val DINNER_HOURS = 17..19

        /** 「說早安」出現的時段。 */
        val GOOD_MORNING_HOURS = 6..9

        /** 「說晚安」出現的時段。 */
        val GOODNIGHT_HOURS = 21..23

        /** 一次跟大家問候：早上說早安、晚上說晚安；給了 [today] 時，平日下午也能一次揪大家動一動。 */
        fun greetAllOf(hour: Int, today: Long? = null): FriendInteraction? = when {
            hour in GOOD_MORNING_HOURS -> GOOD_MORNING
            hour in GOODNIGHT_HOURS -> GOODNIGHT
            today != null && hour in STRETCH_HOURS && !isWeekend(today) -> STRETCH
            today != null && hour in HAPPY_WEEKEND_HOURS && isFriday(today) -> HAPPY_WEEKEND
            today != null && hour in FRUIT_HOURS && isWeekend(today) -> FRUIT
            today != null && hour in SUNSHINE_HOURS && !isWeekend(today) -> SUNSHINE
            hour in GOOD_THING_HOURS -> GOOD_THING
            else -> null
        }

        /** 第二個一鍵按鈕：晚上 22–23 點除了說晚安，也可以揪大家放下手機；冬天早上除了說早安，也可以提醒大家穿暖。 */
        fun extraGreetAllOf(hour: Int, today: Long? = null): FriendInteraction? = when {
            hour in PHONE_DOWN_HOURS -> PHONE_DOWN
            today != null && hour in WARM_UP_HOURS && isWinter(today) -> WARM_UP
            today != null && hour in COOL_DOWN_HOURS && isSummer(today) -> COOL_DOWN
            today != null && hour in GOOD_LUCK_HOURS && !isWeekend(today) -> GOOD_LUCK
            today != null && hour in WELL_DONE_HOURS && !isWeekend(today) -> WELL_DONE
            today != null && hour in NEW_WEEK_HOURS && isMonday(today) -> NEW_WEEK
            today != null && hour in VEGGIE_HOURS && isWeekend(today) -> VEGGIE
            today != null && hour in EVENING_WALK_HOURS && !isWeekend(today) -> EVENING_WALK
            today != null && hour in BRUNCH_HOURS && isWeekend(today) -> BRUNCH
            today != null && hour in MEAL_PREP_HOURS && isSunday(today) -> MEAL_PREP
            today != null && hour in SLOW_EAT_HOURS && isWeekend(today) -> SLOW_EAT
            today != null && hour in COOK_HOURS && isWeekend(today) -> COOK
            today != null && hour in STAIRS_HOURS && !isWeekend(today) -> STAIRS
            today != null && hour in PICNIC_HOURS && isWeekend(today) && isMildSeason(today) -> PICNIC
            today != null && hour in TEA_BREAK_HOURS && !isWeekend(today) -> TEA_BREAK
            today != null && hour in BEDTIME_STRETCH_HOURS -> BEDTIME_STRETCH
            today != null && hour in BENTO_HOURS && isSunday(today) -> BENTO
            today != null && hour in REST_DAY_HOURS && isSunday(today) -> REST_DAY
            else -> null
        }

        /** 第二個一鍵按鈕上的字。 */
        fun extraGreetAllText(type: FriendInteraction, n: Int): String = when (type) {
            WARM_UP -> "提醒大家穿暖一點 🧣（$n 位）"
            COOL_DOWN -> "提醒大家多喝水消暑 🧊（$n 位）"
            GOOD_LUCK -> "祝大家今天順利 🍀（$n 位）"
            WELL_DONE -> "跟大家說聲辛苦了 🍵（$n 位）"
            NEW_WEEK -> "跟大家說新的一週一起慢慢來 🌱（$n 位）"
            QUEST_CLAP -> "幫完成小任務的好友拍拍手 👏（$n 位）"
            VEGGIE -> "揪大家晚餐多吃一份青菜 🥦（$n 位）"
            EVENING_WALK -> "揪大家飯後一起散散步 🌙（$n 位）"
            BRUNCH -> "揪大家週末好好吃頓早午餐 🥞（$n 位）"
            MEAL_PREP -> "揪大家一起想想下週的便當 🍱（$n 位）"
            SLOW_EAT -> "提醒大家午餐慢慢吃 🐢（$n 位）"
            COOK -> "揪大家週末一起下廚 🍳（$n 位）"
            STAIRS -> "揪大家一起走一段樓梯 🪜（$n 位）"
            PICNIC -> "揪大家週末一起去野餐 🧺（$n 位）"
            TEA_BREAK -> "揪大家下午喝杯茶休息一下 🍵（$n 位）"
            BEDTIME_STRETCH -> "揪大家睡前一起拉拉筋 🧘（$n 位）"
            BENTO -> "約大家明天一起帶便當 🍱（$n 位）"
            REST_DAY -> "提醒大家今天好好放鬆 🛋️（$n 位）"
            else -> "揪大家早點放下手機 📵（$n 位）"
        }

        /** 「揪散步」出現的時段（週六、週日）。 */
        val WEEKEND_WALK_HOURS = 8..17

        /** 「動一動」出現的時段（平日）。 */
        val STRETCH_HOURS = 14..16

        /** 「週末愉快」出現的時段（週五）。 */
        val HAPPY_WEEKEND_HOURS = 17..23

        /** 「揪吃水果」出現的時段（每天）。 */
        val FRUIT_HOURS = 15..16

        /** 「揪備餐」出現的時段（週日下午）。 */
        val MEAL_PREP_HOURS = 15..17

        /** 「慢慢吃」出現的時段（中午）。 */
        val SLOW_EAT_HOURS = 12..13

        /** 「揪下廚」出現的時段（週末下午）。 */
        val COOK_HOURS = 14..16

        /** 「揪走樓梯」出現的時段（平日上午）。 */
        val STAIRS_HOURS = 10..11

        /** 「試新菜色」出現的時段（週三傍晚前）。 */
        val TRY_NEW_HOURS = 16..18

        /** 「揪野餐」出現的時段（春秋週末上午）。 */
        val PICNIC_HOURS = 10..12

        /** 「喝碗熱湯」出現的時段（冬天傍晚）。 */
        val WARM_SOUP_HOURS = 17..19

        /** 「揪喝杯茶」出現的時段（平日下午）。 */
        val TEA_BREAK_HOURS = 15..16

        /** 「睡前拉拉筋」出現的時段（晚上）。 */
        val BEDTIME_STRETCH_HOURS = 21..22

        /** 「帶水壺」出現的時段（平日早上出門前）。 */
        val WATER_BOTTLE_HOURS = 7..8

        /** 「讓眼睛休息」出現的時段（平日上午上班上課時）。 */
        val EYE_REST_HOURS = 10..11

        /** 「揪買菜」出現的時段（週末傍晚）。 */
        val GROCERY_HOURS = 16..17

        /** 「好好放鬆」出現的時段（週日上午）。 */
        val REST_DAY_HOURS = 10..11

        /** 「揪帶便當」出現的時段（週日晚上，約好下週一）。 */
        val BENTO_HOURS = 20..21

        /** 「坐正一下」出現的時段（平日上午）。 */
        val POSTURE_HOURS = 9..10

        /** 「分享一首歌」出現的時段（每天晚上）。 */
        val SONG_HOURS = 20..21

        /** 「打給家人」出現的時段（週末下午）。 */
        val CALL_FAMILY_HOURS = 14..15

        /** 「午休一下」出現的時段（平日中午）。 */
        val LUNCH_NAP_HOURS = 12..13

        /** 「看看夕陽」出現的時段（每天傍晚）。 */
        val SUNSET_HOURS = 17..18

        /** 「寫一句日記」出現的時段（每天睡前）。 */
        val JOURNAL_HOURS = 21..22

        /** 「開窗透透氣」出現的時段（每天早上）。 */
        val FRESH_AIR_HOURS = 8..9

        /** 「整理一下」出現的時段（週末早上）。 */
        val TIDY_UP_HOURS = 10..11

        /** 「做喜歡的事」出現的時段（週末晚上）。 */
        val HOBBY_HOURS = 19..20

        /** 「幫植物澆水」出現的時段（週末下午）。 */
        val PLANT_CARE_HOURS = 16..17

        /** 「誇誇你」出現的時段（平日下午）。 */
        val PRAISE_HOURS = 15..16

        /** 「讀幾頁書」出現的時段（週末下午）。 */
        val READ_PAGES_HOURS = 14..15

        /** 「看看星星」出現的時段（週末晚上）。 */
        val STARGAZE_HOURS = 20..21

        /** 「分享好笑的事」出現的時段（平日晚上）。 */
        val FUNNY_HOURS = 20..21

        /** 「分享食譜」出現的時段（週末中午）。 */
        val RECIPE_HOURS = 11..12

        /** 「想到你了」出現的時段（平日午後）。 */
        val THINKING_OF_YOU_HOURS = 13..14

        /** 「送個微笑」出現的時段（平日上午）。 */
        val SEND_SMILE_HOURS = 10..11

        /** 「猜個謎題」出現的時段（週末下午）。 */
        val PUZZLE_HOURS = 13..14

        /** 「聊喜歡的天氣」出現的時段（週末下午 4 點到 6 點前）。 */
        val WEATHER_TALK_HOURS = 16..17

        /** 「聊喜歡的顏色」出現的時段（平日下午 4 點到 6 點前）。 */
        val COLOR_TALK_HOURS = 16..17

        /** 「聊喜歡的香味」出現的時段（平日上午 10 點到 12 點前）。 */
        val SCENT_TALK_HOURS = 10..11

        /** 「聊喜歡的早餐」出現的時段（週末早上 8 點到 10 點前）。 */
        val BREAKFAST_TALK_HOURS = 8..9

        /** 「分享一個小發現」出現的時段（週末下午 2 點到 4 點前）。 */
        val DISCOVERY_HOURS = 14..15

        /** 「聊喜歡的動物」出現的時段（平日下午 1 點到 3 點前）。 */
        val ANIMAL_TALK_HOURS = 13..14

        /** 「分享一個小進步」出現的時段（週末晚上 7–9 點）。 */
        val SMALL_WIN_HOURS = 19..20

        /** 「聊喜歡的季節」出現的時段（平日傍晚 5–7 點）。 */
        val SEASON_HOURS = 17..18

        /** 「交換生活小撇步」出現的時段（平日中午 12–2 點）。 */
        val LIFE_TIP_HOURS = 12..13

        /** 「聊小時候」出現的時段（平日晚上 8–10 點）。 */
        val CHILDHOOD_HOURS = 20..21

        /** 「聊家鄉味」出現的時段（週末傍晚 6–8 點）。 */
        val HOMETOWN_HOURS = 18..19

        /** 「分享一句喜歡的話」出現的時段（週末下午）。 */
        val SHARE_QUOTE_HOURS = 16..17

        /** 「做一件小善事」出現的時段（週末上午）。 */
        val KIND_ACT_HOURS = 11..11

        /** 「分享療癒小物」出現的時段（平日下午）。 */
        val COMFORT_ITEM_HOURS = 16..17

        /** 「聊想去的地方」出現的時段（週末下午）。 */
        val DREAM_PLACE_HOURS = 15..16

        /** 「說一件感謝的事」出現的時段（平日晚上）。 */
        val GRATEFUL_HOURS = 21..22

        /** 「聊聊小夢想」出現的時段（週末晚上）。 */
        val DREAM_HOURS = 21..22

        /** 「分享一張照片」出現的時段（平日傍晚）。 */
        val SHARE_PHOTO_HOURS = 18..19

        /** 「分享期待的事」出現的時段（平日早上）。 */
        val LOOK_FORWARD_HOURS = 7..8

        /** 「學點新東西」出現的時段（平日晚上）。 */
        val LEARN_NEW_HOURS = 20..21

        /** 「推薦好劇」出現的時段（週末晚上）。 */
        val SHOW_REC_HOURS = 19..20

        /** 「聊週末計畫」出現的時段（週五中午）。 */
        val WEEKEND_PLAN_HOURS = 12..13

        /** 「分享風景」出現的時段（週末下午）。 */
        val SCENERY_HOURS = 15..16

        /** 3–5 月和 9–11 月天氣比較舒服，適合野餐。 */
        fun isMildSeason(epochDay: Long): Boolean = java.time.LocalDate.ofEpochDay(epochDay).monthValue in setOf(3, 4, 5, 9, 10, 11)

        /** 「揪早午餐」出現的時段（週末早上）。 */
        val BRUNCH_HOURS = 9..10

        /** 「飯後散步」出現的時段（平日晚上）。 */
        val EVENING_WALK_HOURS = 19..20

        /** 「揪吃青菜」出現的時段（每天傍晚）。 */
        val VEGGIE_HOURS = 17..19

        /** 「穿暖一點」出現的時段（冬天早上）。 */
        val WARM_UP_HOURS = 7..10

        /** 「消暑提醒」出現的時段（夏天下午）。 */
        val COOL_DOWN_HOURS = 13..16

        /** 6、7、8 月算夏天。 */
        fun isSummer(epochDay: Long): Boolean = java.time.LocalDate.ofEpochDay(epochDay).monthValue in setOf(6, 7, 8)

        /** 12、1、2 月算冬天。 */
        fun isWinter(epochDay: Long): Boolean = java.time.LocalDate.ofEpochDay(epochDay).monthValue in setOf(12, 1, 2)

        /** 「分享好事」出現的時段（每天晚上）。 */
        val GOOD_THING_HOURS = 19..20

        /** 「曬太陽」出現的時段（平日午休）。 */
        val SUNSHINE_HOURS = 12..13

        /** 「祝你順利」出現的時段（平日早上）。 */
        val GOOD_LUCK_HOURS = 7..9

        /** 「辛苦了」出現的時段（平日傍晚下班下課）。 */
        val WELL_DONE_HOURS = 17..18

        /** 「放下手機」出現的時段。 */
        val PHONE_DOWN_HOURS = 22..23

        /** 1970-01-01 是週四，所以 +3 後除以 7 餘 4 是週五。 */
        fun isFriday(epochDay: Long): Boolean = Math.floorMod(epochDay + 3, 7L) == 4L

        /** epoch day 是不是週末（1970-01-01 是星期四）。 */
        /** 「謝謝這週」出現的時段（週日）。 */
        val WEEK_THANKS_HOURS = 14..22

        /** 1970-01-01 是週四，所以 +3 後除以 7 餘 6 是週日。 */
        /** 「新的一週」出現的時段（週一早上）。 */
        val NEW_WEEK_HOURS = 7..11

        fun isMonday(epochDay: Long): Boolean = Math.floorMod(epochDay + 3, 7L) == 0L

        fun isWednesday(epochDay: Long): Boolean = Math.floorMod(epochDay + 3, 7L) == 2L

        fun isSunday(epochDay: Long): Boolean = Math.floorMod(epochDay + 3, 7L) == 6L

        fun isWeekend(epochDay: Long): Boolean = Math.floorMod(epochDay + 3, 7L) >= 5

        /** 推薦食物的名稱最多 30 字，不帶熱量。 */
        fun cleanFoodName(raw: String): String = raw.replace(Regex("\\s+"), " ").trim().take(30)

        /** 食藥署資料庫的食物大家都有，可以直接收藏；自訂食物（U 開頭）只在對方手機上。 */
        fun canFavorite(foodId: String?): Boolean = !foodId.isNullOrBlank() && !foodId.startsWith("U")

        /** 依好友今天的狀態，建議可以送什麼（還沒記錄才戳、有連續才擊掌）。 */
        /** 收到這幾種互動時，通知按鈕直接回送同一種（不是「回謝」），以及按鈕文字。 */
        fun mirrorLabel(type: FriendInteraction): String? = when (type) {
            XMAS, NEW_YEAR, LUNAR_NEW_YEAR, LANTERN, DRAGON_BOAT, MID_AUTUMN, WINTER_SOLSTICE, CHILDREN_DAY, EARTH_DAY, WATER_DAY, TEACHERS_DAY, FRIENDSHIP_DAY -> "也祝你${type.label}"
            FOOD_DAY -> "一起珍惜每一餐 🌾"
            HEART_DAY -> "你也要好好照顧心臟 ❤️"
            KINDNESS_DAY -> "你也對自己溫柔一點 🌼"
            HAPPINESS_DAY -> "祝你今天也幸福 😊"
            SMILE_DAY -> "也回你一個微笑 🙂"
            YOGA_DAY -> "一起伸展、深呼吸 🧘‍♀️"
            SIGHT_DAY -> "你也要好好照顧眼睛 👓"
            SLEEP_DAY -> "好，今晚一起早點睡 💤"
            LAUGHTER_DAY -> "哈哈，你也要笑一個 😆"
            BIKE_DAY -> "好呀，一起去騎車 🚲"
            ENVIRONMENT_DAY -> "好，今天一起帶環保杯 🌱"
            OCEAN_DAY -> "好，今天一起不用吸管 🌊"
            BOOK_DAY -> "好，今晚一起看幾頁書 📖"
            DIABETES_DAY -> "好，今天一起多喝白開水 💙"
            MENTAL_HEALTH_DAY -> "我也在這裡，一起好好照顧自己 🫶"
            HELLO_DAY -> "哈囉哈囉，你也辛苦了 👋"
            GRATITUDE_DAY -> "我也謝謝你 🙏"
            ANIMAL_DAY -> "我的夥伴也跟你問好 🐾"
            FAMILY_DAY -> "也祝你家人都好 🏡"
            VOLUNTEER_DAY -> "你也是，謝謝你的幫忙 🤲"
            TEA_DAY -> "我也泡一杯了 🍵"
            VEG_DAY -> "好，我也多吃一份菜 🥦"
            HUG_DAY -> "也給你一個擁抱 🫂"
            BAG_FREE_DAY -> "我也帶好環保袋了 🛍️"
            BEE_DAY -> "我也吃了一份蔬果 🐝"
            DANCE_DAY -> "我也跟著音樂動起來了 💃"
            PICNIC_DAY -> "我也想去野餐了 🧺"
            FATHERS_DAY -> "我也跟家人說謝謝了 👔"
            MOTHERS_DAY -> "我也跟家人說謝謝了 💐"
            PHOTO_DAY -> "我也拍了一張小風景 📷"
            EMOJI_DAY -> "我今天的心情是 😀"
            WILDLIFE_DAY -> "我也去看看身邊的花草 🦒"
            NATURE_DAY -> "我也去綠地走走 🌳"
            WOMENS_DAY -> "也祝你今天開心 🌷"
            MILK_DAY -> "我也喝一杯 🥛"
            YOUTH_DAY -> "一起保持活力 ✨"
            MOUNTAIN_DAY -> "改天一起去走走 ⛰️"
            PENGUIN_DAY -> "一起搖搖擺擺 🐧"
            DOG_DAY -> "一起開心搖尾巴 🐶"
            POLAR_BEAR_DAY -> "你也要穿暖暖 🐻‍❄️"
            THEATRE_DAY -> "一起當自己的主角 🎭"
            SPACE_DAY -> "一起看看天空 🚀"
            TURTLE_DAY -> "一起慢慢來 🐢"
            JAZZ_DAY -> "一起聽首音樂 🎷"
            CAT_DAY -> "一起當隻放鬆的貓 🐱"
            WEATHER_DAY -> "一起看看天氣 🌦️"
            SLOTH_DAY -> "一起慢慢來 🦥"
            LITERACY_DAY -> "也寫一句給你 ✏️"
            CHESS_DAY -> "來下一盤 ♟️"
            SCIENCE_DAY -> "一起保持好奇 🔬"
            ART_DAY -> "一起欣賞美 🖼️"
            TREE_DAY -> "一起種點綠意 🌲"
            MATH_DAY -> "一起動動腦 🔢"
            CHARITY_DAY -> "一起分享善意 🕊️"
            TOLERANCE_DAY -> "互相接納 🧡"
            LION_DAY -> "一起勇敢一點 🦁"
            GORILLA_DAY -> "一起溫柔又強壯 🦍"
            JELLYFISH_DAY -> "一起慢慢漂 🪼"
            OWL_DAY -> "今晚一起早點睡 🦉"
            WIND_DAY -> "一起出去吹吹風 🌬️"
            HEALTH_DAY -> "你也要好好照顧自己 💚"
            GOODNIGHT -> "也說晚安 🌙"
            GOOD_MORNING -> "也說早安 ☀️"
            HIGH_FIVE -> "擊掌回去 ✋"
            HELLO -> "也打個招呼 👋"
            YEAR_THANKS -> "也謝謝你 🙏"
            CHALLENGE_CHEER -> "一起打勾 💪"
            HUG -> "也抱抱你 🤗"
            HAPPY_TOO -> "也一起開心 😄"
            WATER_CHEERS -> "也乾杯 🥤"
            ANNIVERSARY -> "也祝紀念日快樂 🎉"
            // 被揪吃飯或散步：回送同一種，等於說「好呀」。
            LUNCH, DINNER -> "好呀，一起吃 🍽️"
            WEEKEND_WALK -> "好呀，一起走 🚶"
            STRETCH -> "好，一起動一動 🙆"
            HAPPY_WEEKEND -> "也祝你週末愉快 🎉"
            FRUIT -> "好，一起吃水果 🍎"
            VEGGIE -> "好，一起多吃青菜 🥦"
            EVENING_WALK -> "好，一起去散步 🌙"
            BRUNCH -> "好呀，一起吃早午餐 🥞"
            MEAL_PREP -> "好，一起準備下週的便當 🍱"
            SLOW_EAT -> "好，我們都慢慢吃 🐢"
            COOK -> "好，我也來煮一道 🍳"
            STAIRS -> "好，我也走一段樓梯 🪜"
            TRY_NEW -> "好，我也試一道新菜 🥗"
            PICNIC -> "好呀，一起去野餐 🧺"
            WARM_SOUP -> "你也喝碗熱湯暖暖身 🍲"
            TEA_BREAK -> "一起喝杯茶休息一下 🍵"
            BEDTIME_STRETCH -> "一起拉拉筋，晚安 🧘"
            WATER_BOTTLE -> "你也記得帶水壺 🫗"
            EYE_REST -> "一起讓眼睛休息一下 👀"
            GROCERY -> "好呀，一起去買菜 🛒"
            REST_DAY -> "你也好好放鬆一下 🛋️"
            BENTO -> "好，明天一起帶便當 🍱"
            POSTURE -> "你也坐正、放鬆肩膀 🪑"
            SONG -> "也分享你一首歌 🎵"
            CALL_FAMILY -> "好，我也打給家人 📞"
            LUNCH_NAP -> "我也閉眼休息一下 😴"
            SUNSET -> "我也去看看天空 🌇"
            JOURNAL -> "我也寫一句 ✍️"
            FRESH_AIR -> "我也開窗了 🪟"
            TIDY_UP -> "我也來整理 🧹"
            HOBBY -> "好，我也做點喜歡的事 🎨"
            PLANT_CARE -> "我的植物也喝水了 🪴"
            PRAISE -> "你也超棒的 🌟"
            READ_PAGES -> "我也翻開書了 📖"
            STARGAZE -> "我也抬頭看到月亮了 🌙"
            FUNNY -> "哈哈，我也有一件好笑的事 😄"
            RECIPE -> "我也分享一道給你 🍳"
            THINKING_OF_YOU -> "我也想到你 💭"
            SEND_SMILE -> "也回你一個微笑 🙂"
            PUZZLE -> "我來猜猜看 🧩"
            WEATHER_TALK -> "我也聊聊我的 ⛅"
            COLOR_TALK -> "我也聊聊我的 🖍️"
            SCENT_TALK -> "我也聊聊我的 🌸"
            BREAKFAST_TALK -> "我也聊聊我的 🥐"
            DISCOVERY -> "我也分享一個 🔍"
            ANIMAL_TALK -> "我也聊聊我的 🐨"
            SMALL_WIN -> "我也分享一個 👣"
            SEASON -> "我也聊聊我的 🍂"
            LIFE_TIP -> "我也分享一個 🪄"
            CHILDHOOD -> "我也聊一個 🪁"
            HOMETOWN -> "我也聊聊我的 🏡"
            SHARE_QUOTE -> "我也分享一句 🔖"
            KIND_ACT -> "我也來做一件 💝"
            COMFORT_ITEM -> "我也分享一個 🧸"
            DREAM_PLACE -> "我也想去一個地方 🗺️"
            GRATEFUL -> "我也說一件 🌻"
            DREAM -> "我也說一個 🌠"
            SHARE_PHOTO -> "我也分享一張 📸"
            LOOK_FORWARD -> "我也分享一件 🌈"
            LEARN_NEW -> "我也來學一點 💡"
            SHOW_REC -> "我也推薦一部給你 🎬"
            WEEKEND_PLAN -> "我也說說我的計畫 🗓️"
            SCENERY -> "我也分享一張給你 🏞️"
            BREATHE -> "好，一起深呼吸 🍃"
            PHONE_DOWN -> "好，一起放下手機 📵"
            SUNSHINE -> "好，一起曬太陽 🌤️"
            GOOD_THING -> "好，跟你說一件今天的好事 🌟"
            WARM_UP -> "你也要穿暖喔 🧣"
            COOL_DOWN -> "你也要多喝水、別中暑喔 🧊"
            GOOD_LUCK -> "也祝你順利 🍀"
            WELL_DONE -> "你也辛苦了 🍵"
            NEW_WEEK -> "這週也一起加油 🌱"
            WEEK_THANKS -> "也謝謝你這週 💛"
            // 吃了一樣的東西是互相的：回一句「我也是」。
            SAME_MEAL -> "我也是，好有默契 😆"
            // 夥伴來串門子：換我帶夥伴去回訪。
            VISIT -> "換我去串門子 🐾"
            else -> null
        }

        /** 小工具標題後面的節日小圖示。 */
        fun holidayEmoji(today: Long): String? = when (seasonalWishOn(today)) {
            XMAS -> "🎄"
            NEW_YEAR -> "🎊"
            LUNAR_NEW_YEAR -> "🧧"
            LANTERN -> "🏮"
            DRAGON_BOAT -> "🐉"
            MID_AUTUMN -> "🌕"
            WINTER_SOLSTICE -> "🥣"
            CHILDREN_DAY -> "🎈"
            EARTH_DAY -> "🌍"
            WATER_DAY -> "💧"
            HEALTH_DAY -> "💚"
            TEACHERS_DAY -> "📚"
            FRIENDSHIP_DAY -> "🤝"
            FOOD_DAY -> "🌾"
            HEART_DAY -> "❤️"
            KINDNESS_DAY -> "🌼"
            HAPPINESS_DAY -> "😊"
            SMILE_DAY -> "🙂"
            YOGA_DAY -> "🧘‍♀️"
            SIGHT_DAY -> "👓"
            SLEEP_DAY -> "💤"
            LAUGHTER_DAY -> "😆"
            BIKE_DAY -> "🚲"
            ENVIRONMENT_DAY -> "🌱"
            OCEAN_DAY -> "🌊"
            BOOK_DAY -> "📖"
            DIABETES_DAY -> "💙"
            MENTAL_HEALTH_DAY -> "🫶"
            HELLO_DAY -> "👋"
            GRATITUDE_DAY -> "🙏"
            ANIMAL_DAY -> "🐾"
            FAMILY_DAY -> "🏡"
            VOLUNTEER_DAY -> "🤲"
            TEA_DAY -> "🍵"
            VEG_DAY -> "🥦"
            HUG_DAY -> "🫂"
            BAG_FREE_DAY -> "🛍️"
            BEE_DAY -> "🐝"
            DANCE_DAY -> "💃"
            PICNIC_DAY -> "🧺"
            FATHERS_DAY -> "👔"
            MOTHERS_DAY -> "💐"
            PHOTO_DAY -> "📷"
            EMOJI_DAY -> "😀"
            WILDLIFE_DAY -> "🦒"
            NATURE_DAY -> "🌳"
            WOMENS_DAY -> "🌷"
            MILK_DAY -> "🥛"
            YOUTH_DAY -> "✨"
            MOUNTAIN_DAY -> "⛰️"
            PENGUIN_DAY -> "🐧"
            DOG_DAY -> "🐶"
            POLAR_BEAR_DAY -> "🐻‍❄️"
            THEATRE_DAY -> "🎭"
            SPACE_DAY -> "🚀"
            TURTLE_DAY -> "🐢"
            JAZZ_DAY -> "🎷"
            CAT_DAY -> "🐱"
            WEATHER_DAY -> "🌦️"
            SLOTH_DAY -> "🦥"
            LITERACY_DAY -> "✏️"
            CHESS_DAY -> "♟️"
            SCIENCE_DAY -> "🔬"
            ART_DAY -> "🖼️"
            TREE_DAY -> "🌲"
            MATH_DAY -> "🔢"
            CHARITY_DAY -> "🕊️"
            TOLERANCE_DAY -> "🧡"
            LION_DAY -> "🦁"
            GORILLA_DAY -> "🦍"
            JELLYFISH_DAY -> "🪼"
            OWL_DAY -> "🦉"
            WIND_DAY -> "🌬️"
            YEAR_THANKS -> "🙏"
            else -> null
        }

        /** 節日前一天在我的卡片提一句，好讓你先想想要祝福誰（當天已經是節日就不提）。 */
        fun holidayEveLine(today: Long): String? {
            if (holidayOn(today) != null) return null
            val name = when (holidayOn(today + 1)) {
                XMAS -> "平安夜"
                NEW_YEAR -> "跨年夜"
                LUNAR_NEW_YEAR -> "除夕"
                LANTERN -> "元宵節"
                DRAGON_BOAT -> "端午節"
                MID_AUTUMN -> "中秋節"
                WINTER_SOLSTICE -> "冬至"
                CHILDREN_DAY -> "兒童節"
                EARTH_DAY -> "世界地球日"
                WATER_DAY -> "世界水資源日"
                HEALTH_DAY -> "世界衛生日"
                TEACHERS_DAY -> "教師節"
                FRIENDSHIP_DAY -> "友誼日"
                FOOD_DAY -> "世界糧食日"
                HEART_DAY -> "世界心臟日"
                KINDNESS_DAY -> "世界善待日"
                HAPPINESS_DAY -> "國際幸福日"
                SMILE_DAY -> "世界微笑日"
                YOGA_DAY -> "國際瑜伽日"
                SIGHT_DAY -> "世界視覺日"
                SLEEP_DAY -> "世界睡眠日"
                LAUGHTER_DAY -> "世界大笑日"
                BIKE_DAY -> "世界自行車日"
                ENVIRONMENT_DAY -> "世界環境日"
                OCEAN_DAY -> "世界海洋日"
                BOOK_DAY -> "世界閱讀日"
                DIABETES_DAY -> "世界糖尿病日"
                MENTAL_HEALTH_DAY -> "世界心理健康日"
                HELLO_DAY -> "世界問候日"
                GRATITUDE_DAY -> "世界感恩日"
                ANIMAL_DAY -> "世界動物日"
                FAMILY_DAY -> "國際家庭日"
                VOLUNTEER_DAY -> "國際志工日"
                TEA_DAY -> "國際茶日"
                VEG_DAY -> "世界蔬食日"
                HUG_DAY -> "國際擁抱日"
                BAG_FREE_DAY -> "國際無塑袋日"
                BEE_DAY -> "世界蜜蜂日"
                DANCE_DAY -> "國際舞蹈日"
                PICNIC_DAY -> "國際野餐日"
                FATHERS_DAY -> "父親節"
                MOTHERS_DAY -> "母親節"
                PHOTO_DAY -> "世界攝影日"
                EMOJI_DAY -> "世界表情符號日"
                WILDLIFE_DAY -> "世界野生動植物日"
                NATURE_DAY -> "世界自然保育日"
                WOMENS_DAY -> "婦女節"
                MILK_DAY -> "世界牛奶日"
                YOUTH_DAY -> "國際青年日"
                MOUNTAIN_DAY -> "國際山岳日"
                PENGUIN_DAY -> "世界企鵝日"
                DOG_DAY -> "國際狗狗日"
                POLAR_BEAR_DAY -> "國際北極熊日"
                THEATRE_DAY -> "世界戲劇日"
                SPACE_DAY -> "國際太空日"
                TURTLE_DAY -> "世界海龜日"
                JAZZ_DAY -> "國際爵士樂日"
                CAT_DAY -> "國際貓咪日"
                WEATHER_DAY -> "世界氣象日"
                SLOTH_DAY -> "國際樹懶日"
                LITERACY_DAY -> "國際識字日"
                CHESS_DAY -> "國際象棋日"
                SCIENCE_DAY -> "世界科學日"
                ART_DAY -> "世界藝術日"
                TREE_DAY -> "植樹節"
                MATH_DAY -> "國際數學日"
                CHARITY_DAY -> "國際慈善日"
                TOLERANCE_DAY -> "國際包容日"
                LION_DAY -> "世界獅子日"
                GORILLA_DAY -> "世界大猩猩日"
                JELLYFISH_DAY -> "世界水母日"
                OWL_DAY -> "國際貓頭鷹日"
                WIND_DAY -> "世界風日"
                else -> return null
            }
            return "${holidayEmoji(today + 1) ?: "🎉"} 明天就是$name，記得祝福好友"
        }

        /** 我的卡片：今天收到幾份節日祝福。 */
        fun holidayReceivedLine(type: FriendInteraction?, count: Int): String? {
            if (type == null || count <= 0) return null
            return when (type) {
                XMAS -> "今天收到 $count 份聖誕祝福 🎄"
                NEW_YEAR -> "今天收到 $count 份新年祝福 🎊"
                LUNAR_NEW_YEAR -> "今天收到 $count 份新春祝福 🧧"
                LANTERN -> "今天收到 $count 份元宵祝福 🏮"
                DRAGON_BOAT -> "今天收到 $count 份端午祝福 🐉"
                MID_AUTUMN -> "今天收到 $count 份中秋祝福 🌕"
                WINTER_SOLSTICE -> "今天收到 $count 份冬至祝福 🥣"
                CHILDREN_DAY -> "今天收到 $count 份兒童節祝福 🎈"
                EARTH_DAY -> "今天收到 $count 份地球日祝福 🌍"
                WATER_DAY -> "今天收到 $count 份世界水日祝福 💧"
                HEALTH_DAY -> "今天收到 $count 份世界衛生日的關心 💚"
                TEACHERS_DAY -> "今天收到 $count 份教師節祝福 📚"
                FRIENDSHIP_DAY -> "今天收到 $count 份友誼日祝福 🤝"
                FOOD_DAY -> "今天收到 $count 份糧食日祝福 🌾"
                HEART_DAY -> "今天收到 $count 份心臟日關心 ❤️"
                KINDNESS_DAY -> "今天收到 $count 份溫柔的祝福 🌼"
                HAPPINESS_DAY -> "今天收到 $count 份幸福祝福 😊"
                SMILE_DAY -> "今天收到 $count 個微笑 🙂"
                YOGA_DAY -> "今天收到 $count 份瑜伽日祝福 🧘‍♀️"
                SIGHT_DAY -> "今天收到 $count 份護眼提醒 👓"
                SLEEP_DAY -> "今天收到 $count 份好眠祝福 💤"
                LAUGHTER_DAY -> "今天收到 $count 份笑聲 😆"
                BIKE_DAY -> "今天收到 $count 個騎車邀約 🚲"
                ENVIRONMENT_DAY -> "今天收到 $count 份環境日祝福 🌱"
                OCEAN_DAY -> "今天收到 $count 份海洋日祝福 🌊"
                BOOK_DAY -> "今天收到 $count 份閱讀日祝福 📖"
                DIABETES_DAY -> "今天收到 $count 份健康提醒 💙"
                MENTAL_HEALTH_DAY -> "今天收到 $count 份關心 🫶"
                HELLO_DAY -> "今天收到 $count 聲哈囉 👋"
                GRATITUDE_DAY -> "今天收到 $count 份感謝 🙏"
                ANIMAL_DAY -> "今天夥伴收到 $count 聲問好 🐾"
                FAMILY_DAY -> "今天收到 $count 份給家人的祝福 🏡"
                VOLUNTEER_DAY -> "今天收到 $count 聲謝謝 🤲"
                TEA_DAY -> "今天收到 $count 杯好茶 🍵"
                VEG_DAY -> "今天收到 $count 份蔬菜祝福 🥦"
                HUG_DAY -> "今天收到 $count 個擁抱 🫂"
                BAG_FREE_DAY -> "今天收到 $count 份環保提醒 🛍️"
                BEE_DAY -> "今天收到 $count 份蜜蜂日祝福 🐝"
                DANCE_DAY -> "今天收到 $count 份跳舞邀請 💃"
                PICNIC_DAY -> "今天收到 $count 份野餐邀請 🧺"
                FATHERS_DAY -> "今天收到 $count 份父親節祝福 👔"
                MOTHERS_DAY -> "今天收到 $count 份母親節祝福 💐"
                PHOTO_DAY -> "今天收到 $count 份攝影日祝福 📷"
                EMOJI_DAY -> "今天收到 $count 個表情祝福 😀"
                WILDLIFE_DAY -> "今天收到 $count 份野生動植物日祝福 🦒"
                NATURE_DAY -> "今天收到 $count 份自然保育日祝福 🌳"
                WOMENS_DAY -> "今天收到 $count 份婦女節祝福 🌷"
                MILK_DAY -> "今天收到 $count 份牛奶日祝福 🥛"
                YOUTH_DAY -> "今天收到 $count 份青年日祝福 ✨"
                MOUNTAIN_DAY -> "今天收到 $count 份山岳日祝福 ⛰️"
                PENGUIN_DAY -> "今天收到 $count 份企鵝日祝福 🐧"
                DOG_DAY -> "今天收到 $count 份狗狗日祝福 🐶"
                POLAR_BEAR_DAY -> "今天收到 $count 份北極熊日祝福 🐻‍❄️"
                THEATRE_DAY -> "今天收到 $count 份戲劇日祝福 🎭"
                SPACE_DAY -> "今天收到 $count 份太空日祝福 🚀"
                TURTLE_DAY -> "今天收到 $count 份海龜日祝福 🐢"
                JAZZ_DAY -> "今天收到 $count 份爵士樂日祝福 🎷"
                CAT_DAY -> "今天收到 $count 份貓咪日祝福 🐱"
                WEATHER_DAY -> "今天收到 $count 份氣象日祝福 🌦️"
                SLOTH_DAY -> "收到慢慢來的祝福"
                LITERACY_DAY -> "收到一句手寫心意"
                CHESS_DAY -> "收到下棋邀約"
                SCIENCE_DAY -> "收到好奇心祝福"
                ART_DAY -> "收到藝術日祝福"
                TREE_DAY -> "收到植樹節祝福"
                MATH_DAY -> "收到國際數學日祝福"
                CHARITY_DAY -> "收到國際慈善日祝福"
                TOLERANCE_DAY -> "收到國際包容日祝福"
                LION_DAY -> "收到世界獅子日祝福"
                GORILLA_DAY -> "收到世界大猩猩日祝福"
                JELLYFISH_DAY -> "收到世界水母日祝福"
                OWL_DAY -> "收到國際貓頭鷹日的問候"
                WIND_DAY -> "收到世界風日的問候"
                YEAR_THANKS -> "今天收到 $count 份年末感謝 🙏"
                else -> null
            }
        }

        /** 農曆正月初一（國曆日期）；只列到 2030，之後沒有就不顯示。 */
        private val LUNAR_NEW_YEAR_DAYS = listOf(
            java.time.LocalDate.of(2027, 2, 6),
            java.time.LocalDate.of(2028, 1, 26),
            java.time.LocalDate.of(2029, 2, 13),
            java.time.LocalDate.of(2030, 2, 3),
        ).map { it.toEpochDay() }

        /** 元宵節（國曆日期）；只列到 2030。 */
        private val LANTERN_DAYS = listOf(
            java.time.LocalDate.of(2027, 2, 20),
            java.time.LocalDate.of(2028, 2, 9),
            java.time.LocalDate.of(2029, 2, 27),
            java.time.LocalDate.of(2030, 2, 17),
        ).map { it.toEpochDay() }

        /** 端午節（國曆日期）；只列到 2030。 */
        private val DRAGON_BOAT_DAYS = listOf(
            java.time.LocalDate.of(2027, 6, 9),
            java.time.LocalDate.of(2028, 5, 28),
            java.time.LocalDate.of(2029, 6, 16),
            java.time.LocalDate.of(2030, 6, 5),
        ).map { it.toEpochDay() }

        /** 中秋節（國曆日期）；只列到 2030。 */
        private val MID_AUTUMN_DAYS = listOf(
            java.time.LocalDate.of(2027, 9, 15),
            java.time.LocalDate.of(2028, 10, 3),
            java.time.LocalDate.of(2029, 9, 22),
            java.time.LocalDate.of(2030, 9, 12),
        ).map { it.toEpochDay() }

        /** 冬至（台灣時間的國曆日期，用天文曆算出）；只列到 2030。 */
        private val WINTER_SOLSTICE_DAYS = listOf(
            java.time.LocalDate.of(2027, 12, 22),
            java.time.LocalDate.of(2028, 12, 21),
            java.time.LocalDate.of(2029, 12, 21),
            java.time.LocalDate.of(2030, 12, 22),
        ).map { it.toEpochDay() }

        /** 除夕到初三（初一前一天到初一後兩天）。 */
        fun isLunarNewYear(today: Long): Boolean = LUNAR_NEW_YEAR_DAYS.any { today in (it - 1)..(it + 2) }

        /** 今天應景的祝福：節日當天是節日祝福，年末是「謝謝今年」。 */
        fun seasonalWishOn(today: Long): FriendInteraction? = holidayOn(today) ?: if (isYearEnd(today)) YEAR_THANKS else null

        /** 今天有對應的節日祝福嗎（平安夜／聖誕、跨年夜／元旦）。 */
        fun holidayOn(today: Long): FriendInteraction? {
            val d = java.time.LocalDate.ofEpochDay(today)
            return when {
                d.monthValue == 12 && d.dayOfMonth in 24..25 -> XMAS
                (d.monthValue == 12 && d.dayOfMonth == 31) || (d.monthValue == 1 && d.dayOfMonth == 1) -> NEW_YEAR
                isLunarNewYear(today) -> LUNAR_NEW_YEAR
                today in LANTERN_DAYS -> LANTERN
                today in DRAGON_BOAT_DAYS -> DRAGON_BOAT
                today in MID_AUTUMN_DAYS -> MID_AUTUMN
                today in WINTER_SOLSTICE_DAYS -> WINTER_SOLSTICE
                d.monthValue == 4 && d.dayOfMonth == 4 -> CHILDREN_DAY
                d.monthValue == 4 && d.dayOfMonth == 22 -> EARTH_DAY
                d.monthValue == 3 && d.dayOfMonth == 22 -> WATER_DAY
                d.monthValue == 4 && d.dayOfMonth == 7 -> HEALTH_DAY
                d.monthValue == 9 && d.dayOfMonth == 28 -> TEACHERS_DAY
                d.monthValue == 7 && d.dayOfMonth == 30 -> FRIENDSHIP_DAY
                d.monthValue == 10 && d.dayOfMonth == 16 -> FOOD_DAY
                d.monthValue == 9 && d.dayOfMonth == 29 -> HEART_DAY
                d.monthValue == 11 && d.dayOfMonth == 13 -> KINDNESS_DAY
                d.monthValue == 3 && d.dayOfMonth == 20 -> HAPPINESS_DAY
                d.monthValue == 10 && d.dayOfMonth <= 7 && d.dayOfWeek == java.time.DayOfWeek.FRIDAY -> SMILE_DAY
                d.monthValue == 6 && d.dayOfMonth == 21 -> YOGA_DAY
                d.monthValue == 10 && d.dayOfMonth in 8..14 && d.dayOfWeek == java.time.DayOfWeek.THURSDAY -> SIGHT_DAY
                d.monthValue == 3 && d.dayOfMonth in 13..19 && d.dayOfWeek == java.time.DayOfWeek.FRIDAY -> SLEEP_DAY
                d.monthValue == 5 && d.dayOfMonth <= 7 && d.dayOfWeek == java.time.DayOfWeek.SUNDAY -> LAUGHTER_DAY
                d.monthValue == 6 && d.dayOfMonth == 3 -> BIKE_DAY
                d.monthValue == 6 && d.dayOfMonth == 5 -> ENVIRONMENT_DAY
                d.monthValue == 6 && d.dayOfMonth == 8 -> OCEAN_DAY
                d.monthValue == 4 && d.dayOfMonth == 23 -> BOOK_DAY
                d.monthValue == 11 && d.dayOfMonth == 14 -> DIABETES_DAY
                d.monthValue == 10 && d.dayOfMonth == 10 -> MENTAL_HEALTH_DAY
                d.monthValue == 11 && d.dayOfMonth == 21 -> HELLO_DAY
                d.monthValue == 9 && d.dayOfMonth == 21 -> GRATITUDE_DAY
                d.monthValue == 10 && d.dayOfMonth == 4 -> ANIMAL_DAY
                d.monthValue == 5 && d.dayOfMonth == 15 -> FAMILY_DAY
                d.monthValue == 12 && d.dayOfMonth == 5 -> VOLUNTEER_DAY
                d.monthValue == 5 && d.dayOfMonth == 21 -> TEA_DAY
                d.monthValue == 11 && d.dayOfMonth == 1 -> VEG_DAY
                d.monthValue == 1 && d.dayOfMonth == 21 -> HUG_DAY
                d.monthValue == 7 && d.dayOfMonth == 3 -> BAG_FREE_DAY
                d.monthValue == 5 && d.dayOfMonth == 20 -> BEE_DAY
                d.monthValue == 4 && d.dayOfMonth == 29 -> DANCE_DAY
                d.monthValue == 6 && d.dayOfMonth == 18 -> PICNIC_DAY
                d.monthValue == 8 && d.dayOfMonth == 8 -> FATHERS_DAY
                d.monthValue == 5 && d.dayOfMonth in 8..14 && d.dayOfWeek == java.time.DayOfWeek.SUNDAY -> MOTHERS_DAY
                d.monthValue == 8 && d.dayOfMonth == 19 -> PHOTO_DAY
                d.monthValue == 7 && d.dayOfMonth == 17 -> EMOJI_DAY
                d.monthValue == 3 && d.dayOfMonth == 3 -> WILDLIFE_DAY
                d.monthValue == 7 && d.dayOfMonth == 28 -> NATURE_DAY
                d.monthValue == 3 && d.dayOfMonth == 8 -> WOMENS_DAY
                d.monthValue == 6 && d.dayOfMonth == 1 -> MILK_DAY
                d.monthValue == 8 && d.dayOfMonth == 12 -> YOUTH_DAY
                d.monthValue == 12 && d.dayOfMonth == 11 -> MOUNTAIN_DAY
                d.monthValue == 4 && d.dayOfMonth == 25 -> PENGUIN_DAY
                d.monthValue == 8 && d.dayOfMonth == 26 -> DOG_DAY
                d.monthValue == 2 && d.dayOfMonth == 27 -> POLAR_BEAR_DAY
                d.monthValue == 3 && d.dayOfMonth == 27 -> THEATRE_DAY
                d.monthValue == 4 && d.dayOfMonth == 12 -> SPACE_DAY
                d.monthValue == 5 && d.dayOfMonth == 23 -> TURTLE_DAY
                d.monthValue == 4 && d.dayOfMonth == 30 -> JAZZ_DAY
                d.monthValue == 10 && d.dayOfMonth == 29 -> CAT_DAY
                d.monthValue == 3 && d.dayOfMonth == 23 -> WEATHER_DAY
                d.monthValue == 10 && d.dayOfMonth == 20 -> SLOTH_DAY
                d.monthValue == 9 && d.dayOfMonth == 8 -> LITERACY_DAY
                d.monthValue == 7 && d.dayOfMonth == 20 -> CHESS_DAY
                d.monthValue == 11 && d.dayOfMonth == 10 -> SCIENCE_DAY
                d.monthValue == 4 && d.dayOfMonth == 15 -> ART_DAY
                d.monthValue == 3 && d.dayOfMonth == 12 -> TREE_DAY
                d.monthValue == 3 && d.dayOfMonth == 14 -> MATH_DAY
                d.monthValue == 9 && d.dayOfMonth == 5 -> CHARITY_DAY
                d.monthValue == 11 && d.dayOfMonth == 16 -> TOLERANCE_DAY
                d.monthValue == 8 && d.dayOfMonth == 10 -> LION_DAY
                d.monthValue == 9 && d.dayOfMonth == 24 -> GORILLA_DAY
                d.monthValue == 11 && d.dayOfMonth == 3 -> JELLYFISH_DAY
                d.monthValue == 8 && d.dayOfMonth == 4 -> OWL_DAY
                d.monthValue == 6 && d.dayOfMonth == 15 -> WIND_DAY
                else -> null
            }
        }

        /** 聖誕節過後、跨年前（12/26–12/30）是年末道謝的日子。 */
        fun isYearEnd(today: Long): Boolean {
            val d = java.time.LocalDate.ofEpochDay(today)
            return d.monthValue == 12 && d.dayOfMonth in 26..30
        }

        /** 年末晚上 7–9 點提醒一次「謝謝今年的好友」，一年最多一次（lastYear 是上次提醒的年份）。 */
        fun shouldRemindYearThanks(today: Long, hour: Int, friendCount: Int, lastYear: Int?): Boolean =
            friendCount > 0 && isYearEnd(today) && hour in 19..21 &&
                lastYear != java.time.LocalDate.ofEpochDay(today).year

        fun suggestedFor(status: FriendStatus, today: Long, hour: Int = -1): List<FriendInteraction> = buildList {
            if (Birthday.isToday(status.birthday, today)) add(BIRTHDAY)
            if (Birthday.daysUntil(status.birthday, today) in 1..3) add(BIRTHDAY_SOON)
            if (FriendDays.isAnniversary(FriendDays.daysTogether(status.friendSinceDay, today))) add(ANNIVERSARY)
            holidayOn(today)?.let { add(it) }
            if (isYearEnd(today)) add(YEAR_THANKS)
            add(CHEER)
            if (status.paused) {
                add(VISIT)
                return@buildList
            }
            if (FriendSquad.nearMilestoneOf(status, today) != null) add(ALMOST)
            if (!status.loggedOn(today)) add(POKE)
            if (!status.waterDoneOn(today)) add(WATER)
            if (status.moodOn(today) in setOf(Mood.TIRED, Mood.STRESSED)) add(HUG)
            if (status.moodOn(today) == Mood.GREAT) add(HAPPY_TOO)
            if (status.moodOn(today) == Mood.HUNGRY) add(EAT_WELL)
            if (status.mealsOn(today).isNotEmpty()) add(MEAL_LIKE)
            if (status.answerOn(today) != null) add(ANSWER_LIKE)
            if (status.badgeOn(today) != null) add(BADGE_CHEER)
            if (status.questsDoneOn(today)) add(QUEST_CLAP)
            if (status.weekGoalOn(today) != null) add(GOAL_CHEER)
            if (hour in GOOD_MORNING_HOURS) add(GOOD_MORNING)
            if (hour in LUNCH_HOURS) add(LUNCH)
            if (hour in DINNER_HOURS) add(DINNER)
            // 對方說累了、或這週的小目標是早點睡，晚上 7／8 點起就可以先說晚安。
            val earlyNight = (status.moodOn(today) == Mood.TIRED && hour in 19..20) ||
                (status.weekGoalOn(today) == WeekGoal.SLEEP && hour == 20)
            if (hour in GOODNIGHT_HOURS || earlyNight) add(GOODNIGHT)
            if (hour in WEEKEND_WALK_HOURS && isWeekend(today)) add(WEEKEND_WALK)
            if (hour in STRETCH_HOURS && !isWeekend(today)) add(STRETCH)
            if (hour in HAPPY_WEEKEND_HOURS && isFriday(today)) add(HAPPY_WEEKEND)
            if (hour in FRUIT_HOURS) add(FRUIT)
            if (hour in VEGGIE_HOURS) add(VEGGIE)
            if (hour in EVENING_WALK_HOURS && !isWeekend(today)) add(EVENING_WALK)
            if (hour in BRUNCH_HOURS && isWeekend(today)) add(BRUNCH)
            if (hour in MEAL_PREP_HOURS && isSunday(today)) add(MEAL_PREP)
            if (hour in SLOW_EAT_HOURS) add(SLOW_EAT)
            if (hour in COOK_HOURS && isWeekend(today)) add(COOK)
            if (hour in STAIRS_HOURS && !isWeekend(today)) add(STAIRS)
            if (hour in TRY_NEW_HOURS && isWednesday(today)) add(TRY_NEW)
            if (hour in PICNIC_HOURS && isWeekend(today) && isMildSeason(today)) add(PICNIC)
            if (hour in WARM_SOUP_HOURS && isWinter(today)) add(WARM_SOUP)
            if (hour in TEA_BREAK_HOURS && !isWeekend(today)) add(TEA_BREAK)
            if (hour in BEDTIME_STRETCH_HOURS) add(BEDTIME_STRETCH)
            if (hour in WATER_BOTTLE_HOURS && !isWeekend(today)) add(WATER_BOTTLE)
            if (hour in EYE_REST_HOURS && !isWeekend(today)) add(EYE_REST)
            if (hour in GROCERY_HOURS && isWeekend(today)) add(GROCERY)
            if (hour in REST_DAY_HOURS && isSunday(today)) add(REST_DAY)
            if (hour in BENTO_HOURS && isSunday(today)) add(BENTO)
            if (hour in POSTURE_HOURS && !isWeekend(today)) add(POSTURE)
            if (hour in SONG_HOURS) add(SONG)
            if (hour in CALL_FAMILY_HOURS && isWeekend(today)) add(CALL_FAMILY)
            if (hour in LUNCH_NAP_HOURS && !isWeekend(today)) add(LUNCH_NAP)
            if (hour in SUNSET_HOURS) add(SUNSET)
            if (hour in JOURNAL_HOURS) add(JOURNAL)
            if (hour in FRESH_AIR_HOURS) add(FRESH_AIR)
            if (hour in TIDY_UP_HOURS && isWeekend(today)) add(TIDY_UP)
            if (hour in HOBBY_HOURS && isWeekend(today)) add(HOBBY)
            if (hour in PLANT_CARE_HOURS && isWeekend(today)) add(PLANT_CARE)
            if (hour in PRAISE_HOURS && !isWeekend(today)) add(PRAISE)
            if (hour in READ_PAGES_HOURS && isWeekend(today)) add(READ_PAGES)
            if (hour in STARGAZE_HOURS && isWeekend(today)) add(STARGAZE)
            if (hour in FUNNY_HOURS && !isWeekend(today)) add(FUNNY)
            if (hour in RECIPE_HOURS && isWeekend(today)) add(RECIPE)
            if (hour in THINKING_OF_YOU_HOURS && !isWeekend(today)) add(THINKING_OF_YOU)
            if (hour in SEND_SMILE_HOURS && !isWeekend(today)) add(SEND_SMILE)
            if (hour in PUZZLE_HOURS && isWeekend(today)) add(PUZZLE)
            if (hour in WEATHER_TALK_HOURS && isWeekend(today)) add(WEATHER_TALK)
            if (hour in COLOR_TALK_HOURS && !isWeekend(today)) add(COLOR_TALK)
            if (hour in SCENT_TALK_HOURS && !isWeekend(today)) add(SCENT_TALK)
            if (hour in BREAKFAST_TALK_HOURS && isWeekend(today)) add(BREAKFAST_TALK)
            if (hour in DISCOVERY_HOURS && isWeekend(today)) add(DISCOVERY)
            if (hour in ANIMAL_TALK_HOURS && !isWeekend(today)) add(ANIMAL_TALK)
            if (hour in SMALL_WIN_HOURS && isWeekend(today)) add(SMALL_WIN)
            if (hour in SEASON_HOURS && !isWeekend(today)) add(SEASON)
            if (hour in LIFE_TIP_HOURS && !isWeekend(today)) add(LIFE_TIP)
            if (hour in CHILDHOOD_HOURS && !isWeekend(today)) add(CHILDHOOD)
            if (hour in HOMETOWN_HOURS && isWeekend(today)) add(HOMETOWN)
            if (hour in SHARE_QUOTE_HOURS && isWeekend(today)) add(SHARE_QUOTE)
            if (hour in KIND_ACT_HOURS && isWeekend(today)) add(KIND_ACT)
            if (hour in COMFORT_ITEM_HOURS && !isWeekend(today)) add(COMFORT_ITEM)
            if (hour in DREAM_PLACE_HOURS && isWeekend(today)) add(DREAM_PLACE)
            if (hour in GRATEFUL_HOURS && !isWeekend(today)) add(GRATEFUL)
            if (hour in DREAM_HOURS && isWeekend(today)) add(DREAM)
            if (hour in SHARE_PHOTO_HOURS && !isWeekend(today)) add(SHARE_PHOTO)
            if (hour in LOOK_FORWARD_HOURS && !isWeekend(today)) add(LOOK_FORWARD)
            if (hour in LEARN_NEW_HOURS && !isWeekend(today)) add(LEARN_NEW)
            if (hour in SHOW_REC_HOURS && isWeekend(today)) add(SHOW_REC)
            if (hour in WEEKEND_PLAN_HOURS && java.time.LocalDate.ofEpochDay(today).dayOfWeek == java.time.DayOfWeek.FRIDAY) add(WEEKEND_PLAN)
            if (hour in SCENERY_HOURS && isWeekend(today)) add(SCENERY)
            if (status.moodOn(today) == Mood.STRESSED) add(BREATHE)
            if (hour in PHONE_DOWN_HOURS) add(PHONE_DOWN)
            if (hour in SUNSHINE_HOURS && !isWeekend(today)) add(SUNSHINE)
            if (hour in GOOD_THING_HOURS) add(GOOD_THING)
            if (hour in WARM_UP_HOURS && isWinter(today)) add(WARM_UP)
            if (hour in COOL_DOWN_HOURS && isSummer(today)) add(COOL_DOWN)
            if (hour in GOOD_LUCK_HOURS && !isWeekend(today)) add(GOOD_LUCK)
            if (hour in WELL_DONE_HOURS && !isWeekend(today)) add(WELL_DONE)
            if (hour in NEW_WEEK_HOURS && isMonday(today)) add(NEW_WEEK)
            if (hour in WEEK_THANKS_HOURS && isSunday(today)) add(WEEK_THANKS)
            add(VISIT)
            if (status.loggedOn(today) && status.streak >= 3) add(HIGH_FIVE)
        }
    }
}

/** 好友清單的排序方式。 */
enum class FriendSort(val label: String) {
    NAME("名稱"),
    NOT_LOGGED("還沒記錄"),
    RECENT("最近活躍"),
    /** 最久沒互動的排前面，從沒互動過的排最前。 */
    MISSED("好久沒聊"),
    /** 成為好友最久的排前面；還沒有日期的排最後。 */
    OLDEST("老朋友"),
    /** 這週有小目標的排前面，同一個小目標的排在一起。 */
    WEEK_GOAL("小目標"),
    /** 生日最近的排前面（今天生日最前）；沒填生日的排最後。 */
    BIRTHDAY("生日快到"),
    /** 一起進行中的挑戰最多的排前面；同樣多時，對方今天還沒打勾的排前面（方便幫忙加油）。 */
    CHALLENGE("一起挑戰"),
    /** 今天說累了或有壓力的排前面，其次是好幾天沒記錄的，方便關心一下。 */
    CARE("需要關心"),
    /** 今天回答了今日一問的排前面，其次是還沒回答的（方便問問），暫停分享的排最後。 */
    ANSWER("今日一問"),
    ;

    /** 依選的方式排序；置頂的好友永遠排最前面（彼此之間照同樣方式排）。 */
    fun apply(
        friends: List<FriendStatus>,
        today: Long,
        pinned: Set<String> = emptySet(),
        lastInteraction: Map<String, Long?> = emptyMap(),
        challenges: List<Challenge> = emptyList(),
    ): List<FriendStatus> {
        val sorted = when (this) {
            NAME -> friends.sortedBy { it.name }
            NOT_LOGGED -> friends.sortedWith(compareBy<FriendStatus> { it.paused || it.loggedOn(today) }.thenBy { it.name })
            RECENT -> friends.sortedByDescending { it.updatedAtMillis ?: 0L }
            MISSED -> friends.sortedWith(compareBy<FriendStatus> { lastInteraction[it.uid] ?: Long.MIN_VALUE }.thenBy { it.name })
            OLDEST -> friends.sortedWith(compareBy<FriendStatus> { it.friendSinceDay ?: Long.MAX_VALUE }.thenBy { it.name })
            WEEK_GOAL -> friends.sortedWith(compareBy<FriendStatus> { it.weekGoalOn(today)?.ordinal ?: Int.MAX_VALUE }.thenBy { it.name })
            BIRTHDAY -> friends.sortedWith(compareBy<FriendStatus> { Birthday.daysUntil(it.birthday, today) ?: Int.MAX_VALUE }.thenBy { it.name })
            ANSWER -> friends.sortedWith(
                compareBy<FriendStatus> { f ->
                    when {
                        f.paused -> 2
                        f.answerOn(today) != null -> 0
                        else -> 1
                    }
                }.thenBy { it.name },
            )
            CARE -> friends.sortedWith(
                compareBy<FriendStatus> { f ->
                    when {
                        f.paused -> 3
                        f.moodOn(today) in setOf(Mood.TIRED, Mood.STRESSED) -> 0
                        f.lastLoggedDay?.let { today - it in FriendFeed.MISSING_DAYS..FriendFeed.MISSING_MAX_DAYS } == true -> 1
                        else -> 2
                    }
                }.thenBy { it.name },
            )
            CHALLENGE -> friends.sortedWith(
                compareByDescending<FriendStatus> { ChallengeTogether.shared(challenges, it.uid, today).size }
                    .thenBy { f -> ChallengeTogether.shared(challenges, f.uid, today).all { c -> c.members.any { it.uid == f.uid && today in it.doneDays } } }
                    .thenBy { it.name },
            )
        }
        return if (pinned.isEmpty()) sorted else sorted.sortedBy { it.uid !in pinned }
    }
}
