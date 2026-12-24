package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MealPrepTest {
    @Test fun sundayAfternoon() {
        val sun = LocalDate.of(2027, 3, 7).toEpochDay()
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sun, null)
        assertTrue(FriendInteraction.MEAL_PREP in FriendInteraction.suggestedFor(f, sun, 16))
        assertFalse(FriendInteraction.MEAL_PREP in FriendInteraction.suggestedFor(f, sat, 16))
        assertFalse(FriendInteraction.MEAL_PREP in FriendInteraction.suggestedFor(f, sun, 12))
        assertEquals("好，一起準備下週的便當 🍱", FriendInteraction.mirrorLabel(FriendInteraction.MEAL_PREP))
        assertEquals("揪你一起準備下週的便當 🍱 回一聲吧", FriendFeed.inviteLine(FriendInteraction.MEAL_PREP))
    }
}
