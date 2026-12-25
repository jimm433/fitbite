package app.fitbite.core.data

import android.content.Context
import app.fitbite.core.domain.Achievements
import app.fitbite.core.domain.Challenge
import app.fitbite.core.model.MealType
import kotlinx.coroutines.flow.first

/** 讀取本機資料算出成就徽章，並記住已經看過（通知過）的徽章。 */
object BadgeProgress {
    private val HOLIDAY_TYPES = listOf("XMAS", "NEW_YEAR", "LUNAR_NEW_YEAR", "LANTERN", "DRAGON_BOAT", "MID_AUTUMN", "WINTER_SOLSTICE", "CHILDREN_DAY", "EARTH_DAY", "WATER_DAY", "HEALTH_DAY", "TEACHERS_DAY", "FRIENDSHIP_DAY", "FOOD_DAY", "HEART_DAY", "KINDNESS_DAY", "HAPPINESS_DAY", "SMILE_DAY", "YOGA_DAY", "SIGHT_DAY", "SLEEP_DAY", "LAUGHTER_DAY", "BIKE_DAY", "ENVIRONMENT_DAY", "OCEAN_DAY", "BOOK_DAY", "DIABETES_DAY", "MENTAL_HEALTH_DAY", "HELLO_DAY", "GRATITUDE_DAY", "ANIMAL_DAY", "FAMILY_DAY", "VOLUNTEER_DAY", "TEA_DAY", "VEG_DAY", "HUG_DAY", "BAG_FREE_DAY", "BEE_DAY", "DANCE_DAY", "PICNIC_DAY", "FATHERS_DAY", "MOTHERS_DAY", "PHOTO_DAY", "EMOJI_DAY", "WILDLIFE_DAY", "NATURE_DAY", "WOMENS_DAY", "MILK_DAY", "YOUTH_DAY", "MOUNTAIN_DAY", "PENGUIN_DAY", "DOG_DAY", "POLAR_BEAR_DAY", "THEATRE_DAY", "SPACE_DAY", "TURTLE_DAY", "JAZZ_DAY", "CAT_DAY", "WEATHER_DAY", "SLOTH_DAY", "LITERACY_DAY", "CHESS_DAY", "SCIENCE_DAY", "ART_DAY", "TREE_DAY", "MATH_DAY", "CHARITY_DAY", "TOLERANCE_DAY", "LION_DAY", "GORILLA_DAY", "JELLYFISH_DAY", "OWL_DAY", "WIND_DAY")

    private const val PREFS = "badge_progress"
    private const val KEY_SEEN = "seen"

    suspend fun load(context: Context): List<Achievements.Badge> {
        val entries = DiaryRepository.getInstance(context).all()
        val weighIns = WeightRepository.getInstance(context).history(0).first().size
        val stats = Achievements.Stats(
            totalEntries = entries.size,
            loggedDays = entries.map { it.epochDay }.toSet(),
            breakfastDays = entries.filter { it.mealType == MealType.BREAKFAST }.map { it.epochDay }.distinct().size,
            weighIns = weighIns,
            interactionsSent = SocialStats.interactionsSent(context),
            questDays = SocialStats.questCompleteDays(context).size,
            friendCount = SocialStats.maxFriends(context),
            challengesFinished = SocialStats.challengesFinished(context),
            bestDuoStreak = DuoDays.bestRun(context),
            snacksSent = SocialStats.sentOfType(context, "SNACK"),
            morningCallsSent = SocialStats.sentOfType(context, "MORNING"),
            waterCheersSent = SocialStats.sentOfType(context, "WATER_CHEERS"),
            hellosSent = SocialStats.sentOfType(context, "HELLO"),
            careStreak = app.fitbite.core.domain.Achievements.longestRun(InteractionDays.allDays(context)),
            birthdayWishesSent = SocialStats.sentOfType(context, "BIRTHDAY"),
            stickersSent = SocialStats.sentOfType(context, "STICKER"),
            emojiRepliesSent = SocialStats.sentOfType(context, "EMOJI_REPLY"),
            longestFriendship = SocialStats.longestFriendship(context),
            groupAllDays = SocialStats.groupAllDays(context),
            goalCheersSent = SocialStats.sentOfType(context, "GOAL_CHEER"),
            holidayWishesSent = HOLIDAY_TYPES.sumOf { SocialStats.sentOfType(context, it) },
            holidayWishesReceived = HOLIDAY_TYPES.sumOf { SocialStats.receivedOfType(context, it) },
            holidayKindsSent = HOLIDAY_TYPES.count { SocialStats.sentOfType(context, it) > 0 },
            holidayKindsReceived = HOLIDAY_TYPES.count { SocialStats.receivedOfType(context, it) > 0 },
            interactionKindsSent = app.fitbite.core.domain.FriendInteraction.entries
                .count { it != app.fitbite.core.domain.FriendInteraction.THANKS && SocialStats.sentOfType(context, it.name) > 0 },
            interactionKindsReceived = app.fitbite.core.domain.FriendInteraction.entries
                .count { it != app.fitbite.core.domain.FriendInteraction.THANKS && SocialStats.receivedOfType(context, it.name) > 0 },
            yearThanksSent = SocialStats.sentOfType(context, "YEAR_THANKS"),
            yearThanksReceived = SocialStats.receivedOfType(context, "YEAR_THANKS"),
            goodMorningsSent = SocialStats.sentOfType(context, "GOOD_MORNING"),
            highFivesSent = SocialStats.sentOfType(context, "HIGH_FIVE"),
            challengeCheersSent = SocialStats.sentOfType(context, "CHALLENGE_CHEER"),
            answerDays = SocialStats.answerDays(context),
            sameAnswers = SocialStats.sameAnswersTotal(context),
            hugsSent = SocialStats.sentOfType(context, "HUG"),
            thanksSent = SocialStats.sentOfType(context, "THANKS"),
            goodnightsSent = SocialStats.sentOfType(context, "GOODNIGHT"),
            sameMealsSent = SocialStats.sentOfType(context, "SAME_MEAL"),
            asksSent = SocialStats.sentOfType(context, "ASK_ANSWER"),
            received = SocialStats.receivedTotal(context),
            happyTooSent = SocialStats.sentOfType(context, "HAPPY_TOO"),
            eatWellSent = SocialStats.sentOfType(context, "EAT_WELL"),
            recommendsSent = SocialStats.sentOfType(context, "RECOMMEND"),
            mealInvitesSent = SocialStats.sentOfType(context, "LUNCH") + SocialStats.sentOfType(context, "DINNER"),
            walkInvitesSent = SocialStats.sentOfType(context, "WEEKEND_WALK"),
            stretchInvitesSent = SocialStats.sentOfType(context, "STRETCH"),
            visitsSent = SocialStats.sentOfType(context, "VISIT"),
            pokesSent = SocialStats.sentOfType(context, "POKE"),
            waterRemindersSent = SocialStats.sentOfType(context, "WATER"),
            badgeCheersSent = SocialStats.sentOfType(context, "BADGE_CHEER"),
            cheersReceived = listOf("CHEER", "HUG", "GOAL_CHEER", "CHALLENGE_CHEER", "QUOTE", "ALMOST")
                .sumOf { SocialStats.receivedOfType(context, it) },
            snacksReceived = SocialStats.receivedOfType(context, "SNACK"),
            visitsReceived = SocialStats.receivedOfType(context, "VISIT"),
            stretchesReceived = SocialStats.receivedOfType(context, "STRETCH"),
            weekendWishesSent = SocialStats.sentOfType(context, "HAPPY_WEEKEND"),
            weekendWishesReceived = SocialStats.receivedOfType(context, "HAPPY_WEEKEND"),
            hugsReceived = SocialStats.receivedOfType(context, "HUG"),
            fruitInvitesSent = SocialStats.sentOfType(context, "FRUIT"),
            fruitInvitesReceived = SocialStats.receivedOfType(context, "FRUIT"),
            breathesSent = SocialStats.sentOfType(context, "BREATHE"),
            phoneDownsSent = SocialStats.sentOfType(context, "PHONE_DOWN"),
            sunshinesSent = SocialStats.sentOfType(context, "SUNSHINE"),
            goodThingsSent = SocialStats.sentOfType(context, "GOOD_THING"),
            warmUpsSent = SocialStats.sentOfType(context, "WARM_UP"),
            warmUpsReceived = SocialStats.receivedOfType(context, "WARM_UP"),
            coolDownsSent = SocialStats.sentOfType(context, "COOL_DOWN"),
            coolDownsReceived = SocialStats.receivedOfType(context, "COOL_DOWN"),
            goodLucksSent = SocialStats.sentOfType(context, "GOOD_LUCK"),
            wellDonesSent = SocialStats.sentOfType(context, "WELL_DONE"),
            newWeeksSent = SocialStats.sentOfType(context, "NEW_WEEK"),
            newWeeksReceived = SocialStats.receivedOfType(context, "NEW_WEEK"),
            wellDonesReceived = SocialStats.receivedOfType(context, "WELL_DONE"),
            veggiesSent = SocialStats.sentOfType(context, "VEGGIE"),
            veggiesReceived = SocialStats.receivedOfType(context, "VEGGIE"),
            eveningWalksSent = SocialStats.sentOfType(context, "EVENING_WALK"),
            eveningWalksReceived = SocialStats.receivedOfType(context, "EVENING_WALK"),
            brunchesSent = SocialStats.sentOfType(context, "BRUNCH"),
            brunchesReceived = SocialStats.receivedOfType(context, "BRUNCH"),
            mealPrepsSent = SocialStats.sentOfType(context, "MEAL_PREP"),
            mealPrepsReceived = SocialStats.receivedOfType(context, "MEAL_PREP"),
            slowEatsSent = SocialStats.sentOfType(context, "SLOW_EAT"),
            slowEatsReceived = SocialStats.receivedOfType(context, "SLOW_EAT"),
            cooksSent = SocialStats.sentOfType(context, "COOK"),
            cooksReceived = SocialStats.receivedOfType(context, "COOK"),
            stairsSent = SocialStats.sentOfType(context, "STAIRS"),
            stairsReceived = SocialStats.receivedOfType(context, "STAIRS"),
            tryNewSent = SocialStats.sentOfType(context, "TRY_NEW"),
            tryNewReceived = SocialStats.receivedOfType(context, "TRY_NEW"),
            picnicsSent = SocialStats.sentOfType(context, "PICNIC"),
            picnicsReceived = SocialStats.receivedOfType(context, "PICNIC"),
            warmSoupsSent = SocialStats.sentOfType(context, "WARM_SOUP"),
            warmSoupsReceived = SocialStats.receivedOfType(context, "WARM_SOUP"),
            teaBreaksSent = SocialStats.sentOfType(context, "TEA_BREAK"),
            teaBreaksReceived = SocialStats.receivedOfType(context, "TEA_BREAK"),
            bedtimeStretchesSent = SocialStats.sentOfType(context, "BEDTIME_STRETCH"),
            bedtimeStretchesReceived = SocialStats.receivedOfType(context, "BEDTIME_STRETCH"),
            waterBottlesSent = SocialStats.sentOfType(context, "WATER_BOTTLE"),
            waterBottlesReceived = SocialStats.receivedOfType(context, "WATER_BOTTLE"),
            eyeRestsSent = SocialStats.sentOfType(context, "EYE_REST"),
            eyeRestsReceived = SocialStats.receivedOfType(context, "EYE_REST"),
            groceriesSent = SocialStats.sentOfType(context, "GROCERY"),
            groceriesReceived = SocialStats.receivedOfType(context, "GROCERY"),
            restDaysSent = SocialStats.sentOfType(context, "REST_DAY"),
            restDaysReceived = SocialStats.receivedOfType(context, "REST_DAY"),
            bentosSent = SocialStats.sentOfType(context, "BENTO"),
            bentosReceived = SocialStats.receivedOfType(context, "BENTO"),
            posturesSent = SocialStats.sentOfType(context, "POSTURE"),
            posturesReceived = SocialStats.receivedOfType(context, "POSTURE"),
            songsSent = SocialStats.sentOfType(context, "SONG"),
            songsReceived = SocialStats.receivedOfType(context, "SONG"),
            familyCallsSent = SocialStats.sentOfType(context, "CALL_FAMILY"),
            familyCallsReceived = SocialStats.receivedOfType(context, "CALL_FAMILY"),
            lunchNapsSent = SocialStats.sentOfType(context, "LUNCH_NAP"),
            lunchNapsReceived = SocialStats.receivedOfType(context, "LUNCH_NAP"),
            sunsetsSent = SocialStats.sentOfType(context, "SUNSET"),
            sunsetsReceived = SocialStats.receivedOfType(context, "SUNSET"),
            journalsSent = SocialStats.sentOfType(context, "JOURNAL"),
            journalsReceived = SocialStats.receivedOfType(context, "JOURNAL"),
            freshAirsSent = SocialStats.sentOfType(context, "FRESH_AIR"),
            freshAirsReceived = SocialStats.receivedOfType(context, "FRESH_AIR"),
            tidyUpsSent = SocialStats.sentOfType(context, "TIDY_UP"),
            tidyUpsReceived = SocialStats.receivedOfType(context, "TIDY_UP"),
            hobbiesSent = SocialStats.sentOfType(context, "HOBBY"),
            hobbiesReceived = SocialStats.receivedOfType(context, "HOBBY"),
            plantCaresSent = SocialStats.sentOfType(context, "PLANT_CARE"),
            plantCaresReceived = SocialStats.receivedOfType(context, "PLANT_CARE"),
            praisesSent = SocialStats.sentOfType(context, "PRAISE"),
            praisesReceived = SocialStats.receivedOfType(context, "PRAISE"),
            readPagesSent = SocialStats.sentOfType(context, "READ_PAGES"),
            readPagesReceived = SocialStats.receivedOfType(context, "READ_PAGES"),
            stargazesSent = SocialStats.sentOfType(context, "STARGAZE"),
            stargazesReceived = SocialStats.receivedOfType(context, "STARGAZE"),
            funniesSent = SocialStats.sentOfType(context, "FUNNY"),
            funniesReceived = SocialStats.receivedOfType(context, "FUNNY"),
            recipesSent = SocialStats.sentOfType(context, "RECIPE"),
            recipesReceived = SocialStats.receivedOfType(context, "RECIPE"),
            thinkingOfYouSent = SocialStats.sentOfType(context, "THINKING_OF_YOU"),
            thinkingOfYouReceived = SocialStats.receivedOfType(context, "THINKING_OF_YOU"),
            smilesSent = SocialStats.sentOfType(context, "SEND_SMILE"),
            smilesReceived = SocialStats.receivedOfType(context, "SEND_SMILE"),
            puzzlesSent = SocialStats.sentOfType(context, "PUZZLE"),
            puzzlesReceived = SocialStats.receivedOfType(context, "PUZZLE"),
            weatherTalksSent = SocialStats.sentOfType(context, "WEATHER_TALK"),
            weatherTalksReceived = SocialStats.receivedOfType(context, "WEATHER_TALK"),
            colorTalksSent = SocialStats.sentOfType(context, "COLOR_TALK"),
            colorTalksReceived = SocialStats.receivedOfType(context, "COLOR_TALK"),
            scentTalksSent = SocialStats.sentOfType(context, "SCENT_TALK"),
            scentTalksReceived = SocialStats.receivedOfType(context, "SCENT_TALK"),
            breakfastTalksSent = SocialStats.sentOfType(context, "BREAKFAST_TALK"),
            breakfastTalksReceived = SocialStats.receivedOfType(context, "BREAKFAST_TALK"),
            discoveriesSent = SocialStats.sentOfType(context, "DISCOVERY"),
            discoveriesReceived = SocialStats.receivedOfType(context, "DISCOVERY"),
            animalTalksSent = SocialStats.sentOfType(context, "ANIMAL_TALK"),
            animalTalksReceived = SocialStats.receivedOfType(context, "ANIMAL_TALK"),
            smallWinsSent = SocialStats.sentOfType(context, "SMALL_WIN"),
            smallWinsReceived = SocialStats.receivedOfType(context, "SMALL_WIN"),
            seasonsSent = SocialStats.sentOfType(context, "SEASON"),
            seasonsReceived = SocialStats.receivedOfType(context, "SEASON"),
            lifeTipsSent = SocialStats.sentOfType(context, "LIFE_TIP"),
            lifeTipsReceived = SocialStats.receivedOfType(context, "LIFE_TIP"),
            childhoodsSent = SocialStats.sentOfType(context, "CHILDHOOD"),
            childhoodsReceived = SocialStats.receivedOfType(context, "CHILDHOOD"),
            hometownsSent = SocialStats.sentOfType(context, "HOMETOWN"),
            hometownsReceived = SocialStats.receivedOfType(context, "HOMETOWN"),
            quotesSharedSent = SocialStats.sentOfType(context, "SHARE_QUOTE"),
            quotesSharedReceived = SocialStats.receivedOfType(context, "SHARE_QUOTE"),
            kindActsSent = SocialStats.sentOfType(context, "KIND_ACT"),
            kindActsReceived = SocialStats.receivedOfType(context, "KIND_ACT"),
            comfortItemsSent = SocialStats.sentOfType(context, "COMFORT_ITEM"),
            comfortItemsReceived = SocialStats.receivedOfType(context, "COMFORT_ITEM"),
            placesSent = SocialStats.sentOfType(context, "DREAM_PLACE"),
            placesReceived = SocialStats.receivedOfType(context, "DREAM_PLACE"),
            gratefulsSent = SocialStats.sentOfType(context, "GRATEFUL"),
            gratefulsReceived = SocialStats.receivedOfType(context, "GRATEFUL"),
            dreamsSent = SocialStats.sentOfType(context, "DREAM"),
            dreamsReceived = SocialStats.receivedOfType(context, "DREAM"),
            photosSent = SocialStats.sentOfType(context, "SHARE_PHOTO"),
            photosReceived = SocialStats.receivedOfType(context, "SHARE_PHOTO"),
            lookForwardsSent = SocialStats.sentOfType(context, "LOOK_FORWARD"),
            lookForwardsReceived = SocialStats.receivedOfType(context, "LOOK_FORWARD"),
            learnNewSent = SocialStats.sentOfType(context, "LEARN_NEW"),
            learnNewReceived = SocialStats.receivedOfType(context, "LEARN_NEW"),
            showRecsSent = SocialStats.sentOfType(context, "SHOW_REC"),
            showRecsReceived = SocialStats.receivedOfType(context, "SHOW_REC"),
            weekendPlansSent = SocialStats.sentOfType(context, "WEEKEND_PLAN"),
            weekendPlansReceived = SocialStats.receivedOfType(context, "WEEKEND_PLAN"),
            sceneriesSent = SocialStats.sentOfType(context, "SCENERY"),
            sceneriesReceived = SocialStats.receivedOfType(context, "SCENERY"),
            goodLucksReceived = SocialStats.receivedOfType(context, "GOOD_LUCK"),
            goodThingsReceived = SocialStats.receivedOfType(context, "GOOD_THING"),
            habitInvitesSent = app.fitbite.core.domain.WeeklyRecap.HABIT_TYPES.sumOf { SocialStats.sentOfType(context, it.name) },
            habitTogetherDays = SocialStats.habitTogetherDays(context).size,
            questsTogetherDays = SocialStats.questsTogetherDays(context).size,
            questsTogetherBestRun = Achievements.longestRun(SocialStats.questsTogetherDays(context)),
            clapsSent = SocialStats.sentOfType(context, "QUEST_CLAP"),
            clapsReceived = SocialStats.receivedOfType(context, "QUEST_CLAP"),
            habitKindsSent = app.fitbite.core.domain.WeeklyRecap.HABIT_TYPES.count { SocialStats.sentOfType(context, it.name) > 0 },
            breathesReceived = SocialStats.receivedOfType(context, "BREATHE"),
            phoneDownsReceived = SocialStats.receivedOfType(context, "PHONE_DOWN"),
            sunshinesReceived = SocialStats.receivedOfType(context, "SUNSHINE"),
            habitInvitesReceived = app.fitbite.core.domain.WeeklyRecap.HABIT_TYPES.sumOf { SocialStats.receivedOfType(context, it.name) },
            thanksReceived = SocialStats.receivedOfType(context, "THANKS"),
            invitesReceived = listOf("LUNCH", "DINNER", "WEEKEND_WALK").sumOf { SocialStats.receivedOfType(context, it) },
            likesSent = SocialStats.sentOfType(context, "MEAL_LIKE") + SocialStats.sentOfType(context, "ANSWER_LIKE"),
            bestTeamStreak = SocialStats.bestTeamStreak(context),
            bestMutualStreak = SocialStats.bestMutualStreak(context),
            anniversaryWishesSent = SocialStats.sentOfType(context, "ANNIVERSARY"),
            threeMealDays = entries.groupBy { it.epochDay }
                .count { (_, list) -> Challenge.threeMealsLogged(list.map { it.mealType }) },
        )
        return Achievements.evaluate(stats)
    }

    /** 回傳上次之後新解鎖的徽章，並把目前已解鎖的記下來。第一次呼叫只記住、不回傳。 */
    suspend fun takeNewlyUnlocked(context: Context): List<Achievements.Badge> {
        val badges = load(context)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val seen = prefs.getStringSet(KEY_SEEN, null)?.toSet()
        val fresh = Achievements.newlyUnlocked(badges, seen)
        markSeen(context, badges)
        return fresh
    }

    /** 打開徽章頁時呼叫：已經看到的就不再通知。 */
    fun markSeen(context: Context, badges: List<Achievements.Badge>) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val seen = prefs.getStringSet(KEY_SEEN, null)?.toSet().orEmpty()
        prefs.edit().putStringSet(KEY_SEEN, seen + badges.filter { it.unlocked }.map { it.id }).apply()
    }

    private const val KEY_FRIEND_SEEN = "friend_seen"
    private const val KEY_FRIEND_TITLE = "friend_title"
    private const val KEY_FRIEND_DAY = "friend_day"

    /**
     * 給好友看的「最近解鎖的徽章」：跟上次同步時比，有新解鎖就記下名稱和日子。
     * 和通知用的紀錄分開，兩邊誰先檢查都不會互相吃掉。回傳（名稱, 日子），沒有則 null。
     */
    suspend fun latestForFriends(context: Context, today: Long): Pair<String, Long>? {
        val badges = load(context)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val seen = prefs.getStringSet(KEY_FRIEND_SEEN, null)?.toSet()
        val fresh = Achievements.newlyUnlocked(badges, seen)
        val edit = prefs.edit().putStringSet(KEY_FRIEND_SEEN, badges.filter { it.unlocked }.map { it.id }.toSet())
        fresh.lastOrNull()?.let { edit.putString(KEY_FRIEND_TITLE, it.title).putLong(KEY_FRIEND_DAY, today) }
        edit.apply()
        val title = fresh.lastOrNull()?.title ?: prefs.getString(KEY_FRIEND_TITLE, null) ?: return null
        val day = if (fresh.isNotEmpty()) today else prefs.getLong(KEY_FRIEND_DAY, -1L)
        return if (day < 0) null else title to day
    }
}
