package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ThanksMore2Test {
    @Test fun moreThanks() {
        assertEquals("謝謝你的生日祝福 🎂", ChatQuickLines.thanksLine(listOf(FriendInteraction.HUG, FriendInteraction.BIRTHDAY)))
        assertEquals("謝謝推薦，下次吃吃看 😋", ChatQuickLines.thanksLine(listOf(FriendInteraction.RECOMMEND)))
        assertEquals("謝謝你的點心，夥伴好開心 🍪", ChatQuickLines.thanksLine(listOf(FriendInteraction.SNACK)))
    }
}
