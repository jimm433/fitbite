package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class BadgeUniqueTest {
    private val all = Achievements.evaluate(
        Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0),
    )

    @Test fun idsAreUnique() {
        val dupes = all.groupBy { it.id }.filterValues { it.size > 1 }.keys
        assertEquals(emptySet<String>(), dupes)
    }

    @Test fun titlesAreUnique() {
        val dupes = all.groupBy { it.title }.filterValues { it.size > 1 }.keys
        assertEquals(emptySet<String>(), dupes)
    }
}
