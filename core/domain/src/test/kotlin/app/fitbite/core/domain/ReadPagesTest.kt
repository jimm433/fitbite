package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadPagesTest {
    @Test fun weekendAfternoon() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sat, null)
        assertTrue(FriendInteraction.READ_PAGES in FriendInteraction.suggestedFor(f, sat, 14))
        assertFalse(FriendInteraction.READ_PAGES in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 14))
        assertFalse(FriendInteraction.READ_PAGES in FriendInteraction.suggestedFor(f, sat, 9))
        assertEquals("我也翻開書了 📖", FriendInteraction.mirrorLabel(FriendInteraction.READ_PAGES))
        assertEquals("揪你週末一起讀幾頁書 📖 回一聲吧", FriendFeed.inviteLine(FriendInteraction.READ_PAGES))
    }
}
