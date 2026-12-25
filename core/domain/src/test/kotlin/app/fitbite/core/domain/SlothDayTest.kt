package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SlothDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun octoberTwentieth() {
        assertEquals(FriendInteraction.SLOTH_DAY, FriendInteraction.holidayOn(d(2027, 10, 20)))
        assertEquals("一起慢慢來 🦥", FriendInteraction.mirrorLabel(FriendInteraction.SLOTH_DAY))
        assertTrue("今天國際樹懶日，今天有好好休息嗎？🦥" in ChatQuickLines.forFriend(null, d(2027, 10, 20), 12))
    }
}
