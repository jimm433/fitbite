package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeeklyRecapFriendsTest {
    @Test fun mentionsFriendsCaredFromTwo() {
        assertTrue("一共關心了 3 位好友 🤝" in WeeklyRecap.message(4, 0, 0, friendsCared = 3))
        assertFalse("位好友" in WeeklyRecap.message(4, 0, 0, friendsCared = 1))
    }
}
