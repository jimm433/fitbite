package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeTest {
    @Test fun weekendNoon() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sat, null)
        assertTrue(FriendInteraction.RECIPE in FriendInteraction.suggestedFor(f, sat, 11))
        assertFalse(FriendInteraction.RECIPE in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 11))
        assertFalse(FriendInteraction.RECIPE in FriendInteraction.suggestedFor(f, sat, 9))
        assertEquals("我也分享一道給你 🍳", FriendInteraction.mirrorLabel(FriendInteraction.RECIPE))
        assertEquals("跟你分享一道簡單料理 🍳 回一聲吧", FriendFeed.inviteLine(FriendInteraction.RECIPE))
    }
}
