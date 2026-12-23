package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class YearThanksTest {
    private fun d(y: Int, m: Int, day: Int) = java.time.LocalDate.of(y, m, day).toEpochDay()

    @Test fun yearEndWindow() {
        assertFalse(FriendInteraction.isYearEnd(d(2026, 12, 25)))
        assertTrue(FriendInteraction.isYearEnd(d(2026, 12, 26)))
        assertTrue(FriendInteraction.isYearEnd(d(2026, 12, 30)))
        assertFalse(FriendInteraction.isYearEnd(d(2026, 12, 31)))
        assertFalse(FriendInteraction.isYearEnd(d(2026, 11, 28)))
    }

    @Test fun suggestedAtYearEndOnly() {
        val day = d(2026, 12, 28)
        val f = FriendStatus("u", "小美", "KAKA", 1, 1, day, null)
        assertTrue(FriendInteraction.YEAR_THANKS in FriendInteraction.suggestedFor(f, day, 12))
        assertFalse(FriendInteraction.YEAR_THANKS in FriendInteraction.suggestedFor(f, d(2026, 12, 23), 12))
        // 暫停分享的好友也可以道謝。
        assertTrue(FriendInteraction.YEAR_THANKS in FriendInteraction.suggestedFor(f.copy(paused = true), day, 12))
    }

    @Test fun reminderOncePerYear() {
        val day = d(2026, 12, 27)
        assertTrue(FriendInteraction.shouldRemindYearThanks(day, 20, 2, null))
        assertTrue(FriendInteraction.shouldRemindYearThanks(day, 20, 2, 2025))
        assertFalse(FriendInteraction.shouldRemindYearThanks(day, 20, 2, 2026))
        assertFalse(FriendInteraction.shouldRemindYearThanks(day, 20, 0, null))
        assertFalse(FriendInteraction.shouldRemindYearThanks(day, 15, 2, null))
        assertFalse(FriendInteraction.shouldRemindYearThanks(d(2026, 12, 31), 20, 2, null))
        assertEquals(FriendNotifyKind.CELEBRATIONS, FriendNotifyKind.of(4125))
    }

    @Test fun mirrorReply() {
        assertEquals("也謝謝你 🙏", FriendInteraction.mirrorLabel(FriendInteraction.YEAR_THANKS))
    }
}

class YearThanksReceivedTest {
    private fun d(m: Int, day: Int) = java.time.LocalDate.of(2026, m, day).toEpochDay()

    @Test fun seasonalWish() {
        org.junit.Assert.assertEquals(FriendInteraction.XMAS, FriendInteraction.seasonalWishOn(d(12, 25)))
        org.junit.Assert.assertEquals(FriendInteraction.YEAR_THANKS, FriendInteraction.seasonalWishOn(d(12, 28)))
        org.junit.Assert.assertEquals(FriendInteraction.NEW_YEAR, FriendInteraction.seasonalWishOn(d(12, 31)))
        org.junit.Assert.assertNull(FriendInteraction.seasonalWishOn(d(12, 23)))
    }

    @Test fun widgetEmoji() {
        org.junit.Assert.assertEquals("🙏", FriendInteraction.holidayEmoji(d(12, 27)))
        org.junit.Assert.assertEquals("🎄", FriendInteraction.holidayEmoji(d(12, 24)))
        org.junit.Assert.assertNull(FriendInteraction.holidayEmoji(d(12, 23)))
    }

    @Test fun receivedLine() {
        org.junit.Assert.assertEquals("今天收到 2 份年末感謝 🙏", FriendInteraction.holidayReceivedLine(FriendInteraction.YEAR_THANKS, 2))
        org.junit.Assert.assertNull(FriendInteraction.holidayReceivedLine(FriendInteraction.YEAR_THANKS, 0))
        org.junit.Assert.assertNull(FriendInteraction.holidayReceivedLine(FriendInteraction.CHEER, 3))
    }
}
