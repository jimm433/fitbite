package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class FriendDaysWidgetTest {
    @Test fun mark() {
        assertEquals("", FriendDays.widgetMark(null, 10L))
        assertEquals(" 🎉", FriendDays.widgetMark(1L, 100L))
        assertEquals("", FriendDays.widgetMark(1L, 101L))
        assertEquals(" 🎉", FriendDays.widgetMark(0L, 365L))
    }
}
