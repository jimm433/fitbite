package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PicnicDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun juneEighteenth() {
        assertEquals(FriendInteraction.PICNIC_DAY, FriendInteraction.holidayOn(d(2027, 6, 18)))
        assertEquals("我也想去野餐了 🧺", FriendInteraction.mirrorLabel(FriendInteraction.PICNIC_DAY))
        assertTrue("今天國際野餐日，想去哪裡坐坐？🧺" in ChatQuickLines.forFriend(null, d(2027, 6, 18), 12))
    }
}
