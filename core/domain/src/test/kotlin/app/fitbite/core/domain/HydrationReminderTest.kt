package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HydrationReminderTest {
    @Test
    fun quietOutsideHoursOrWhenDone() {
        assertFalse(Hydration.shouldRemind(8 * 60, 0, 2000))
        assertFalse(Hydration.shouldRemind(22 * 60, 0, 2000))
        assertFalse(Hydration.shouldRemind(15 * 60, 2000, 2000))
    }

    @Test
    fun remindsWhenBehindByMoreThanACup() {
        // 15:00 時大約該喝一半（1000 ml）
        assertTrue(Hydration.shouldRemind(15 * 60, 500, 2000))
        assertFalse(Hydration.shouldRemind(15 * 60, 800, 2000))
        assertFalse(Hydration.shouldRemind(9 * 60 + 30, 0, 2000))
    }
}
