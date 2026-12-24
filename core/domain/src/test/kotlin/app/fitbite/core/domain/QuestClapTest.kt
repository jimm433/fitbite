package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestClapTest {
    private val today = 20000L
    private val done = FriendStatus("a", "A", "KAKA", 1, 1, today, null, questsDay = today)

    @Test fun clap() {
        assertTrue(FriendInteraction.QUEST_CLAP in FriendInteraction.suggestedFor(done, today))
        assertFalse(FriendInteraction.QUEST_CLAP in FriendInteraction.suggestedFor(done.copy(questsDay = null), today))
        assertEquals("謝謝你的拍拍手，明天也一起完成 👏", ChatQuickLines.thanksLine(listOf(FriendInteraction.QUEST_CLAP)))
    }
}
