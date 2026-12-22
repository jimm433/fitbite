package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeeklyRecapGroupTest {
    @Test fun mentions_group_all_days() {
        assertTrue(WeeklyRecap.message(5, 0, 0, groupAllDays = 2).contains("好友分組全員到齊 2 天"))
        assertFalse(WeeklyRecap.message(5, 0, 0).contains("全員到齊"))
    }
}
