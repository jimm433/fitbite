package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnswerBadgeTest {
    private fun badge(n: Int) = Achievements.evaluate(
        Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, answerDays = n),
    ).first { it.id == "answer_7" }

    @Test fun unlocksAtSeven() {
        assertFalse(badge(6).unlocked)
        assertTrue(badge(7).unlocked)
    }
}
