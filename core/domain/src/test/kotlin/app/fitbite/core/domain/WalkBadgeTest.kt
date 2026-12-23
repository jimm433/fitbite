package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WalkBadgeTest {
    private fun badge(n: Int) = Achievements.evaluate(
        Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, walkInvitesSent = n),
    ).first { it.id == "walk_3" }

    @Test fun unlocksAtThree() {
        assertFalse(badge(2).unlocked)
        assertTrue(badge(3).unlocked)
    }
}

class WalkThanksTest {
    @Test fun reply() {
        org.junit.Assert.assertEquals("好呀，一起出去走走 🚶", ChatQuickLines.thanksLine(listOf(FriendInteraction.WEEKEND_WALK)))
    }
}
