package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnnivWishBadgeTest {
    private fun badge(n: Int) = Achievements.evaluate(
        Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, anniversaryWishesSent = n),
    ).first { it.id == "anniv_wish_1" }

    @Test fun unlocks() {
        assertFalse(badge(0).unlocked)
        assertTrue(badge(1).unlocked)
    }
}
