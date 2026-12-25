package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FathersDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun augustEighth() {
        assertEquals(FriendInteraction.FATHERS_DAY, FriendInteraction.holidayOn(d(2027, 8, 8)))
        assertEquals("我也跟家人說謝謝了 👔", FriendInteraction.mirrorLabel(FriendInteraction.FATHERS_DAY))
        assertTrue("今天父親節，有跟家人聊聊天嗎？👔" in ChatQuickLines.forFriend(null, d(2027, 8, 8), 12))
    }
}
