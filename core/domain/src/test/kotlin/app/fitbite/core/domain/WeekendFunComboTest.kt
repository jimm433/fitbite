package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeekendFunComboTest {
    @Test fun threeKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(weekendPlansSent = 1, brunchesSent = 2, recipesSent = 1)).first { it.id == "weekend_fun_trio" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(weekendPlansReceived = 1, recipesReceived = 1)).first { it.id == "weekend_fun_recv_trio" }.current)
    }
}
