package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecapBrunchesTest {
    @Test fun brunches() {
        assertTrue(WeeklyRecap.message(3, 0, 0, brunches = 1).contains("揪好友吃早午餐 1 次 🥞"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("早午餐"))
    }
}
