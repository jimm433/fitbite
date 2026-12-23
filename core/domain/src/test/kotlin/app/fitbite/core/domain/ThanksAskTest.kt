package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ThanksAskTest {
    @Test fun askLine() {
        assertEquals("收到！我也去回答今日一問 💭", ChatQuickLines.thanksLine(listOf(FriendInteraction.ASK_ANSWER)))
        assertEquals("謝謝你的抱抱，好多了 🤗", ChatQuickLines.thanksLine(listOf(FriendInteraction.ASK_ANSWER, FriendInteraction.HUG)))
    }
}
