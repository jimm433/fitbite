package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EyeCareTrioTest {
    private fun stats(e: Int, p: Int, s: Int) = Achievements.Stats(
        totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0,
        eyeRestsSent = e, phoneDownsSent = p, sunshinesSent = s,
    )

    @Test fun allThreeKinds() {
        assertTrue(Achievements.evaluate(stats(1, 1, 1)).first { it.id == "eye_care_trio" }.unlocked)
        val two = Achievements.evaluate(stats(3, 1, 0)).first { it.id == "eye_care_trio" }
        assertFalse(two.unlocked)
        assertEquals(2, two.current)
    }
}
