package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FriendDaysTest {
    private val today = 20_000L

    @Test
    fun countsFirstDayAsOne() {
        assertEquals(1, FriendDays.daysTogether(today, today))
        assertEquals(30, FriendDays.daysTogether(today - 29, today))
        assertNull(FriendDays.daysTogether(null, today))
        assertNull(FriendDays.daysTogether(today + 1, today))
    }

    @Test
    fun anniversaries() {
        assertFalse(FriendDays.isAnniversary(1))
        assertTrue(FriendDays.isAnniversary(7))
        assertTrue(FriendDays.isAnniversary(100))
        assertFalse(FriendDays.isAnniversary(101))
        assertTrue(FriendDays.isAnniversary(366))
        assertEquals("🎂 今天是你們成為好友滿 1 年！", FriendDays.label(366))
        assertEquals("🎉 今天是你們成為好友第 30 天！", FriendDays.label(30))
        assertEquals("成為好友第 12 天", FriendDays.label(12))
    }
}
