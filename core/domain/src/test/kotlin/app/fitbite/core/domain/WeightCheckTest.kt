package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeightCheckTest {
    private val history = listOf(10L to 63.0, 17L to 62.4)

    @Test fun normalChangeIsFine() {
        assertNull(WeightCheck.jump(history, 18, 61.5))
        assertNull(WeightCheck.jump(emptyList(), 18, 50.0))
    }

    @Test fun typoStandsOut() {
        assertEquals(-36.4, WeightCheck.jump(history, 18, 26.0)!!, 0.001)
    }

    @Test fun comparesWithTheNearestDayAndIgnoresLongGaps() {
        assertEquals(5.0, WeightCheck.jump(history, 11, 68.0)!!, 0.001)
        assertNull(WeightCheck.jump(history, 100, 55.0))
    }
}
