package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SlowEatTest {
    @Test fun noon() {
        val day = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, day, null)
        assertTrue(FriendInteraction.SLOW_EAT in FriendInteraction.suggestedFor(f, day, 12))
        assertFalse(FriendInteraction.SLOW_EAT in FriendInteraction.suggestedFor(f, day, 16))
        assertEquals("好，我們都慢慢吃 🐢", FriendInteraction.mirrorLabel(FriendInteraction.SLOW_EAT))
        assertEquals("提醒你慢慢吃、好好嚐嚐味道 🐢 回一聲吧", FriendFeed.inviteLine(FriendInteraction.SLOW_EAT))
    }
}
