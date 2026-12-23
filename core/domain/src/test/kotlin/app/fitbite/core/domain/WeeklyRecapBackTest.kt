package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeeklyRecapBackTest {
    @Test fun mentionsFriendsWhoCameBack() {
        assertTrue(WeeklyRecap.message(5, 3, 4, friendsBack = 2).contains("有 2 位好友隔了幾天又回來記錄 👋"))
    }

    @Test fun silentWhenNone() {
        assertFalse(WeeklyRecap.message(5, 3, 4).contains("回來記錄"))
    }
}
