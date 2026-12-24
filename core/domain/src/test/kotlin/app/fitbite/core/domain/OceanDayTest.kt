package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class OceanDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun juneEighth() {
        assertEquals(FriendInteraction.OCEAN_DAY, FriendInteraction.holidayOn(d(2027, 6, 8)))
        assertNotEquals(FriendInteraction.OCEAN_DAY, FriendInteraction.holidayOn(d(2027, 6, 7)))
        assertEquals("好，今天一起不用吸管 🌊", FriendInteraction.mirrorLabel(FriendInteraction.OCEAN_DAY))
    }
}
