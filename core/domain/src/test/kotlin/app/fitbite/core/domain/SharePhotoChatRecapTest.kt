package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SharePhotoChatRecapTest {
    @Test fun chatAndRecap() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val sat = LocalDate.of(2027, 3, 13).toEpochDay()
        val line = "今天有拍到什麼好看的嗎？📸"
        assertTrue(line in ChatQuickLines.forFriend(null, wed, 18))
        assertFalse(line in ChatQuickLines.forFriend(null, sat, 18))
        assertTrue(WeeklyRecap.message(3, 0, 0, sharePhotos = 2).contains("跟好友分享照片 2 次 📸"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("分享照片"))
    }
}
