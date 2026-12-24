package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JournalTest {
    @Test fun bedtime() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, wed, null)
        assertTrue(FriendInteraction.JOURNAL in FriendInteraction.suggestedFor(f, wed, 21))
        assertFalse(FriendInteraction.JOURNAL in FriendInteraction.suggestedFor(f, wed, 8))
        assertEquals("我也寫一句 ✍️", FriendInteraction.mirrorLabel(FriendInteraction.JOURNAL))
        assertEquals("揪你睡前寫一句小日記 ✍️ 回一聲吧", FriendFeed.inviteLine(FriendInteraction.JOURNAL))
    }
}
