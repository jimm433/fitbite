package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TeaDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun maySecondTwentyFirst() {
        assertEquals(FriendInteraction.TEA_DAY, FriendInteraction.holidayOn(d(2027, 5, 21)))
        assertEquals("我也泡一杯了 🍵", FriendInteraction.mirrorLabel(FriendInteraction.TEA_DAY))
        assertTrue("今天國際茶日，你喜歡喝什麼茶？🍵" in ChatQuickLines.forFriend(null, d(2027, 5, 21), 12))
    }
}
