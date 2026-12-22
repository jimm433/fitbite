package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InteractionStreakTest {
    @Test
    fun sentAndReceivedBothCount() {
        assertEquals(3, InteractionStreak.of(setOf(10L, 8L), setOf(9L), 10L))
        // 今天還沒互動也不會斷，從昨天往回算。
        assertEquals(2, InteractionStreak.of(setOf(9L), setOf(8L), 10L))
        assertEquals(0, InteractionStreak.of(setOf(5L), emptySet(), 10L))
    }

    @Test
    fun lineOnlyFromTwoDays() {
        assertNull(InteractionStreak.line(1))
        assertEquals("💬 你們連續 4 天有互動", InteractionStreak.line(4))
    }
}
