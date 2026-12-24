package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MentalHealthDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun octoberTenth() {
        assertEquals(FriendInteraction.MENTAL_HEALTH_DAY, FriendInteraction.holidayOn(d(2027, 10, 10)))
        assertEquals("我也在這裡，一起好好照顧自己 🫶", FriendInteraction.mirrorLabel(FriendInteraction.MENTAL_HEALTH_DAY))
        assertTrue("今天世界心理健康日，最近還好嗎？想聊隨時找我 🫶" in ChatQuickLines.forFriend(null, d(2027, 10, 10), 12))
    }
}
