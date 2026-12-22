package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TiredGoodnightTest {
    private val today = 100L
    private fun friend(mood: Mood?) = FriendStatus("a", "阿明", "KAKA", 1, 0, null, null, mood = mood?.name, moodDay = today)

    @Test fun tiredFriendGetsGoodnightFromSeven() {
        assertTrue(FriendInteraction.GOODNIGHT in FriendInteraction.suggestedFor(friend(Mood.TIRED), today, 19))
        assertFalse(FriendInteraction.GOODNIGHT in FriendInteraction.suggestedFor(friend(Mood.TIRED), today, 17))
    }

    @Test fun othersStillWaitUntilNine() {
        assertFalse(FriendInteraction.GOODNIGHT in FriendInteraction.suggestedFor(friend(Mood.GREAT), today, 19))
        assertTrue(FriendInteraction.GOODNIGHT in FriendInteraction.suggestedFor(friend(null), today, 21))
    }
}
