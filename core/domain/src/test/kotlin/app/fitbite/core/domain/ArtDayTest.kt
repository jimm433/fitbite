package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun aprilFifteenth() {
        assertEquals(FriendInteraction.ART_DAY, FriendInteraction.holidayOn(d(2027, 4, 15)))
        assertEquals("一起欣賞美 🖼️", FriendInteraction.mirrorLabel(FriendInteraction.ART_DAY))
        assertTrue("今天世界藝術日，最近有看到喜歡的作品嗎？🖼️" in ChatQuickLines.forFriend(null, d(2027, 4, 15), 12))
    }
}
