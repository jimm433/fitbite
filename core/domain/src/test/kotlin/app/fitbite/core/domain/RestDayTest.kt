package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RestDayTest {
    @Test fun sundayMorning() {
        val sun = LocalDate.of(2027, 3, 7).toEpochDay()
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sun, null)
        assertTrue(FriendInteraction.REST_DAY in FriendInteraction.suggestedFor(f, sun, 10))
        assertFalse(FriendInteraction.REST_DAY in FriendInteraction.suggestedFor(f, sun, 15))
        assertFalse(FriendInteraction.REST_DAY in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = sat), sat, 10))
        assertEquals("你也好好放鬆一下 🛋️", FriendInteraction.mirrorLabel(FriendInteraction.REST_DAY))
        assertEquals("提醒你週日好好放鬆一下 🛋️ 回一聲吧", FriendFeed.inviteLine(FriendInteraction.REST_DAY))
    }
}
