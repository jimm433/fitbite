package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KindsBadgeTest {
    private fun stats(k: Int) = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, interactionKindsSent = k)

    @Test fun fifteenKinds() {
        assertTrue(Achievements.evaluate(stats(15)).first { it.id == "kinds_15" }.unlocked)
        assertFalse(Achievements.evaluate(stats(14)).first { it.id == "kinds_15" }.unlocked)
    }
}
