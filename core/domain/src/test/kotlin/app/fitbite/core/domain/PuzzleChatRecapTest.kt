package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PuzzleChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 13).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "來猜個謎題吧，猜不到我再公布答案 🧩"
        assertTrue(line in ChatQuickLines.forFriend(null, sat, 13))
        assertFalse(line in ChatQuickLines.forFriend(null, wed, 13))
        assertTrue(WeeklyRecap.message(3, 0, 0, puzzles = 2).contains("出謎題給好友 2 次 🧩"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("謎題"))
    }
}
