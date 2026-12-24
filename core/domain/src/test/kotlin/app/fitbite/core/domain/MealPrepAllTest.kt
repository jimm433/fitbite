package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class MealPrepAllTest {
    @Test fun sundayAfternoon() {
        val sun = LocalDate.of(2027, 3, 7).toEpochDay()
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        assertEquals(FriendInteraction.MEAL_PREP, FriendInteraction.extraGreetAllOf(16, sun))
        assertNotEquals(FriendInteraction.MEAL_PREP, FriendInteraction.extraGreetAllOf(16, sat))
        assertEquals("揪大家一起想想下週的便當 🍱（2 位）", FriendInteraction.extraGreetAllText(FriendInteraction.MEAL_PREP, 2))
    }
}
