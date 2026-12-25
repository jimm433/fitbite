package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VegDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun novemberFirst() {
        assertEquals(FriendInteraction.VEG_DAY, FriendInteraction.holidayOn(d(2027, 11, 1)))
        assertEquals("好，我也多吃一份菜 🥦", FriendInteraction.mirrorLabel(FriendInteraction.VEG_DAY))
        assertTrue("今天世界蔬食日，你今天吃了什麼菜？🥦" in ChatQuickLines.forFriend(null, d(2027, 11, 1), 12))
    }
}
