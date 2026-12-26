package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FriendActionsTest {
    // 平日、沒有節日。
    private val today = LocalDate.of(2026, 3, 3).toEpochDay()

    private fun friend(
        logged: Boolean = false,
        paused: Boolean = false,
        birthday: String? = null,
        mood: Mood? = null,
    ) = FriendStatus(
        "a", "阿哲", "KAKA", 1, 3, if (logged) today else today - 1, null,
        paused = paused, birthday = birthday, mood = mood?.name, moodDay = mood?.let { today },
    )

    @Test
    fun cardNeverShowsMoreThanTwo() {
        for (day in today until today + 400) for (hour in 0..23) {
            val shown = FriendActions.forCard(friend(), day, hour, milestone = true, challengePending = true, longTime = true)
            assertTrue(shown.size in 1..FriendActions.CARD_LIMIT)
            assertEquals(shown.distinct(), shown)
        }
    }

    @Test
    fun remindsFirstWhenNotLogged() =
        assertEquals(FriendInteraction.POKE, FriendActions.forCard(friend(), today, 13).first())

    @Test
    fun loggedFriendIsNotReminded() =
        assertFalse(FriendInteraction.POKE in FriendActions.forCard(friend(logged = true), today, 13))

    @Test
    fun birthdayComesFirst() =
        assertEquals(FriendInteraction.BIRTHDAY, FriendActions.forCard(friend(birthday = "03-03"), today, 13, milestone = true).first())

    @Test
    fun tiredFriendGetsHug() =
        assertEquals(FriendInteraction.HUG, FriendActions.forCard(friend(mood = Mood.TIRED), today, 13).first())

    @Test
    fun milestoneGetsHighFive() =
        assertEquals(FriendInteraction.HIGH_FIVE, FriendActions.forCard(friend(logged = true), today, 13, milestone = true).first())

    @Test
    fun pausedFriendOnlyGetsCheerAndVisit() = assertEquals(
        listOf(FriendInteraction.CHEER, FriendInteraction.VISIT),
        FriendActions.forCard(friend(paused = true), today, 13, milestone = true, challengePending = true, longTime = true),
    )

    @Test
    fun wordsFollowTheTime() {
        assertEquals(FriendInteraction.GOOD_MORNING, FriendActions.greeting(8))
        assertEquals(FriendInteraction.HELLO, FriendActions.greeting(14))
        assertEquals(FriendInteraction.GOODNIGHT, FriendActions.greeting(22))
        assertEquals(FriendInteraction.LUNCH, FriendActions.meal(11))
        assertEquals(FriendInteraction.DINNER, FriendActions.meal(18))
        assertEquals(FriendInteraction.MORNING, FriendActions.meal(23))
        assertEquals(FriendInteraction.EVENING_WALK, FriendActions.walk(today, 19))
        assertEquals(FriendInteraction.WEEKEND_WALK, FriendActions.walk(LocalDate.of(2026, 3, 7).toEpochDay(), 10))
    }

    @Test
    fun everyActionIsInOneGroup() =
        assertEquals(FriendActions.Action.entries.toSet(), FriendActions.Group.entries.flatMap { it.actions }.toSet())

    @Test
    fun retiredBadgesHideUntilUnlocked() {
        val all = Achievements.evaluate(Achievements.Stats(0, emptySet(), 0, 0))
        val ids = all.map { it.id }.toSet()
        assertTrue(Achievements.RETIRED.all { it in ids })
        val shown = Achievements.visible(all)
        assertEquals(all.size - Achievements.RETIRED.size, shown.size)
        val earned = all.map { if (it.id == "song_5") it.copy(current = it.goal) else it }
        assertTrue(Achievements.visible(earned).any { it.id == "song_5" })
    }
}
