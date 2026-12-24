package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PostureTest {
    @Test fun weekdayMorning() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, wed, null)
        assertTrue(FriendInteraction.POSTURE in FriendInteraction.suggestedFor(f, wed, 9))
        assertFalse(FriendInteraction.POSTURE in FriendInteraction.suggestedFor(f, wed, 14))
        assertFalse(FriendInteraction.POSTURE in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = sat), sat, 9))
        assertEquals("你也坐正、放鬆肩膀 🪑", FriendInteraction.mirrorLabel(FriendInteraction.POSTURE))
        assertEquals("提醒你坐正、放鬆肩膀 🪑 回一聲吧", FriendFeed.inviteLine(FriendInteraction.POSTURE))
    }
}
