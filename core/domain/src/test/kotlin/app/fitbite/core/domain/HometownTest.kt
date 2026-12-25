package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HometownTest {
    @Test fun weekendEvening() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sat, null)
        assertTrue(FriendInteraction.HOMETOWN in FriendInteraction.suggestedFor(f, sat, 18))
        assertFalse(FriendInteraction.HOMETOWN in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 18))
        assertFalse(FriendInteraction.HOMETOWN in FriendInteraction.suggestedFor(f, sat, 16))
        assertEquals("我也聊聊我的 🏡", FriendInteraction.mirrorLabel(FriendInteraction.HOMETOWN))
        assertEquals("想聽你聊聊家鄉味 🏡 回一聲吧", FriendFeed.inviteLine(FriendInteraction.HOMETOWN))
    }
}
