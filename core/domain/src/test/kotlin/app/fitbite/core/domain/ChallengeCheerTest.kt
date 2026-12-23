package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChallengeCheerTest {
    @Test fun mirror() {
        assertEquals("一起打勾 💪", FriendInteraction.mirrorLabel(FriendInteraction.CHALLENGE_CHEER))
        assertEquals("也抱抱你 🤗", FriendInteraction.mirrorLabel(FriendInteraction.HUG))
    }

    private fun badge(n: Int) = Achievements.evaluate(
        Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, challengeCheersSent = n),
    ).first { it.id == "challenge_cheer_5" }

    @Test fun badgeAtFive() {
        assertFalse(badge(4).unlocked)
        assertTrue(badge(5).unlocked)
    }
}
