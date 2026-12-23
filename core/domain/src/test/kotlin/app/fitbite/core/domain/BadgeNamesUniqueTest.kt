package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class BadgeNamesUniqueTest {
    @Test fun namesAreUnique() {
        val names = Achievements.evaluate(
            Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0),
        ).map { it.title }
        assertEquals(names.groupBy { it }.filterValues { it.size > 1 }.keys, emptySet<String>())
    }
}
