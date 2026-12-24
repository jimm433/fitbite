package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class FoodDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun oct16() {
        assertEquals(FriendInteraction.FOOD_DAY, FriendInteraction.holidayOn(d(2027, 10, 16)))
        assertEquals("🌾 明天就是世界糧食日，記得祝福好友", FriendInteraction.holidayEveLine(d(2027, 10, 15)))
        assertEquals("今天世界糧食日，一起好好吃每一餐 🌾", ChatQuickLines.monthLine(d(2027, 10, 16)))
        assertEquals("一起珍惜每一餐 🌾", FriendInteraction.mirrorLabel(FriendInteraction.FOOD_DAY))
    }
}
