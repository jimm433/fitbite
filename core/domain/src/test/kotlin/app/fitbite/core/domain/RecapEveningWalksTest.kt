package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecapEveningWalksTest {
    @Test fun walks() {
        assertTrue(WeeklyRecap.message(3, 0, 0, eveningWalks = 2).contains("揪好友飯後散步 2 次 🌙"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("飯後散步"))
    }
}
