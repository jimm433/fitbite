package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MutualStreakTest {
    @Test fun countsBackFromToday() {
        assertEquals(3, MutualCare.streak(setOf(8L, 9L, 10L), setOf(8L, 9L, 10L), 10))
    }

    @Test fun todayNotYet_startsYesterday() {
        assertEquals(2, MutualCare.streak(setOf(8L, 9L), setOf(8L, 9L, 10L), 10))
        assertEquals("🔥 你們的火花 3 天", MutualCare.streakLine(setOf(7L, 8L, 9L), setOf(7L, 8L, 9L), 10))
    }

    @Test fun oneDay_noLine() {
        assertNull(MutualCare.streakLine(setOf(10L), setOf(10L), 10))
        assertEquals(0, MutualCare.streak(setOf(7L), setOf(7L), 10))
    }
}
