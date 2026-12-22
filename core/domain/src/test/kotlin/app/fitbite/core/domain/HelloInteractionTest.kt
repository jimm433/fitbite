package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HelloInteractionTest {
    @Test fun helloOnlyAfterAWhile() {
        assertFalse(InteractionStreak.wantsHello(100L, 103L))
        assertTrue(InteractionStreak.wantsHello(100L, 106L))
        assertFalse(InteractionStreak.wantsHello(null, 106L))
    }

    @Test fun helloIsNotADefaultSuggestion() {
        val friend = FriendStatus("a", "阿明", "KAKA", 1, 0, null, null)
        assertFalse(FriendInteraction.HELLO in FriendInteraction.suggestedFor(friend, 100L))
    }

    @Test fun helloMessageIsGentle() {
        val banned = listOf("瘦", "熱量", "少吃", "忍", "減肥", "體重")
        assertFalse(banned.any { it in FriendInteraction.HELLO.message })
    }
}
