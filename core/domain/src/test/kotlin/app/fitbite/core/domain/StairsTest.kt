package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StairsTest {
    @Test fun weekdayMorning() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, wed, null)
        assertTrue(FriendInteraction.STAIRS in FriendInteraction.suggestedFor(f, wed, 10))
        assertFalse(FriendInteraction.STAIRS in FriendInteraction.suggestedFor(f, sat, 10))
        assertFalse(FriendInteraction.STAIRS in FriendInteraction.suggestedFor(f, wed, 15))
        assertEquals("好，我也走一段樓梯 🪜", FriendInteraction.mirrorLabel(FriendInteraction.STAIRS))
        assertEquals("揪你今天走一段樓梯 🪜 回一聲吧", FriendFeed.inviteLine(FriendInteraction.STAIRS))
    }
}
