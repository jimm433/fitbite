package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TidyUpTest {
    @Test fun weekendMorning() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sat, null)
        assertTrue(FriendInteraction.TIDY_UP in FriendInteraction.suggestedFor(f, sat, 10))
        assertFalse(FriendInteraction.TIDY_UP in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 10))
        assertFalse(FriendInteraction.TIDY_UP in FriendInteraction.suggestedFor(f, sat, 20))
        assertEquals("我也來整理 🧹", FriendInteraction.mirrorLabel(FriendInteraction.TIDY_UP))
        assertEquals("揪你週末一起整理一下 🧹 回一聲吧", FriendFeed.inviteLine(FriendInteraction.TIDY_UP))
    }
}
