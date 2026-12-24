package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BrunchTest {
    @Test fun weekendMorning() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sat, null)
        assertTrue(FriendInteraction.BRUNCH in FriendInteraction.suggestedFor(f, sat, 10))
        assertFalse(FriendInteraction.BRUNCH in FriendInteraction.suggestedFor(f, wed, 10))
        assertFalse(FriendInteraction.BRUNCH in FriendInteraction.suggestedFor(f, sat, 14))
        assertEquals("好呀，一起吃早午餐 🥞", FriendInteraction.mirrorLabel(FriendInteraction.BRUNCH))
        assertEquals("揪你週末一起吃早午餐 🥞 回一聲吧", FriendFeed.inviteLine(FriendInteraction.BRUNCH))
    }
}
