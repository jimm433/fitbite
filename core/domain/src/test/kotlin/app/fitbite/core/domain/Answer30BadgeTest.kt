package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Answer30BadgeTest {
    private fun badge(n: Int) = Achievements.evaluate(
        Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, answerDays = n),
    ).first { it.id == "answer_30" }

    @Test fun unlocksAtThirty() {
        assertFalse(badge(29).unlocked)
        assertTrue(badge(30).unlocked)
    }
}
