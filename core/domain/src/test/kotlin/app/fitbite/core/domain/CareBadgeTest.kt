package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CareBadgeTest {
    @Test
    fun unlocksAtSevenDays() {
        fun badge(run: Int) = Achievements.evaluate(Achievements.Stats(0, emptySet(), 0, 0, careStreak = run)).first { it.id == "care_7" }
        assertFalse(badge(6).unlocked)
        assertTrue(badge(7).unlocked)
        assertTrue(Achievements.longestRun((1L..7L).toSet()) >= 7)
    }
}
