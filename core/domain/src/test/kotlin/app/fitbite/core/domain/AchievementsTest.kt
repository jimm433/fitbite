package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementsTest {
    @Test
    fun longestRun() {
        assertEquals(0, Achievements.longestRun(emptySet()))
        assertEquals(3, Achievements.longestRun(setOf(1, 2, 3, 5, 6, 10)))
        assertEquals(1, Achievements.longestRun(setOf(4)))
    }

    @Test
    fun badgesUnlockByProgress() {
        val stats = Achievements.Stats(
            totalEntries = 12,
            loggedDays = (100L..107L).toSet(),
            breakfastDays = 3,
            weighIns = 4,
        )
        val badges = Achievements.evaluate(stats).associateBy { it.id }
        assertTrue(badges.getValue("first_log").unlocked)
        assertTrue(badges.getValue("streak_7").unlocked)
        assertFalse(badges.getValue("streak_14").unlocked)
        assertTrue(badges.getValue("weigh_4").unlocked)
        assertEquals(3f / 7f, badges.getValue("breakfast_7").fraction, 0.0001f)
    }

    @Test
    fun friendInteractionBadges() {
        val badges = Achievements.evaluate(Achievements.Stats(0, emptySet(), 0, 0, interactionsSent = 30))
            .associateBy { it.id }
        assertTrue(badges.getValue("cheer_1").unlocked)
        assertTrue(badges.getValue("cheer_30").unlocked)
        assertFalse(badges.getValue("cheer_100").unlocked)
    }

    @Test
    fun questBadge() {
        val badges = Achievements.evaluate(Achievements.Stats(0, emptySet(), 0, 0, questDays = 7)).associateBy { it.id }
        assertTrue(badges.getValue("quest_7").unlocked)
    }

    @Test
    fun emptyStatsUnlockNothing() {
        val badges = Achievements.evaluate(Achievements.Stats(0, emptySet(), 0, 0))
        assertTrue(badges.none { it.unlocked })
    }
}

class FriendBadgesTest {
    @org.junit.Test
    fun friendCountBadges() {
        val badges = Achievements.evaluate(Achievements.Stats(0, emptySet(), 0, 0, friendCount = 3)).associateBy { it.id }
        org.junit.Assert.assertTrue(badges.getValue("friends_1").unlocked)
        org.junit.Assert.assertTrue(badges.getValue("friends_3").unlocked)
        org.junit.Assert.assertFalse(badges.getValue("friends_8").unlocked)
    }
}

class ChallengeBadgesTest {
    @org.junit.Test
    fun challengeBadges() {
        val badges = Achievements.evaluate(Achievements.Stats(0, emptySet(), 0, 0, challengesFinished = 1)).associateBy { it.id }
        org.junit.Assert.assertTrue(badges.getValue("challenge_1").unlocked)
        org.junit.Assert.assertFalse(badges.getValue("challenge_5").unlocked)
    }

    @org.junit.Test
    fun duoStreakBadges() {
        val badges = Achievements.evaluate(Achievements.Stats(0, emptySet(), 0, 0, bestDuoStreak = 3)).associateBy { it.id }
        org.junit.Assert.assertTrue(badges.getValue("duo_3").unlocked)
        org.junit.Assert.assertFalse(badges.getValue("duo_14").unlocked)
    }

    @Test
    fun interactionTypeBadges() {
        val badges = Achievements.evaluate(
            Achievements.Stats(0, emptySet(), 0, 0, snacksSent = 10, morningCallsSent = 4, birthdayWishesSent = 1),
        ).associateBy { it.id }
        assertTrue(badges.getValue("snack_10").unlocked)
        assertFalse(badges.getValue("morning_5").unlocked)
        assertTrue(badges.getValue("birthday_1").unlocked)
    }
}
