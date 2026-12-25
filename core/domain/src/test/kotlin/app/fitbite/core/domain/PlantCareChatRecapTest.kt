package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlantCareChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "你家的植物最近長得好嗎？🪴"
        assertTrue(line in ChatQuickLines.forFriend(null, sat, 16))
        assertFalse(line in ChatQuickLines.forFriend(null, wed, 16))
        assertTrue(WeeklyRecap.message(3, 0, 0, plantCares = 2).contains("揪好友幫植物澆水 2 次 🪴"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("植物"))
    }
}
