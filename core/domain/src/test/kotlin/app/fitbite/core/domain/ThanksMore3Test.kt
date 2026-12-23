package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ThanksMore3Test {
    @Test fun moreThanks() {
        assertEquals("好呀，一起好好吃 🍽️", ChatQuickLines.thanksLine(listOf(FriendInteraction.LUNCH)))
        assertEquals("好呀，一起好好吃 🍽️", ChatQuickLines.thanksLine(listOf(FriendInteraction.DINNER)))
        assertEquals("收到，馬上去喝杯水 💧", ChatQuickLines.thanksLine(listOf(FriendInteraction.WATER)))
        assertEquals("收到，現在就去記錄 ✍️", ChatQuickLines.thanksLine(listOf(FriendInteraction.POKE)))
    }
}
