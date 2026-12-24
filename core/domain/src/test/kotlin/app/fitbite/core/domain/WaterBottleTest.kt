package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WaterBottleTest {
    @Test fun weekdayMorning() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, wed, null)
        assertTrue(FriendInteraction.WATER_BOTTLE in FriendInteraction.suggestedFor(f, wed, 7))
        assertFalse(FriendInteraction.WATER_BOTTLE in FriendInteraction.suggestedFor(f, wed, 10))
        assertFalse(FriendInteraction.WATER_BOTTLE in FriendInteraction.suggestedFor(f, sat, 7))
        assertEquals("你也記得帶水壺 🫗", FriendInteraction.mirrorLabel(FriendInteraction.WATER_BOTTLE))
        assertEquals("提醒你出門記得帶水壺 🫗 回一聲吧", FriendFeed.inviteLine(FriendInteraction.WATER_BOTTLE))
    }
}
