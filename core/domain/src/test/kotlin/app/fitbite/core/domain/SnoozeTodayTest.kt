package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SnoozeTodayTest {
    @Test fun onlyThatDay() {
        assertTrue(FriendNotifyKind.isSnoozed(100L, 100L))
        assertFalse(FriendNotifyKind.isSnoozed(99L, 100L))
        assertFalse(FriendNotifyKind.isSnoozed(null, 100L))
    }
}
