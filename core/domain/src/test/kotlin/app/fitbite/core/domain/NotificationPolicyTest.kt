package app.fitbite.core.domain

import app.fitbite.core.domain.NotificationPolicy.WeightReminder
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationPolicyTest {
    @Test fun quietHoursCrossMidnight() {
        val start = 22 * 60
        val end = 7 * 60
        assertTrue(NotificationPolicy.isQuiet(23 * 60, start, end))
        assertTrue(NotificationPolicy.isQuiet(0, start, end))
        assertFalse(NotificationPolicy.isQuiet(end, start, end))
        assertFalse(NotificationPolicy.isQuiet(12 * 60, start, end))
    }

    @Test fun quietHoursSameDayAndEmpty() {
        assertTrue(NotificationPolicy.isQuiet(10 * 60, 9 * 60, 15 * 60))
        assertFalse(NotificationPolicy.isQuiet(16 * 60, 9 * 60, 15 * 60))
        assertFalse(NotificationPolicy.isQuiet(600, 600, 600))
    }

    @Test fun cap() {
        assertTrue(NotificationPolicy.underCap(99, null))
        assertTrue(NotificationPolicy.underCap(2, 3))
        assertFalse(NotificationPolicy.underCap(3, 3))
    }

    @Test fun weightReminder() {
        assertTrue(NotificationPolicy.shouldRemindWeight(WeightReminder.DAILY, 3, 8, false))
        assertFalse(NotificationPolicy.shouldRemindWeight(WeightReminder.DAILY, 3, 8, true))
        assertFalse(NotificationPolicy.shouldRemindWeight(WeightReminder.DAILY, 3, 15, false))
        assertTrue(NotificationPolicy.shouldRemindWeight(WeightReminder.WEEKLY, 1, 8, false))
        assertFalse(NotificationPolicy.shouldRemindWeight(WeightReminder.WEEKLY, 2, 8, false))
        assertFalse(NotificationPolicy.shouldRemindWeight(WeightReminder.OFF, 1, 8, false))
    }
}
