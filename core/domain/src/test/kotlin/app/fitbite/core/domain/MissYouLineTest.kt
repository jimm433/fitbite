package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MissYouLineTest {
    @Test fun lastDayIsLatestOfSentAndReceived() {
        assertEquals(12L, InteractionStreak.lastDay(setOf(3L, 10L), setOf(12L, 5L)))
        assertNull(InteractionStreak.lastDay(emptySet(), emptySet()))
    }

    @Test fun recentInteractionShowsNothing() {
        assertNull(InteractionStreak.missLine(100L, 104L))
    }

    @Test fun fiveDaysShowsNudge() {
        assertEquals("👋 你們 5 天沒互動了，打聲招呼吧", InteractionStreak.missLine(100L, 105L))
    }

    @Test fun veryOldOrNeverShowsNothing() {
        assertNull(InteractionStreak.missLine(100L, 161L))
        assertNull(InteractionStreak.missLine(null, 161L))
    }
}
