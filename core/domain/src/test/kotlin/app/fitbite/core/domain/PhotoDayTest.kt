package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun augustNineteenth() {
        assertEquals(FriendInteraction.PHOTO_DAY, FriendInteraction.holidayOn(d(2027, 8, 19)))
        assertEquals("我也拍了一張小風景 📷", FriendInteraction.mirrorLabel(FriendInteraction.PHOTO_DAY))
        assertTrue("今天世界攝影日，有拍到什麼好看的嗎？📷" in ChatQuickLines.forFriend(null, d(2027, 8, 19), 12))
    }
}
