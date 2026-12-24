package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PicnicTest {
    @Test fun mildWeekend() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val julySat = LocalDate.of(2027, 7, 3).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sat, null)
        assertTrue(FriendInteraction.PICNIC in FriendInteraction.suggestedFor(f, sat, 11))
        assertFalse(FriendInteraction.PICNIC in FriendInteraction.suggestedFor(f, wed, 11))
        assertFalse(FriendInteraction.PICNIC in FriendInteraction.suggestedFor(f, julySat, 11))
        assertEquals("好呀，一起去野餐 🧺", FriendInteraction.mirrorLabel(FriendInteraction.PICNIC))
        assertEquals("揪你週末一起去野餐 🧺 回一聲吧", FriendFeed.inviteLine(FriendInteraction.PICNIC))
    }
}
