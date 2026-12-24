package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SongChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val line = "今天有聽到什麼好歌嗎？分享給我 🎵"
        assertTrue(line in ChatQuickLines.forFriend(null, sat, 21))
        assertFalse(line in ChatQuickLines.forFriend(null, sat, 15))
        assertTrue(WeeklyRecap.message(3, 0, 0, songs = 2).contains("和好友交換歌單 2 次 🎵"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("歌單"))
    }
}
