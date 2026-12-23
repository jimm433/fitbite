package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeeklyTeamDaysTest {
    @Test fun mentionsTeamDays() {
        assertTrue(WeeklyRecap.message(5, 0, 0, teamDoneDays = 3).contains("挑戰全員到齊 3 天 🙌"))
        assertFalse(WeeklyRecap.message(5, 0, 0).contains("挑戰全員到齊"))
    }
}
