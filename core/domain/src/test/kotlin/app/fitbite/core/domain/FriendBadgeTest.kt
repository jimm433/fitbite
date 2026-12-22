package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FriendBadgeTest {
    private val f = FriendStatus("a", "阿明", "KAKA", 1, 0, null, null, badge = "一週不間斷", badgeDay = 5L)

    @Test
    fun badgeOnlyOnThatDay() {
        assertEquals("一週不間斷", f.badgeOn(5L))
        assertNull(f.badgeOn(6L))
        assertNull(f.copy(paused = true).badgeOn(5L))
    }

    @Test
    fun suggestsCheerAndShowsInFeed() {
        assertTrue(FriendInteraction.BADGE_CHEER in FriendInteraction.suggestedFor(f, 5L))
        assertFalse(FriendInteraction.BADGE_CHEER in FriendInteraction.suggestedFor(f, 6L))
        assertTrue(FriendFeed.today(listOf(f), 5L).any { it.text.contains("一週不間斷") })
    }
}
