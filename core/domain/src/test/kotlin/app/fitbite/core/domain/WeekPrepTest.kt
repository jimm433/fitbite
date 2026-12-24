package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeekPrepTest {
    @Test fun combos() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(groceriesSent = 1, mealPrepsSent = 1, bentosSent = 1)).first { it.id == "week_prep" }.unlocked)
        val r = Achievements.evaluate(base.copy(bentosReceived = 2)).first { it.id == "week_prep_recv" }
        assertEquals(1, r.current)
        assertFalse(r.unlocked)
    }
}
