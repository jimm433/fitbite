package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SunsetTest {
    @Test fun evening() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, wed, null)
        assertTrue(FriendInteraction.SUNSET in FriendInteraction.suggestedFor(f, wed, 17))
        assertFalse(FriendInteraction.SUNSET in FriendInteraction.suggestedFor(f, wed, 10))
        assertEquals("我也去看看天空 🌇", FriendInteraction.mirrorLabel(FriendInteraction.SUNSET))
        assertEquals("揪你抬頭看看夕陽 🌇 回一聲吧", FriendFeed.inviteLine(FriendInteraction.SUNSET))
    }
}
