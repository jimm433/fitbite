package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BirthdaySoonWishTest {
    private val today = LocalDate.of(2026, 12, 22).toEpochDay()
    private fun friend(birthday: String?) = FriendStatus("a", "阿明", "KAKA", 1, 0, null, null, birthday = birthday)

    @Test fun showsOneToThreeDaysBefore() {
        assertTrue(FriendInteraction.BIRTHDAY_SOON in FriendInteraction.suggestedFor(friend("12-23"), today))
        assertTrue(FriendInteraction.BIRTHDAY_SOON in FriendInteraction.suggestedFor(friend("12-25"), today))
    }

    @Test fun notOnTheDayOrFarAway() {
        assertFalse(FriendInteraction.BIRTHDAY_SOON in FriendInteraction.suggestedFor(friend("12-22"), today))
        assertFalse(FriendInteraction.BIRTHDAY_SOON in FriendInteraction.suggestedFor(friend("12-30"), today))
        assertFalse(FriendInteraction.BIRTHDAY_SOON in FriendInteraction.suggestedFor(friend(null), today))
    }
}
