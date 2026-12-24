package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BentoTest {
    @Test fun sundayEvening() {
        val sun = LocalDate.of(2027, 3, 7).toEpochDay()
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sun, null)
        assertTrue(FriendInteraction.BENTO in FriendInteraction.suggestedFor(f, sun, 20))
        assertFalse(FriendInteraction.BENTO in FriendInteraction.suggestedFor(f, sun, 12))
        assertFalse(FriendInteraction.BENTO in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = sat), sat, 20))
        assertEquals("好，明天一起帶便當 🍱", FriendInteraction.mirrorLabel(FriendInteraction.BENTO))
        assertEquals("約你明天一起帶便當 🍱 回一聲吧", FriendFeed.inviteLine(FriendInteraction.BENTO))
    }
}
