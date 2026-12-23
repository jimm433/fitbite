package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ThanksMoreTest {
    @Test fun moreThanks() {
        assertEquals("收到！我去好好吃一餐 🍙", ChatQuickLines.thanksLine(listOf(FriendInteraction.EAT_WELL)))
        assertEquals("有你一起開心，心情更好了 😄", ChatQuickLines.thanksLine(listOf(FriendInteraction.HAPPY_TOO)))
        assertEquals("收到，早餐會好好吃 ☀️", ChatQuickLines.thanksLine(listOf(FriendInteraction.MORNING)))
        assertEquals("謝謝你，你也早點休息，晚安 🌙", ChatQuickLines.thanksLine(listOf(FriendInteraction.GOODNIGHT)))
        assertEquals("謝謝你的抱抱，好多了 🤗", ChatQuickLines.thanksLine(listOf(FriendInteraction.EAT_WELL, FriendInteraction.HUG)))
    }
}
