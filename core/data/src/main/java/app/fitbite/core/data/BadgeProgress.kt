package app.fitbite.core.data

import android.content.Context
import app.fitbite.core.domain.Achievements
import app.fitbite.core.domain.Challenge
import app.fitbite.core.model.MealType
import kotlinx.coroutines.flow.first

/** 讀取本機資料算出成就徽章，並記住已經看過（通知過）的徽章。 */
object BadgeProgress {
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
            birthdayWishesSent = SocialStats.sentOfType(context, "BIRTHDAY"),
            stickersSent = SocialStats.sentOfType(context, "STICKER"),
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
}
