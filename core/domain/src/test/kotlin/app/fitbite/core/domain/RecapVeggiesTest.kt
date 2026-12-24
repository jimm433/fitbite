package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecapVeggiesTest {
    @Test fun veggies() {
        assertTrue(WeeklyRecap.message(3, 0, 0, veggies = 2).contains("揪好友多吃青菜 2 次 🥦"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("青菜"))
    }
}
