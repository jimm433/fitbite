package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SendSmileTest {
    @Test fun weekdayMorning() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sat, null)
        assertTrue(FriendInteraction.SEND_SMILE in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 10))
        assertFalse(FriendInteraction.SEND_SMILE in FriendInteraction.suggestedFor(f, sat, 10))
        assertFalse(FriendInteraction.SEND_SMILE in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 14))
        assertEquals("也回你一個微笑 🙂", FriendInteraction.mirrorLabel(FriendInteraction.SEND_SMILE))
        assertEquals("送你一個微笑 🙂 回一聲吧", FriendFeed.inviteLine(FriendInteraction.SEND_SMILE))
    }
}
