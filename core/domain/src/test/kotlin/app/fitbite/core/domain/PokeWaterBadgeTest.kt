package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PokeWaterBadgeTest {
    private fun badges(pokes: Int, water: Int) = Achievements.evaluate(
        Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, pokesSent = pokes, waterRemindersSent = water),
    )

    @Test fun unlocksAtTen() {
        assertFalse(badges(9, 0).first { it.id == "poke_10" }.unlocked)
        assertTrue(badges(10, 0).first { it.id == "poke_10" }.unlocked)
        assertFalse(badges(10, 9).first { it.id == "water_10" }.unlocked)
        assertTrue(badges(0, 10).first { it.id == "water_10" }.unlocked)
    }
}
