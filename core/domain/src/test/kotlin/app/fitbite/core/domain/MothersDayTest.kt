package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MothersDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun secondSundayOfMay() {
        // 2027-05-09 是 5 月第二個週日；5/2 是第一個週日（世界大笑日）。
        assertEquals(FriendInteraction.MOTHERS_DAY, FriendInteraction.holidayOn(d(2027, 5, 9)))
        assertNotEquals(FriendInteraction.MOTHERS_DAY, FriendInteraction.holidayOn(d(2027, 5, 2)))
        assertNotEquals(FriendInteraction.MOTHERS_DAY, FriendInteraction.holidayOn(d(2027, 5, 16)))
        assertEquals("我也跟家人說謝謝了 💐", FriendInteraction.mirrorLabel(FriendInteraction.MOTHERS_DAY))
        assertTrue("今天母親節，有跟家人聊聊天嗎？💐" in ChatQuickLines.forFriend(null, d(2027, 5, 9), 12))
    }
}
