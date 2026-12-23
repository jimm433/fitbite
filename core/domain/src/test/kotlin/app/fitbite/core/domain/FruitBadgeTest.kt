package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FruitBadgeTest {
    private fun badge(n: Int) = Achievements.evaluate(
        Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, fruitInvitesSent = n),
    ).first { it.id == "fruit_5" }

    @Test fun unlocksAtFive() {
        assertFalse(badge(4).unlocked)
        assertTrue(badge(5).unlocked)
    }
}

class FruitFeedTest {
    @Test fun fruitInviteLine() {
        org.junit.Assert.assertEquals("揪你一起吃點水果 🍎 回一聲吧", FriendFeed.inviteLine(FriendInteraction.FRUIT))
    }
}
