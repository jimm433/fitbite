package app.fitbite.core.data

import android.content.Context

/** 本機統計：送出過幾次好友互動（給成就徽章用，不上傳）。 */
object SocialStats {
    private const val PREFS = "social_stats"
    private const val KEY_SENT = "interactions_sent"

    fun interactionsSent(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_SENT, 0)

    /** 某一種互動送出過幾次（[type] 是 FriendInteraction 名稱）。 */
    fun sentOfType(context: Context, type: String): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("$KEY_TYPE_PREFIX$type", 0)

    fun recordSent(context: Context, type: String? = null) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = java.time.LocalDate.now().toEpochDay()
        val dayKey = "$KEY_DAY_PREFIX$today"
        val edit = prefs.edit()
            .putInt(KEY_SENT, prefs.getInt(KEY_SENT, 0) + 1)
            .putInt(dayKey, prefs.getInt(dayKey, 0) + 1)
        if (type != null) edit.putInt("$KEY_TYPE_PREFIX$type", prefs.getInt("$KEY_TYPE_PREFIX$type", 0) + 1)
        if (type != null && app.fitbite.core.domain.WeeklyRecap.HABIT_TYPES.any { it.name == type }) {
            val habitKey = "$KEY_HABIT_DAY_PREFIX$today"
            edit.putInt(habitKey, prefs.getInt(habitKey, 0) + 1)
        }
        if (type == "QUEST_CLAP") {
            val clapKey = "$KEY_CLAP_DAY_PREFIX$today"
            edit.putInt(clapKey, prefs.getInt(clapKey, 0) + 1)
        }
        if (type == "MEAL_PREP") {
            val prepKey = "$KEY_MEAL_PREP_DAY_PREFIX$today"
            edit.putInt(prepKey, prefs.getInt(prepKey, 0) + 1)
        }
        if (type == "SLOW_EAT") {
            val slowKey = "$KEY_SLOW_EAT_DAY_PREFIX$today"
            edit.putInt(slowKey, prefs.getInt(slowKey, 0) + 1)
        }
        if (type == "COOK") {
            val cookKey = "$KEY_COOK_DAY_PREFIX$today"
            edit.putInt(cookKey, prefs.getInt(cookKey, 0) + 1)
        }
        if (type == "STAIRS") {
            val stairsKey = "$KEY_STAIRS_DAY_PREFIX$today"
            edit.putInt(stairsKey, prefs.getInt(stairsKey, 0) + 1)
        }
        if (type == "TRY_NEW") {
            val tryKey = "$KEY_TRY_NEW_DAY_PREFIX$today"
            edit.putInt(tryKey, prefs.getInt(tryKey, 0) + 1)
        }
        if (type == "PICNIC") {
            val picnicKey = "$KEY_PICNIC_DAY_PREFIX$today"
            edit.putInt(picnicKey, prefs.getInt(picnicKey, 0) + 1)
        }
        if (type == "WARM_SOUP") {
            val soupKey = "$KEY_WARM_SOUP_DAY_PREFIX$today"
            edit.putInt(soupKey, prefs.getInt(soupKey, 0) + 1)
        }
        if (type == "TEA_BREAK") {
            val teaKey = "$KEY_TEA_BREAK_DAY_PREFIX$today"
            edit.putInt(teaKey, prefs.getInt(teaKey, 0) + 1)
        }
        if (type == "BEDTIME_STRETCH") {
            val bedKey = "$KEY_BEDTIME_STRETCH_DAY_PREFIX$today"
            edit.putInt(bedKey, prefs.getInt(bedKey, 0) + 1)
        }
        if (type == "WATER_BOTTLE") {
            val bottleKey = "$KEY_WATER_BOTTLE_DAY_PREFIX$today"
            edit.putInt(bottleKey, prefs.getInt(bottleKey, 0) + 1)
        }
        if (type == "EYE_REST") {
            val eyeKey = "$KEY_EYE_REST_DAY_PREFIX$today"
            edit.putInt(eyeKey, prefs.getInt(eyeKey, 0) + 1)
        }
        if (type == "GROCERY") {
            val groceryKey = "$KEY_GROCERY_DAY_PREFIX$today"
            edit.putInt(groceryKey, prefs.getInt(groceryKey, 0) + 1)
        }
        if (type == "REST_DAY") {
            val restDayKey = "$KEY_REST_DAY_DAY_PREFIX$today"
            edit.putInt(restDayKey, prefs.getInt(restDayKey, 0) + 1)
        }
        if (type == "BENTO") {
            val bentoKey = "$KEY_BENTO_DAY_PREFIX$today"
            edit.putInt(bentoKey, prefs.getInt(bentoKey, 0) + 1)
        }
        if (type == "POSTURE") {
            val postureKey = "$KEY_POSTURE_DAY_PREFIX$today"
            edit.putInt(postureKey, prefs.getInt(postureKey, 0) + 1)
        }
        if (type == "SONG") {
            val songKey = "$KEY_SONG_DAY_PREFIX$today"
            edit.putInt(songKey, prefs.getInt(songKey, 0) + 1)
        }
        if (type == "CALL_FAMILY") {
            val familyKey = "$KEY_CALL_FAMILY_DAY_PREFIX$today"
            edit.putInt(familyKey, prefs.getInt(familyKey, 0) + 1)
        }
        if (type == "LUNCH_NAP") {
            val napKey = "$KEY_LUNCH_NAP_DAY_PREFIX$today"
            edit.putInt(napKey, prefs.getInt(napKey, 0) + 1)
        }
        if (type == "SUNSET") {
            val sunsetKey = "$KEY_SUNSET_DAY_PREFIX$today"
            edit.putInt(sunsetKey, prefs.getInt(sunsetKey, 0) + 1)
        }
        if (type == "JOURNAL") {
            val journalKey = "$KEY_JOURNAL_DAY_PREFIX$today"
            edit.putInt(journalKey, prefs.getInt(journalKey, 0) + 1)
        }
        if (type == "FRESH_AIR") {
            val freshAirKey = "$KEY_FRESH_AIR_DAY_PREFIX$today"
            edit.putInt(freshAirKey, prefs.getInt(freshAirKey, 0) + 1)
        }
        if (type == "TIDY_UP") {
            val tidyUpKey = "$KEY_TIDY_UP_DAY_PREFIX$today"
            edit.putInt(tidyUpKey, prefs.getInt(tidyUpKey, 0) + 1)
        }
        if (type == "HOBBY") {
            val hobbyKey = "$KEY_HOBBY_DAY_PREFIX$today"
            edit.putInt(hobbyKey, prefs.getInt(hobbyKey, 0) + 1)
        }
        if (type == "PLANT_CARE") {
            val plantKey = "$KEY_PLANT_CARE_DAY_PREFIX$today"
            edit.putInt(plantKey, prefs.getInt(plantKey, 0) + 1)
        }
        if (type == "PRAISE") {
            val praiseKey = "$KEY_PRAISE_DAY_PREFIX$today"
            edit.putInt(praiseKey, prefs.getInt(praiseKey, 0) + 1)
        }
        if (type == "READ_PAGES") {
            val readKey = "$KEY_READ_PAGES_DAY_PREFIX$today"
            edit.putInt(readKey, prefs.getInt(readKey, 0) + 1)
        }
        if (type == "STARGAZE") {
            val starKey = "$KEY_STARGAZE_DAY_PREFIX$today"
            edit.putInt(starKey, prefs.getInt(starKey, 0) + 1)
        }
        if (type == "FUNNY") {
            val funnyKey = "$KEY_FUNNY_DAY_PREFIX$today"
            edit.putInt(funnyKey, prefs.getInt(funnyKey, 0) + 1)
        }
        if (type == "RECIPE") {
            val recipeKey = "$KEY_RECIPE_DAY_PREFIX$today"
            edit.putInt(recipeKey, prefs.getInt(recipeKey, 0) + 1)
        }
        if (type == "THINKING_OF_YOU") {
            val thinkingKey = "$KEY_THINKING_DAY_PREFIX$today"
            edit.putInt(thinkingKey, prefs.getInt(thinkingKey, 0) + 1)
        }
        if (type == "SCENERY") {
            val sceneryKey = "$KEY_SCENERY_DAY_PREFIX$today"
            edit.putInt(sceneryKey, prefs.getInt(sceneryKey, 0) + 1)
        }
        if (type == "SEND_SMILE") {
            val smileKey = "$KEY_SMILE_DAY_PREFIX$today"
            edit.putInt(smileKey, prefs.getInt(smileKey, 0) + 1)
        }
        if (type == "WEEKEND_PLAN") {
            val planKey = "$KEY_WEEKEND_PLAN_DAY_PREFIX$today"
            edit.putInt(planKey, prefs.getInt(planKey, 0) + 1)
        }
        if (type == "SHOW_REC") {
            val recKey = "$KEY_SHOW_REC_DAY_PREFIX$today"
            edit.putInt(recKey, prefs.getInt(recKey, 0) + 1)
        }
        if (type == "LEARN_NEW") {
            val learnKey = "$KEY_LEARN_NEW_DAY_PREFIX$today"
            edit.putInt(learnKey, prefs.getInt(learnKey, 0) + 1)
        }
        if (type == "LOOK_FORWARD") {
            val lookKey = "$KEY_LOOK_FORWARD_DAY_PREFIX$today"
            edit.putInt(lookKey, prefs.getInt(lookKey, 0) + 1)
        }
        if (type == "SHARE_PHOTO") {
            val photoKey = "$KEY_SHARE_PHOTO_DAY_PREFIX$today"
            edit.putInt(photoKey, prefs.getInt(photoKey, 0) + 1)
        }
        if (type == "WEATHER_TALK") {
            val weatherTalksKey = "$KEY_WEATHER_TALK_DAY_PREFIX$today"
            edit.putInt(weatherTalksKey, prefs.getInt(weatherTalksKey, 0) + 1)
        }
        if (type == "COLOR_TALK") {
            val colorTalksKey = "$KEY_COLOR_TALK_DAY_PREFIX$today"
            edit.putInt(colorTalksKey, prefs.getInt(colorTalksKey, 0) + 1)
        }
        if (type == "SCENT_TALK") {
            val scentTalksKey = "$KEY_SCENT_TALK_DAY_PREFIX$today"
            edit.putInt(scentTalksKey, prefs.getInt(scentTalksKey, 0) + 1)
        }
        if (type == "BREAKFAST_TALK") {
            val breakfastTalksKey = "$KEY_BREAKFAST_TALK_DAY_PREFIX$today"
            edit.putInt(breakfastTalksKey, prefs.getInt(breakfastTalksKey, 0) + 1)
        }
        if (type == "DISCOVERY") {
            val discoveriesKey = "$KEY_DISCOVERY_DAY_PREFIX$today"
            edit.putInt(discoveriesKey, prefs.getInt(discoveriesKey, 0) + 1)
        }
        if (type == "ANIMAL_TALK") {
            val animalTalksKey = "$KEY_ANIMAL_TALK_DAY_PREFIX$today"
            edit.putInt(animalTalksKey, prefs.getInt(animalTalksKey, 0) + 1)
        }
        if (type == "SMALL_WIN") {
            val smallWinsKey = "$KEY_SMALL_WIN_DAY_PREFIX$today"
            edit.putInt(smallWinsKey, prefs.getInt(smallWinsKey, 0) + 1)
        }
        if (type == "SEASON") {
            val seasonsKey = "$KEY_SEASON_DAY_PREFIX$today"
            edit.putInt(seasonsKey, prefs.getInt(seasonsKey, 0) + 1)
        }
        if (type == "LIFE_TIP") {
            val lifeTipsKey = "$KEY_LIFE_TIP_DAY_PREFIX$today"
            edit.putInt(lifeTipsKey, prefs.getInt(lifeTipsKey, 0) + 1)
        }
        if (type == "CHILDHOOD") {
            val childhoodsKey = "$KEY_CHILDHOOD_DAY_PREFIX$today"
            edit.putInt(childhoodsKey, prefs.getInt(childhoodsKey, 0) + 1)
        }
        if (type == "HOMETOWN") {
            val hometownsKey = "$KEY_HOMETOWN_DAY_PREFIX$today"
            edit.putInt(hometownsKey, prefs.getInt(hometownsKey, 0) + 1)
        }
        if (type == "SHARE_QUOTE") {
            val quotesSharedKey = "$KEY_SHARE_QUOTE_DAY_PREFIX$today"
            edit.putInt(quotesSharedKey, prefs.getInt(quotesSharedKey, 0) + 1)
        }
        if (type == "KIND_ACT") {
            val kindActsKey = "$KEY_KIND_ACT_DAY_PREFIX$today"
            edit.putInt(kindActsKey, prefs.getInt(kindActsKey, 0) + 1)
        }
        if (type == "COMFORT_ITEM") {
            val comfortItemsKey = "$KEY_COMFORT_ITEM_DAY_PREFIX$today"
            edit.putInt(comfortItemsKey, prefs.getInt(comfortItemsKey, 0) + 1)
        }
        if (type == "DREAM_PLACE") {
            val placesKey = "$KEY_DREAM_PLACE_DAY_PREFIX$today"
            edit.putInt(placesKey, prefs.getInt(placesKey, 0) + 1)
        }
        if (type == "GRATEFUL") {
            val gratefulsKey = "$KEY_GRATEFUL_DAY_PREFIX$today"
            edit.putInt(gratefulsKey, prefs.getInt(gratefulsKey, 0) + 1)
        }
        if (type == "DREAM") {
            val dreamsKey = "$KEY_DREAM_DAY_PREFIX$today"
            edit.putInt(dreamsKey, prefs.getInt(dreamsKey, 0) + 1)
        }
        if (type == "PUZZLE") {
            val puzzleKey = "$KEY_PUZZLE_DAY_PREFIX$today"
            edit.putInt(puzzleKey, prefs.getInt(puzzleKey, 0) + 1)
        }
        if (type == "BRUNCH") {
            val brunchKey = "$KEY_BRUNCH_DAY_PREFIX$today"
            edit.putInt(brunchKey, prefs.getInt(brunchKey, 0) + 1)
        }
        if (type == "EVENING_WALK") {
            val walkKey = "$KEY_EVENING_WALK_DAY_PREFIX$today"
            edit.putInt(walkKey, prefs.getInt(walkKey, 0) + 1)
        }
        if (type == "VEGGIE") {
            val veggieKey = "$KEY_VEGGIE_DAY_PREFIX$today"
            edit.putInt(veggieKey, prefs.getInt(veggieKey, 0) + 1)
        }
        // 只留最近兩週的每日計數。
        prefs.all.keys.filter { it.startsWith(KEY_DAY_PREFIX) || it.startsWith(KEY_FRESH_AIR_DAY_PREFIX) || it.startsWith(KEY_TIDY_UP_DAY_PREFIX) || it.startsWith(KEY_HOBBY_DAY_PREFIX) || it.startsWith(KEY_PLANT_CARE_DAY_PREFIX) || it.startsWith(KEY_PRAISE_DAY_PREFIX) || it.startsWith(KEY_READ_PAGES_DAY_PREFIX) || it.startsWith(KEY_STARGAZE_DAY_PREFIX) || it.startsWith(KEY_FUNNY_DAY_PREFIX) || it.startsWith(KEY_THINKING_DAY_PREFIX) || it.startsWith(KEY_SCENERY_DAY_PREFIX) || it.startsWith(KEY_SMILE_DAY_PREFIX) || it.startsWith(KEY_WEEKEND_PLAN_DAY_PREFIX) || it.startsWith(KEY_SHOW_REC_DAY_PREFIX) || it.startsWith(KEY_LEARN_NEW_DAY_PREFIX) || it.startsWith(KEY_LOOK_FORWARD_DAY_PREFIX) || it.startsWith(KEY_SHARE_PHOTO_DAY_PREFIX) || it.startsWith(KEY_PUZZLE_DAY_PREFIX) || it.startsWith(KEY_DREAM_DAY_PREFIX) || it.startsWith(KEY_GRATEFUL_DAY_PREFIX) || it.startsWith(KEY_DREAM_PLACE_DAY_PREFIX) || it.startsWith(KEY_COMFORT_ITEM_DAY_PREFIX) || it.startsWith(KEY_KIND_ACT_DAY_PREFIX) || it.startsWith(KEY_SHARE_QUOTE_DAY_PREFIX) || it.startsWith(KEY_HOMETOWN_DAY_PREFIX) || it.startsWith(KEY_CHILDHOOD_DAY_PREFIX) || it.startsWith(KEY_LIFE_TIP_DAY_PREFIX) || it.startsWith(KEY_SEASON_DAY_PREFIX) || it.startsWith(KEY_SMALL_WIN_DAY_PREFIX) || it.startsWith(KEY_ANIMAL_TALK_DAY_PREFIX) || it.startsWith(KEY_DISCOVERY_DAY_PREFIX) || it.startsWith(KEY_BREAKFAST_TALK_DAY_PREFIX) || it.startsWith(KEY_SCENT_TALK_DAY_PREFIX) || it.startsWith(KEY_COLOR_TALK_DAY_PREFIX) || it.startsWith(KEY_WEATHER_TALK_DAY_PREFIX) || it.startsWith(KEY_HABIT_DAY_PREFIX) || it.startsWith(KEY_CLAP_DAY_PREFIX) || it.startsWith(KEY_VEGGIE_DAY_PREFIX) || it.startsWith(KEY_EVENING_WALK_DAY_PREFIX) || it.startsWith(KEY_BRUNCH_DAY_PREFIX) || it.startsWith(KEY_MEAL_PREP_DAY_PREFIX) || it.startsWith(KEY_SLOW_EAT_DAY_PREFIX) || it.startsWith(KEY_COOK_DAY_PREFIX) || it.startsWith(KEY_STAIRS_DAY_PREFIX) || it.startsWith(KEY_TRY_NEW_DAY_PREFIX) || it.startsWith(KEY_PICNIC_DAY_PREFIX) || it.startsWith(KEY_WARM_SOUP_DAY_PREFIX) || it.startsWith(KEY_TEA_BREAK_DAY_PREFIX) || it.startsWith(KEY_BEDTIME_STRETCH_DAY_PREFIX) || it.startsWith(KEY_WATER_BOTTLE_DAY_PREFIX) || it.startsWith(KEY_EYE_REST_DAY_PREFIX) || it.startsWith(KEY_GROCERY_DAY_PREFIX) || it.startsWith(KEY_REST_DAY_DAY_PREFIX) || it.startsWith(KEY_BENTO_DAY_PREFIX) || it.startsWith(KEY_POSTURE_DAY_PREFIX) || it.startsWith(KEY_SONG_DAY_PREFIX) || it.startsWith(KEY_CALL_FAMILY_DAY_PREFIX) || it.startsWith(KEY_LUNCH_NAP_DAY_PREFIX) || it.startsWith(KEY_SUNSET_DAY_PREFIX) || it.startsWith(KEY_JOURNAL_DAY_PREFIX) }
            .filter { (it.substringAfterLast("_").toLongOrNull() ?: 0L) < today - 14 }
            .forEach { edit.remove(it) }
        edit.apply()
    }

    private const val KEY_DAY_PREFIX = "sent_day_"
    private const val KEY_HABIT_DAY_PREFIX = "habit_day_"
    private const val KEY_CLAP_DAY_PREFIX = "clap_day_"
    private const val KEY_VEGGIE_DAY_PREFIX = "veggie_day_"
    private const val KEY_EVENING_WALK_DAY_PREFIX = "evening_walk_day_"
    private const val KEY_BRUNCH_DAY_PREFIX = "brunch_day_"
    private const val KEY_MEAL_PREP_DAY_PREFIX = "meal_prep_day_"
    private const val KEY_SLOW_EAT_DAY_PREFIX = "slow_eat_day_"
    private const val KEY_COOK_DAY_PREFIX = "cook_day_"
    private const val KEY_STAIRS_DAY_PREFIX = "stairs_day_"
    private const val KEY_TRY_NEW_DAY_PREFIX = "try_new_day_"
    private const val KEY_PICNIC_DAY_PREFIX = "picnic_day_"

    /** [from]..[to] 之間揪好友野餐的次數。 */
    fun picnicsBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_PICNIC_DAY_PREFIX$it", 0) }
    }

    private const val KEY_WARM_SOUP_DAY_PREFIX = "warm_soup_day_"

    /** [from]..[to] 之間提醒好友喝熱湯的次數。 */
    fun warmSoupsBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_WARM_SOUP_DAY_PREFIX$it", 0) }
    }

    private const val KEY_TEA_BREAK_DAY_PREFIX = "tea_break_day_"

    /** [from]..[to] 之間揪好友喝茶的次數。 */
    fun teaBreaksBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_TEA_BREAK_DAY_PREFIX$it", 0) }
    }

    private const val KEY_BEDTIME_STRETCH_DAY_PREFIX = "bedtime_stretch_day_"

    /** [from]..[to] 之間揪好友睡前拉筋的次數。 */
    fun bedtimeStretchesBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_BEDTIME_STRETCH_DAY_PREFIX$it", 0) }
    }

    private const val KEY_WATER_BOTTLE_DAY_PREFIX = "water_bottle_day_"
    private const val KEY_EYE_REST_DAY_PREFIX = "eye_rest_day_"
    private const val KEY_GROCERY_DAY_PREFIX = "grocery_day_"

    /** [from]..[to] 之間揪好友去買菜的次數。 */
    fun groceriesBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_GROCERY_DAY_PREFIX$it", 0) }
    }

    private const val KEY_REST_DAY_DAY_PREFIX = "rest_day_day_"

    /** [from]..[to] 之間提醒好友好好放鬆的次數。 */
    fun restDaysBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_REST_DAY_DAY_PREFIX$it", 0) }
    }

    private const val KEY_BENTO_DAY_PREFIX = "bento_day_"

    /** [from]..[to] 之間約好友帶便當的次數。 */
    fun bentosBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_BENTO_DAY_PREFIX$it", 0) }
    }

    private const val KEY_POSTURE_DAY_PREFIX = "posture_day_"

    private const val KEY_SONG_DAY_PREFIX = "song_day_"

    private const val KEY_CALL_FAMILY_DAY_PREFIX = "call_family_day_"

    private const val KEY_LUNCH_NAP_DAY_PREFIX = "lunch_nap_day_"

    private const val KEY_SUNSET_DAY_PREFIX = "sunset_day_"

    private const val KEY_JOURNAL_DAY_PREFIX = "journal_day_"

    /** [from]..[to] 之間揪好友寫日記的次數。 */
    fun journalsBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_JOURNAL_DAY_PREFIX$it", 0) }
    }

    private const val KEY_FRESH_AIR_DAY_PREFIX = "fresh_air_day_"

    /** [from]..[to] 之間揪好友開窗透透氣的次數。 */
    fun freshAirsBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_FRESH_AIR_DAY_PREFIX$it", 0) }
    }

    private const val KEY_TIDY_UP_DAY_PREFIX = "tidy_up_day_"

    /** [from]..[to] 之間揪好友整理一下的次數。 */
    fun tidyUpsBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_TIDY_UP_DAY_PREFIX$it", 0) }
    }

    private const val KEY_HOBBY_DAY_PREFIX = "hobby_day_"

    /** [from]..[to] 之間揪好友做喜歡的事的次數。 */
    fun hobbiesBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_HOBBY_DAY_PREFIX$it", 0) }
    }

    private const val KEY_PLANT_CARE_DAY_PREFIX = "plant_care_day_"

    /** [from]..[to] 之間揪好友幫植物澆水的次數。 */
    fun plantCaresBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_PLANT_CARE_DAY_PREFIX$it", 0) }
    }

    private const val KEY_PRAISE_DAY_PREFIX = "praise_day_"

    /** [from]..[to] 之間誇誇好友的次數。 */
    fun praisesBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_PRAISE_DAY_PREFIX$it", 0) }
    }

    private const val KEY_READ_PAGES_DAY_PREFIX = "read_pages_day_"

    /** [from]..[to] 之間揪好友讀書的次數。 */
    fun readPagesBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_READ_PAGES_DAY_PREFIX$it", 0) }
    }

    private const val KEY_STARGAZE_DAY_PREFIX = "stargaze_day_"

    /** [from]..[to] 之間揪好友看星星的次數。 */
    fun stargazesBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_STARGAZE_DAY_PREFIX$it", 0) }
    }

    private const val KEY_FUNNY_DAY_PREFIX = "funny_day_"

    /** [from]..[to] 之間跟好友分享好笑的事的次數。 */
    fun funniesBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_FUNNY_DAY_PREFIX$it", 0) }
    }

    private const val KEY_RECIPE_DAY_PREFIX = "recipe_day_"

    /** [from]..[to] 之間跟好友分享食譜的次數。 */
    fun recipesBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_RECIPE_DAY_PREFIX$it", 0) }
    }

    private const val KEY_THINKING_DAY_PREFIX = "thinking_day_"

    /** [from]..[to] 之間跟好友說想到你了的次數。 */
    fun thinkingOfYousBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_THINKING_DAY_PREFIX$it", 0) }
    }

    private const val KEY_SCENERY_DAY_PREFIX = "scenery_day_"

    /** [from]..[to] 之間跟好友分享風景的次數。 */
    fun sceneriesBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_SCENERY_DAY_PREFIX$it", 0) }
    }

    private const val KEY_SMILE_DAY_PREFIX = "send_smile_day_"

    /** [from]..[to] 之間送好友微笑的次數。 */
    fun smilesBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_SMILE_DAY_PREFIX$it", 0) }
    }

    private const val KEY_WEEKEND_PLAN_DAY_PREFIX = "weekend_plan_day_"

    /** [from]..[to] 之間跟好友聊週末計畫的次數。 */
    fun weekendPlansBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_WEEKEND_PLAN_DAY_PREFIX$it", 0) }
    }

    private const val KEY_SHOW_REC_DAY_PREFIX = "show_rec_day_"

    /** [from]..[to] 之間跟好友推薦好劇的次數。 */
    fun showRecsBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_SHOW_REC_DAY_PREFIX$it", 0) }
    }

    private const val KEY_LEARN_NEW_DAY_PREFIX = "learn_new_day_"

    /** [from]..[to] 之間約好友學點新東西的次數。 */
    fun learnNewBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_LEARN_NEW_DAY_PREFIX$it", 0) }
    }

    private const val KEY_LOOK_FORWARD_DAY_PREFIX = "look_forward_day_"

    /** [from]..[to] 之間跟好友分享期待的事的次數。 */
    fun lookForwardsBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_LOOK_FORWARD_DAY_PREFIX$it", 0) }
    }

    private const val KEY_SHARE_PHOTO_DAY_PREFIX = "share_photo_day_"

    /** [from]..[to] 之間約好友分享照片的次數。 */
    fun sharePhotosBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_SHARE_PHOTO_DAY_PREFIX$it", 0) }
    }

    private const val KEY_WEATHER_TALK_DAY_PREFIX = "weather_talk_day_"

    /** [from]..[to] 之間跟好友聊喜歡的天氣的次數。 */
    fun weatherTalksBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_WEATHER_TALK_DAY_PREFIX$it", 0) }
    }

    private const val KEY_COLOR_TALK_DAY_PREFIX = "color_talk_day_"

    /** [from]..[to] 之間跟好友聊喜歡的顏色的次數。 */
    fun colorTalksBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_COLOR_TALK_DAY_PREFIX$it", 0) }
    }

    private const val KEY_SCENT_TALK_DAY_PREFIX = "scent_talk_day_"

    /** [from]..[to] 之間跟好友聊喜歡的香味的次數。 */
    fun scentTalksBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_SCENT_TALK_DAY_PREFIX$it", 0) }
    }

    private const val KEY_BREAKFAST_TALK_DAY_PREFIX = "breakfast_talk_day_"

    /** [from]..[to] 之間跟好友聊喜歡的早餐的次數。 */
    fun breakfastTalksBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_BREAKFAST_TALK_DAY_PREFIX$it", 0) }
    }

    private const val KEY_DISCOVERY_DAY_PREFIX = "discovery_day_"

    /** [from]..[to] 之間跟好友分享小發現的次數。 */
    fun discoveriesBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_DISCOVERY_DAY_PREFIX$it", 0) }
    }

    private const val KEY_ANIMAL_TALK_DAY_PREFIX = "animal_talk_day_"

    /** [from]..[to] 之間跟好友聊喜歡的動物的次數。 */
    fun animalTalksBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_ANIMAL_TALK_DAY_PREFIX$it", 0) }
    }

    private const val KEY_SMALL_WIN_DAY_PREFIX = "small_win_day_"

    /** [from]..[to] 之間跟好友分享小進步的次數。 */
    fun smallWinsBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_SMALL_WIN_DAY_PREFIX$it", 0) }
    }

    private const val KEY_SEASON_DAY_PREFIX = "season_day_"

    /** [from]..[to] 之間跟好友聊喜歡的季節的次數。 */
    fun seasonsBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_SEASON_DAY_PREFIX$it", 0) }
    }

    private const val KEY_LIFE_TIP_DAY_PREFIX = "life_tip_day_"

    /** [from]..[to] 之間跟好友交換生活小撇步的次數。 */
    fun lifeTipsBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_LIFE_TIP_DAY_PREFIX$it", 0) }
    }

    private const val KEY_CHILDHOOD_DAY_PREFIX = "childhood_day_"

    /** [from]..[to] 之間跟好友聊小時候的次數。 */
    fun childhoodsBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_CHILDHOOD_DAY_PREFIX$it", 0) }
    }

    private const val KEY_HOMETOWN_DAY_PREFIX = "hometown_day_"

    /** [from]..[to] 之間跟好友聊家鄉味的次數。 */
    fun hometownsBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_HOMETOWN_DAY_PREFIX$it", 0) }
    }

    private const val KEY_SHARE_QUOTE_DAY_PREFIX = "share_quote_day_"

    /** [from]..[to] 之間跟好友分享喜歡的話的次數。 */
    fun quotesSharedBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_SHARE_QUOTE_DAY_PREFIX$it", 0) }
    }

    private const val KEY_KIND_ACT_DAY_PREFIX = "kind_act_day_"

    /** [from]..[to] 之間約好友做小善事的次數。 */
    fun kindActsBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_KIND_ACT_DAY_PREFIX$it", 0) }
    }

    private const val KEY_COMFORT_ITEM_DAY_PREFIX = "comfort_item_day_"

    /** [from]..[to] 之間跟好友分享療癒小物的次數。 */
    fun comfortItemsBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_COMFORT_ITEM_DAY_PREFIX$it", 0) }
    }

    private const val KEY_DREAM_PLACE_DAY_PREFIX = "dream_place_day_"

    /** [from]..[to] 之間跟好友聊想去的地方的次數。 */
    fun placesBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_DREAM_PLACE_DAY_PREFIX$it", 0) }
    }

    private const val KEY_GRATEFUL_DAY_PREFIX = "grateful_day_"

    /** [from]..[to] 之間跟好友交換感謝的事的次數。 */
    fun gratefulsBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_GRATEFUL_DAY_PREFIX$it", 0) }
    }

    private const val KEY_DREAM_DAY_PREFIX = "dream_day_"

    /** [from]..[to] 之間跟好友聊小夢想的次數。 */
    fun dreamsBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_DREAM_DAY_PREFIX$it", 0) }
    }

    private const val KEY_PUZZLE_DAY_PREFIX = "puzzle_day_"

    /** [from]..[to] 之間出謎題給好友的次數。 */
    fun puzzlesBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_PUZZLE_DAY_PREFIX$it", 0) }
    }

    /** [from]..[to] 之間揪好友看夕陽的次數。 */
    fun sunsetsBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_SUNSET_DAY_PREFIX$it", 0) }
    }

    /** [from]..[to] 之間揪好友午休的次數。 */
    fun lunchNapsBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_LUNCH_NAP_DAY_PREFIX$it", 0) }
    }

    /** [from]..[to] 之間提醒好友打給家人的次數。 */
    fun familyCallsBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_CALL_FAMILY_DAY_PREFIX$it", 0) }
    }

    /** [from]..[to] 之間邀好友分享歌的次數。 */
    fun songsBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_SONG_DAY_PREFIX$it", 0) }
    }

    /** [from]..[to] 之間提醒好友坐正的次數。 */
    fun posturesBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_POSTURE_DAY_PREFIX$it", 0) }
    }

    /** [from]..[to] 之間提醒好友讓眼睛休息的次數。 */
    fun eyeRestsBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_EYE_REST_DAY_PREFIX$it", 0) }
    }

    /** [from]..[to] 之間提醒好友帶水壺的次數。 */
    fun waterBottlesBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_WATER_BOTTLE_DAY_PREFIX$it", 0) }
    }

    /** [from]..[to] 之間揪好友試新菜色的次數。 */
    fun tryNewBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_TRY_NEW_DAY_PREFIX$it", 0) }
    }

    /** [from]..[to] 之間揪好友走樓梯的次數。 */
    fun stairsBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_STAIRS_DAY_PREFIX$it", 0) }
    }

    /** [from]..[to] 之間揪好友下廚的次數。 */
    fun cooksBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_COOK_DAY_PREFIX$it", 0) }
    }

    /** [from]..[to] 之間提醒好友慢慢吃的次數。 */
    fun slowEatsBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_SLOW_EAT_DAY_PREFIX$it", 0) }
    }

    /** [from]..[to] 之間揪好友準備便當的次數。 */
    fun mealPrepsBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_MEAL_PREP_DAY_PREFIX$it", 0) }
    }

    /** [from]..[to] 之間揪好友吃早午餐的次數。 */
    fun brunchesBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_BRUNCH_DAY_PREFIX$it", 0) }
    }

    /** [from]..[to] 之間揪好友飯後散步的次數。 */
    fun eveningWalksBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_EVENING_WALK_DAY_PREFIX$it", 0) }
    }

    /** [from]..[to] 之間揪好友晚餐多吃青菜的次數。 */
    fun veggiesBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_VEGGIE_DAY_PREFIX$it", 0) }
    }

    /** [from]..[to] 之間幫完成小任務的好友拍拍手的次數。 */
    fun clapsBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_CLAP_DAY_PREFIX$it", 0) }
    }

    /** [from]..[to] 之間揪好友一起做好習慣的次數。 */
    fun habitInvitesBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_HABIT_DAY_PREFIX$it", 0) }
    }
    private const val KEY_TYPE_PREFIX = "sent_type_"

    /** [from]..[to]（epoch day）之間送出的好友互動次數。 */
    fun sentBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_DAY_PREFIX$it", 0) }
    }

    private const val KEY_RECV_PREFIX = "recv_day_"

    /** 收到的好友互動：依收到那天記一筆（只留最近兩週，給一週回顧用）。 */
    fun recordReceived(context: Context, days: List<Long>) {
        if (days.isEmpty()) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = java.time.LocalDate.now().toEpochDay()
        val edit = prefs.edit()
        // 累計總數（徽章用），不會被清掉。
        edit.putInt(KEY_RECV_TOTAL, prefs.getInt(KEY_RECV_TOTAL, 0) + days.size)
        days.filter { it >= today - 14 }.groupingBy { it }.eachCount().forEach { (day, n) ->
            edit.putInt("$KEY_RECV_PREFIX$day", prefs.getInt("$KEY_RECV_PREFIX$day", 0) + n)
        }
        prefs.all.keys.filter { it.startsWith(KEY_RECV_PREFIX) }
            .filter { (it.removePrefix(KEY_RECV_PREFIX).toLongOrNull() ?: 0L) < today - 14 }
            .forEach { edit.remove(it) }
        edit.apply()
    }

    private const val KEY_RECV_TOTAL = "recv_total"
    private const val KEY_RECV_TYPE_PREFIX = "recv_type_"

    /** 每一種收到的互動各記一筆（徽章用，不上傳）。 */
    fun recordReceivedTypes(context: Context, types: List<String>) {
        if (types.isEmpty()) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val edit = prefs.edit()
        types.groupingBy { it }.eachCount().forEach { (type, n) ->
            edit.putInt("$KEY_RECV_TYPE_PREFIX$type", prefs.getInt("$KEY_RECV_TYPE_PREFIX$type", 0) + n)
        }
        edit.apply()
    }

    /** 某一種互動收到過幾次。 */
    fun receivedOfType(context: Context, type: String): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("$KEY_RECV_TYPE_PREFIX$type", 0)

    /** 從開始計算以來收到的好友互動總數（不含回謝）。 */
    fun receivedTotal(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_RECV_TOTAL, 0)

    /** [from]..[to] 之間收到的好友互動次數。 */
    /** 這幾天裡，哪幾天有收到好友的關心（回謝不算）。 */
    fun receivedDaysBetween(context: Context, from: Long, to: Long): Set<Long> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).filter { prefs.getInt("$KEY_RECV_PREFIX$it", 0) > 0 }.toSet()
    }

    fun receivedBetween(context: Context, from: Long, to: Long): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (from..to).sumOf { prefs.getInt("$KEY_RECV_PREFIX$it", 0) }
    }

    private const val KEY_HABIT_TOGETHER_DAYS = "habit_together_days"

    /** 跟好友互相揪了同一種好習慣的日子（epoch day）。 */
    fun habitTogetherDays(context: Context): Set<Long> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY_HABIT_TOGETHER_DAYS, emptySet()).orEmpty().mapNotNull { it.toLongOrNull() }.toSet()

    fun recordHabitTogether(context: Context, epochDay: Long) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val days = prefs.getStringSet(KEY_HABIT_TOGETHER_DAYS, emptySet()).orEmpty()
        if (epochDay.toString() in days) return
        prefs.edit().putStringSet(KEY_HABIT_TOGETHER_DAYS, days + epochDay.toString()).apply()
    }

    private const val KEY_QUESTS_TOGETHER_DAYS = "quests_together_days"

    /** 自己和至少一位好友都完成每日小任務的日子（epoch day）。 */
    fun questsTogetherDays(context: Context): Set<Long> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY_QUESTS_TOGETHER_DAYS, emptySet()).orEmpty().mapNotNull { it.toLongOrNull() }.toSet()

    fun recordQuestsTogether(context: Context, epochDay: Long) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val days = prefs.getStringSet(KEY_QUESTS_TOGETHER_DAYS, emptySet()).orEmpty()
        if (epochDay.toString() in days) return
        prefs.edit().putStringSet(KEY_QUESTS_TOGETHER_DAYS, days + epochDay.toString()).apply()
    }

    private const val KEY_QUEST_DAYS = "quest_complete_days"

    /** 每日小任務全部完成的日子（epoch day）。 */
    fun questCompleteDays(context: Context): Set<Long> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY_QUEST_DAYS, emptySet()).orEmpty().mapNotNull { it.toLongOrNull() }.toSet()

    fun recordQuestComplete(context: Context, epochDay: Long) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val days = prefs.getStringSet(KEY_QUEST_DAYS, emptySet()).orEmpty()
        if (epochDay.toString() in days) return
        prefs.edit().putStringSet(KEY_QUEST_DAYS, days + epochDay.toString()).apply()
    }

    private const val KEY_MAX_FRIENDS = "max_friends"

    /** 曾經同時有過的最多好友人數（徽章用）。 */
    fun maxFriends(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_MAX_FRIENDS, 0)

    private const val KEY_LONGEST_FRIENDSHIP = "longest_friendship"

    /** 和某位好友成為好友最久幾天（徽章用）。 */
    fun longestFriendship(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_LONGEST_FRIENDSHIP, 0)

    fun recordFriendshipDays(context: Context, days: Int) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (days > prefs.getInt(KEY_LONGEST_FRIENDSHIP, 0)) prefs.edit().putInt(KEY_LONGEST_FRIENDSHIP, days).apply()
    }

    private const val KEY_TEAM_STREAK = "best_team_streak"

    /** 挑戰裡全員連續到齊最長幾天（徽章用）。 */
    fun bestTeamStreak(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_TEAM_STREAK, 0)

    fun recordTeamStreak(context: Context, days: Int) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (days > prefs.getInt(KEY_TEAM_STREAK, 0)) prefs.edit().putInt(KEY_TEAM_STREAK, days).apply()
    }

    private const val KEY_MUTUAL_STREAK = "best_mutual_streak"

    /** 跟同一位好友連續互相關心最長幾天（徽章用）。 */
    fun bestMutualStreak(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_MUTUAL_STREAK, 0)

    fun recordMutualStreak(context: Context, days: Int) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (days > prefs.getInt(KEY_MUTUAL_STREAK, 0)) prefs.edit().putInt(KEY_MUTUAL_STREAK, days).apply()
    }

    /** 跟某位好友連續互相關心最長幾天（我們的小檔案用）。 */
    fun bestMutualStreakWith(context: Context, uid: String): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("$KEY_MUTUAL_STREAK@$uid", 0)

    fun recordMutualStreakWith(context: Context, uid: String, days: Int) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val key = "$KEY_MUTUAL_STREAK@$uid"
        if (days > prefs.getInt(key, 0)) prefs.edit().putInt(key, days).apply()
    }

    private const val KEY_GROUP_ALL_DAYS = "group_all_days"

    /** 有分組全員都記錄的天數（徽章用，存日期避免重複）。 */
    fun groupAllDays(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(KEY_GROUP_ALL_DAYS, emptySet()).orEmpty().size

    fun groupAllDaysBetween(context: Context, start: Long, end: Long): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(KEY_GROUP_ALL_DAYS, emptySet()).orEmpty()
            .count { it.toLongOrNull()?.let { d -> d in start..end } == true }

    fun recordGroupAllDay(context: Context, day: Long) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val days = prefs.getStringSet(KEY_GROUP_ALL_DAYS, emptySet()).orEmpty()
        if (day.toString() !in days) prefs.edit().putStringSet(KEY_GROUP_ALL_DAYS, days + day.toString()).apply()
    }

    private const val KEY_ANSWER_DAYS = "answer_days"

    /** 回答過每日一問的天數（徽章用，存日期避免重複）。 */
    fun answerDays(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(KEY_ANSWER_DAYS, emptySet()).orEmpty().size

    /** [from]..[to] 之間回答今日一問的天數。 */
    fun answerDaysBetween(context: Context, from: Long, to: Long): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(KEY_ANSWER_DAYS, emptySet()).orEmpty()
            .mapNotNull { it.toLongOrNull() }.count { it in from..to }

    fun recordAnswerDay(context: Context, day: Long) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val days = prefs.getStringSet(KEY_ANSWER_DAYS, emptySet()).orEmpty()
        if (day.toString() !in days) prefs.edit().putStringSet(KEY_ANSWER_DAYS, days + day.toString()).apply()
    }

    private const val KEY_SAME_ANSWERS = "same_answers"

    /** 和某位好友每日一問回答一樣的次數（存 uid@日期 避免重複）。 */
    fun sameAnswers(context: Context, uid: String): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(KEY_SAME_ANSWERS, emptySet()).orEmpty()
            .count { it.substringBeforeLast('@') == uid }

    /** 全部好友加起來回答一樣的次數（徽章用）。 */
    fun sameAnswersTotal(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(KEY_SAME_ANSWERS, emptySet()).orEmpty().size

    /** 這段日子裡和好友回答一樣的次數（一週回顧用）。 */
    fun sameAnswersBetween(context: Context, from: Long, to: Long): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(KEY_SAME_ANSWERS, emptySet()).orEmpty()
            .mapNotNull { it.substringAfterLast('@').toLongOrNull() }.count { it in from..to }

    fun recordSameAnswers(context: Context, uids: Collection<String>, day: Long) {
        if (uids.isEmpty()) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val set = prefs.getStringSet(KEY_SAME_ANSWERS, emptySet()).orEmpty()
        val add = uids.map { "$it@$day" }
        if (set.containsAll(add)) return
        prefs.edit().putStringSet(KEY_SAME_ANSWERS, set + add).apply()
    }

    private const val KEY_TEAM_DONE_DAYS = "team_done_days"

    /** 有挑戰全員都打勾的日期（一週回顧用）。 */
    fun teamDoneDaysBetween(context: Context, start: Long, end: Long): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(KEY_TEAM_DONE_DAYS, emptySet()).orEmpty()
            .count { it.toLongOrNull()?.let { d -> d in start..end } == true }

    fun recordTeamDoneDay(context: Context, day: Long) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val days = prefs.getStringSet(KEY_TEAM_DONE_DAYS, emptySet()).orEmpty()
        if (day.toString() in days) return
        // 只留最近 60 天，避免無限長。
        val kept = days.filter { (it.toLongOrNull() ?: 0L) >= day - 60 }.toSet()
        prefs.edit().putStringSet(KEY_TEAM_DONE_DAYS, kept + day.toString()).apply()
    }

    fun recordFriendCount(context: Context, count: Int) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (count > prefs.getInt(KEY_MAX_FRIENDS, 0)) prefs.edit().putInt(KEY_MAX_FRIENDS, count).apply()
    }

    private const val KEY_CHALLENGES_DONE = "challenges_finished"

    /** 走完的好友挑戰 id（徽章用）。 */
    fun challengesFinished(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(KEY_CHALLENGES_DONE, emptySet()).orEmpty().size

    fun recordChallengesFinished(context: Context, ids: Collection<String>) {
        if (ids.isEmpty()) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val done = prefs.getStringSet(KEY_CHALLENGES_DONE, emptySet()).orEmpty()
        if (done.containsAll(ids)) return
        prefs.edit().putStringSet(KEY_CHALLENGES_DONE, done + ids).apply()
    }
}
