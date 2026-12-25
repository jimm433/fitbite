package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StargazeTest {
    @Test fun weekendNight() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sat, null)
        assertTrue(FriendInteraction.STARGAZE in FriendInteraction.suggestedFor(f, sat, 20))
        assertFalse(FriendInteraction.STARGAZE in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 20))
        assertFalse(FriendInteraction.STARGAZE in FriendInteraction.suggestedFor(f, sat, 9))
        assertEquals("我也抬頭看到月亮了 🌙", FriendInteraction.mirrorLabel(FriendInteraction.STARGAZE))
        assertEquals("揪你抬頭看看今晚的月亮 🌙 回一聲吧", FriendFeed.inviteLine(FriendInteraction.STARGAZE))
    }
}
