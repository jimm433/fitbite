package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneDownBadgeTest {
    private fun badge(n: Int) = Achievements.evaluate(
        Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, phoneDownsSent = n),
    ).first { it.id == "phone_down_5" }

    @Test fun unlocksAtFive() {
        assertFalse(badge(4).unlocked)
        assertTrue(badge(5).unlocked)
    }
}

class PhoneDownLineTest {
    @Test fun line() {
        org.junit.Assert.assertEquals("📵 今天有 1 位好友揪你早點放下手機休息", CareHint.phoneDownLine(1))
        org.junit.Assert.assertNull(CareHint.phoneDownLine(0))
    }
}
