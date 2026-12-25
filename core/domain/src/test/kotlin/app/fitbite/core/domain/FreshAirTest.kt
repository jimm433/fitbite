package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FreshAirTest {
    @Test fun morning() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, wed, null)
        assertTrue(FriendInteraction.FRESH_AIR in FriendInteraction.suggestedFor(f, wed, 8))
        assertFalse(FriendInteraction.FRESH_AIR in FriendInteraction.suggestedFor(f, wed, 21))
        assertEquals("我也開窗了 🪟", FriendInteraction.mirrorLabel(FriendInteraction.FRESH_AIR))
        assertEquals("揪你早上開窗透透氣 🪟 回一聲吧", FriendFeed.inviteLine(FriendInteraction.FRESH_AIR))
    }
}
