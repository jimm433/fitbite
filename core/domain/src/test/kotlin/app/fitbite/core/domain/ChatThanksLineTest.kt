package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatThanksLineTest {
    @Test fun nothingReceived() {
        assertNull(ChatQuickLines.thanksLine(emptyList()))
        assertNull(ChatQuickLines.thanksLine(listOf(FriendInteraction.THANKS)))
    }

    @Test fun hugFirst() {
        assertEquals("謝謝你的抱抱，好多了 🤗", ChatQuickLines.thanksLine(listOf(FriendInteraction.CHEER, FriendInteraction.HUG)))
    }

    @Test fun cheerThenGeneric() {
        assertEquals("謝謝你的加油，我會努力的 💪", ChatQuickLines.thanksLine(listOf(FriendInteraction.WATER, FriendInteraction.CHALLENGE_CHEER)))
        assertEquals("謝謝你帶夥伴來玩 🐾 下次換我去找你", ChatQuickLines.thanksLine(listOf(FriendInteraction.VISIT)))
    }

    @Test fun inQuickLines() {
        val lines = ChatQuickLines.forFriend(null, 20000, 12, receivedToday = listOf(FriendInteraction.HUG))
        assertTrue(lines.first() == "謝謝你的抱抱，好多了 🤗")
    }

    @Test fun likes() {
        assertEquals("謝謝你的讚 😊", ChatQuickLines.thanksLine(listOf(FriendInteraction.WATER, FriendInteraction.ANSWER_LIKE)))
    }
}
