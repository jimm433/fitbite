package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherTalkBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(weatherTalksSent = 5)).first { it.id == "weather_talk_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(weatherTalksReceived = 2)).first { it.id == "weather_talk_recv_5" }.current)
        assertEquals("⛅ 今天有 2 位好友跟你聊喜歡的天氣", CareHint.weatherTalkLine(2))
        assertNull(CareHint.weatherTalkLine(0))
        assertEquals("📨 對方最近跟你聊天氣 2 次 ⛅", FriendMemories.weatherTalksReceived(listOf(FriendInteraction.WEATHER_TALK, FriendInteraction.WEATHER_TALK)))
        assertNull(FriendMemories.weatherTalksReceived(listOf(FriendInteraction.WEATHER_TALK)))
    }
}
