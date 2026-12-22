package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FriendshipBadgeTest {
    @Test fun longest() {
        assertEquals(0, FriendDays.longest(emptyList(), 10L))
        assertEquals(51, FriendDays.longest(listOf(null, 71L, 50L), 100L))
    }

    @Test fun badge() {
        val stats = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, longestFriendship = 30)
        val b = Achievements.evaluate(stats).first { it.id == "friendship_30" }
        assertTrue(b.unlocked)
    }
}
