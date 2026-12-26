package app.fitbite.core.domain

import app.fitbite.core.domain.FriendInteraction.Companion as Types

/**
 * 好友互動現在送得出去的種類。
 *
 * 平常能選的收成四類、每類三個（[Group]）；生日、節日、里程碑這種「剛好遇到」的只會出現在好友卡上，
 * 一張卡最多 [CARD_LIMIT] 個（[forCard]）。其他舊的種類留在 [FriendInteraction]，
 * 讓以前收到的互動、統計和徽章照常顯示，也還能回送。
 */
object FriendActions {
    const val CARD_LIMIT = 2

    enum class Group(val label: String, val actions: List<Action>) {
        CHEER("打氣", listOf(Action.CHEER, Action.HUG, Action.VISIT)),
        CARE("關心", listOf(Action.GREET, Action.POKE, Action.WATER)),
        EAT("一起吃", listOf(Action.MEAL, Action.SNACK, Action.RECOMMEND)),
        MOVE("一起動", listOf(Action.WALK, Action.STRETCH, Action.CHALLENGE)),
    }

    enum class Action { CHEER, HUG, VISIT, GREET, POKE, WATER, MEAL, SNACK, RECOMMEND, WALK, STRETCH, CHALLENGE }

    /** 打招呼：早上是早安、晚上是晚安，其他時間是一般的問候。 */
    fun greeting(hour: Int): FriendInteraction = when (hour) {
        in Types.GOOD_MORNING_HOURS -> FriendInteraction.GOOD_MORNING
        in Types.GOODNIGHT_HOURS -> FriendInteraction.GOODNIGHT
        else -> FriendInteraction.HELLO
    }

    /** 揪吃飯：揪接下來的那一餐；晚餐時間過了就約明天早餐。 */
    fun meal(hour: Int): FriendInteraction = when (hour) {
        in 5..13 -> FriendInteraction.LUNCH
        in 14..19 -> FriendInteraction.DINNER
        else -> FriendInteraction.MORNING
    }

    /** 揪散步：週末白天是出去走走，其他時候是飯後散步。 */
    fun walk(today: Long, hour: Int): FriendInteraction =
        if (Types.isWeekend(today) && hour in Types.WEEKEND_WALK_HOURS) FriendInteraction.WEEKEND_WALK else FriendInteraction.EVENING_WALK

    /** 好友卡上的互動，由最該做的排到最平常的。前面幾個是只有遇到才會有的。 */
    private val CARD_ORDER: List<FriendInteraction> = listOf(
        FriendInteraction.BIRTHDAY,
        FriendInteraction.ANNIVERSARY,
        FriendInteraction.XMAS, FriendInteraction.NEW_YEAR, FriendInteraction.LUNAR_NEW_YEAR, FriendInteraction.LANTERN,
        FriendInteraction.DRAGON_BOAT, FriendInteraction.MID_AUTUMN, FriendInteraction.WINTER_SOLSTICE,
        FriendInteraction.CHILDREN_DAY, FriendInteraction.TEACHERS_DAY, FriendInteraction.FATHERS_DAY,
        FriendInteraction.MOTHERS_DAY, FriendInteraction.TREE_DAY,
        FriendInteraction.HUG,
        FriendInteraction.BADGE_CHEER,
        FriendInteraction.ALMOST,
        FriendInteraction.BIRTHDAY_SOON,
        FriendInteraction.QUEST_CLAP,
        FriendInteraction.MEAL_LIKE,
        FriendInteraction.ANSWER_LIKE,
        FriendInteraction.POKE,
        FriendInteraction.GOOD_MORNING,
        FriendInteraction.GOODNIGHT,
        FriendInteraction.HIGH_FIVE,
        FriendInteraction.WATER,
        FriendInteraction.YEAR_THANKS,
        FriendInteraction.CHEER,
        FriendInteraction.VISIT,
    )

    /**
     * 這位好友的卡片上現在最適合的互動，最多 [CARD_LIMIT] 個，第一個最重要。
     * 今天送過的不會換成別的，不然會一直冒出新的按鈕。
     */
    fun forCard(
        friend: FriendStatus,
        today: Long,
        hour: Int,
        /** 今天剛到連續記錄里程碑。 */
        milestone: Boolean = false,
        /** 一起挑戰中、對方今天還沒打勾。 */
        challengePending: Boolean = false,
        /** 好一陣子沒互動了。 */
        longTime: Boolean = false,
    ): List<FriendInteraction> {
        val suitable = Types.suggestedFor(friend, today, hour).toSet()
        val now = buildList {
            if (milestone && !friend.paused) add(FriendInteraction.HIGH_FIVE)
            if (longTime && !friend.paused) add(FriendInteraction.HELLO)
            if (challengePending && !friend.paused) add(FriendInteraction.CHALLENGE_CHEER)
        }
        // 生日和節日比什麼都優先，其他的排在剛剛發生的事後面。
        val (special, usual) = CARD_ORDER.filter { it in suitable }.partition { it in SPECIAL_DAYS }
        return (special + now + usual).distinct().take(CARD_LIMIT)
    }

    private val SPECIAL_DAYS = CARD_ORDER.take(CARD_ORDER.indexOf(FriendInteraction.HUG)).toSet()
}
