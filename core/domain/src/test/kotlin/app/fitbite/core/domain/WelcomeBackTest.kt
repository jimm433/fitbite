package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WelcomeBackTest {
    @Test fun returnsGapWhenBackAfterThreeDays() {
        assertEquals(3, WelcomeBack.gapDays(96, 100, 100))
        assertEquals(10, WelcomeBack.gapDays(89, 100, 100))
    }

    @Test fun shortGapIsNotWelcomeBack() {
        assertNull(WelcomeBack.gapDays(97, 100, 100))
        assertNull(WelcomeBack.gapDays(99, 100, 100))
    }

    @Test fun needsLoggedTodayAndKnownPrevious() {
        assertNull(WelcomeBack.gapDays(90, 99, 100))
        assertNull(WelcomeBack.gapDays(null, 100, 100))
        assertNull(WelcomeBack.gapDays(100, 100, 100))
    }

    @Test fun notice() {
        assertNull(WelcomeBack.notice(emptyList()))
        assertEquals("小美 回來記錄了 👋", WelcomeBack.notice(listOf("小美"))!!.first)
        assertEquals("小美 等 2 位好友回來記錄了 👋", WelcomeBack.notice(listOf("小美", "阿明"))!!.first)
    }
}
