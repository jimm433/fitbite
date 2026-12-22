package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeeklyBuddyTest {
    @Test fun needsThreeDays() {
        assertNull(WeeklyBuddy.line(mapOf("阿明" to 2)))
        assertNull(WeeklyBuddy.line(emptyMap()))
    }

    @Test fun picksMostDays() {
        assertEquals("🤝 這週最常互動：小美（5 天）", WeeklyBuddy.line(mapOf("阿明" to 3, "小美" to 5)))
    }

    @Test fun tiesListUpToTwo() {
        assertEquals("🤝 這週最常互動：A、B（4 天）", WeeklyBuddy.line(mapOf("C" to 4, "B" to 4, "A" to 4)))
    }

    @Test fun countsOnlyLastSevenDays() {
        assertEquals(2, WeeklyBuddy.daysWithin(setOf(93L, 94L, 100L), 100L))
    }
}
