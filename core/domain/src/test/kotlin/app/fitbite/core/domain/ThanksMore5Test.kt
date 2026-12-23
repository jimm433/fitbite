package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ThanksMore5Test {
    @Test fun moreThanks() {
        assertEquals("謝謝你記得我的生日 🎁", ChatQuickLines.thanksLine(listOf(FriendInteraction.BIRTHDAY_SOON)))
        assertEquals("也祝你聖誕快樂！", ChatQuickLines.thanksLine(listOf(FriendInteraction.CHEER, FriendInteraction.XMAS)))
        assertEquals("也祝你新年快樂！", ChatQuickLines.thanksLine(listOf(FriendInteraction.NEW_YEAR)))
        assertEquals("也謝謝你這一年的陪伴 🙏", ChatQuickLines.thanksLine(listOf(FriendInteraction.YEAR_THANKS)))
        assertEquals("也謝謝你這週的陪伴 💛", ChatQuickLines.thanksLine(listOf(FriendInteraction.WEEK_THANKS)))
        assertEquals("好久不見！最近都好嗎 😊", ChatQuickLines.thanksLine(listOf(FriendInteraction.HELLO)))
    }
}
