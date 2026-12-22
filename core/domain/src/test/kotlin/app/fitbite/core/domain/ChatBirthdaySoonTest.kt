package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatBirthdaySoonTest {
    private val today = LocalDate.of(2026, 12, 22).toEpochDay()
    private fun friend(b: String) = FriendStatus("a", "阿明", "KAKA", 1, 0, null, null, birthday = b)
    private val line = "生日快到了，先祝你生日快樂 🎁"

    @Test fun soonBirthdayAddsLine() {
        assertTrue(line in ChatQuickLines.forFriend(friend("12-24"), today, 15))
    }

    @Test fun todayOrFarHasNoSoonLine() {
        assertFalse(line in ChatQuickLines.forFriend(friend("12-22"), today, 15))
        assertFalse(line in ChatQuickLines.forFriend(friend("12-31"), today, 15))
    }
}
