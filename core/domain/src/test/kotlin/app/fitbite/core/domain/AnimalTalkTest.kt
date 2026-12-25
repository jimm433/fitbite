package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnimalTalkTest {
    @Test fun weekdayDusk() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sat, null)
        assertTrue(FriendInteraction.ANIMAL_TALK in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 14))
        assertFalse(FriendInteraction.ANIMAL_TALK in FriendInteraction.suggestedFor(f, sat, 17))
        assertFalse(FriendInteraction.ANIMAL_TALK in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 9))
        assertEquals("我也聊聊我的 🐨", FriendInteraction.mirrorLabel(FriendInteraction.ANIMAL_TALK))
        assertEquals("想聽你聊聊喜歡的動物 🐨 回一聲吧", FriendFeed.inviteLine(FriendInteraction.ANIMAL_TALK))
    }
}
