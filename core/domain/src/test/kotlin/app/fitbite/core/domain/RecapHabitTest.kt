package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecapHabitTest {
    @Test fun showsFromTwo() {
        assertTrue(WeeklyRecap.message(3, 0, 0, habitInvites = 4).contains("揪好友一起做好習慣 4 次 🌱"))
        assertFalse(WeeklyRecap.message(3, 0, 0, habitInvites = 1).contains("好習慣"))
        assertTrue(FriendInteraction.SUNSHINE in WeeklyRecap.HABIT_TYPES)
    }
}

class RecapHabitTogetherTest {
    @Test fun showsTogetherDays() {
        assertTrue(WeeklyRecap.message(3, 0, 0, habitTogetherDays = 2).contains("有 2 天跟好友互相揪了同一種好習慣"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("互相揪"))
    }
}
