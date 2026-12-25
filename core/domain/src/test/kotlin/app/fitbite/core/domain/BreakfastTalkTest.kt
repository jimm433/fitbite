package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BreakfastTalkTest {
    @Test fun weekendMorning() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sat, null)
        assertTrue(FriendInteraction.BREAKFAST_TALK in FriendInteraction.suggestedFor(f, sat, 8))
        assertFalse(FriendInteraction.BREAKFAST_TALK in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 8))
        assertFalse(FriendInteraction.BREAKFAST_TALK in FriendInteraction.suggestedFor(f, sat, 13))
        assertEquals("我也聊聊我的 🥐", FriendInteraction.mirrorLabel(FriendInteraction.BREAKFAST_TALK))
        assertEquals("想聽你聊聊喜歡的早餐 🥐 回一聲吧", FriendFeed.inviteLine(FriendInteraction.BREAKFAST_TALK))
    }
}
