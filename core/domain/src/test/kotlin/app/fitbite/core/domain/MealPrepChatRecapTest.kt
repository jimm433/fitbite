package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MealPrepChatRecapTest {
    @Test fun chatAndRecap() {
        val sun = LocalDate.of(2027, 3, 7).toEpochDay()
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        assertTrue("下週想帶什麼便當？一起想想 🍱" in ChatQuickLines.forFriend(null, sun, 16))
        assertFalse("下週想帶什麼便當？一起想想 🍱" in ChatQuickLines.forFriend(null, sat, 16))
        assertTrue(WeeklyRecap.message(3, 0, 0, mealPreps = 2).contains("揪好友準備下週便當 2 次 🍱"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("便當"))
    }
}
