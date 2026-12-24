package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecapClapsTest {
    @Test fun claps() {
        assertTrue(WeeklyRecap.message(3, 0, 0, claps = 4).contains("幫好友拍拍手 4 次 👏"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("拍拍手"))
    }
}
