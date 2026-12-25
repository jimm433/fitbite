package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun marchTwentyThird() {
        assertEquals(FriendInteraction.WEATHER_DAY, FriendInteraction.holidayOn(d(2027, 3, 23)))
        assertEquals("一起看看天氣 🌦️", FriendInteraction.mirrorLabel(FriendInteraction.WEATHER_DAY))
        assertTrue("今天世界氣象日，你那邊天氣怎麼樣？🌦️" in ChatQuickLines.forFriend(null, d(2027, 3, 23), 12))
    }
}
