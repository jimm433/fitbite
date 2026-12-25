package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlantCareTest {
    @Test fun weekendAfternoon() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sat, null)
        assertTrue(FriendInteraction.PLANT_CARE in FriendInteraction.suggestedFor(f, sat, 16))
        assertFalse(FriendInteraction.PLANT_CARE in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 16))
        assertFalse(FriendInteraction.PLANT_CARE in FriendInteraction.suggestedFor(f, sat, 9))
        assertEquals("我的植物也喝水了 🪴", FriendInteraction.mirrorLabel(FriendInteraction.PLANT_CARE))
        assertEquals("揪你週末幫植物澆澆水 🪴 回一聲吧", FriendFeed.inviteLine(FriendInteraction.PLANT_CARE))
    }
}
