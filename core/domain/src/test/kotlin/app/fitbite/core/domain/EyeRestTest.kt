package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EyeRestTest {
    @Test fun weekdayLateMorning() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, wed, null)
        assertTrue(FriendInteraction.EYE_REST in FriendInteraction.suggestedFor(f, wed, 10))
        assertTrue(FriendInteraction.EYE_REST in FriendInteraction.suggestedFor(f, wed, 11))
        assertFalse(FriendInteraction.EYE_REST in FriendInteraction.suggestedFor(f, wed, 14))
        assertFalse(FriendInteraction.EYE_REST in FriendInteraction.suggestedFor(f, sat, 10))
        assertEquals("一起讓眼睛休息一下 👀", FriendInteraction.mirrorLabel(FriendInteraction.EYE_REST))
        assertEquals("提醒你讓眼睛休息一下 👀 回一聲吧", FriendFeed.inviteLine(FriendInteraction.EYE_REST))
    }
}
