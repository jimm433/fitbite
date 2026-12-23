package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ThanksMore4Test {
    @Test fun moreThanks() {
        assertEquals("紀念日快樂！謝謝你一直陪著我 🎉", ChatQuickLines.thanksLine(listOf(FriendInteraction.HUG, FriendInteraction.ANNIVERSARY)))
        assertEquals("早安 ☀️ 今天也一起加油", ChatQuickLines.thanksLine(listOf(FriendInteraction.GOOD_MORNING)))
        assertEquals("乾杯 🥤 明天也一起喝夠水", ChatQuickLines.thanksLine(listOf(FriendInteraction.WATER_CHEERS)))
        assertEquals("真的好有默契 😆", ChatQuickLines.thanksLine(listOf(FriendInteraction.SAME_MEAL)))
    }
}
