package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BirthdayEveTest {
    @Test fun notice() {
        assertNull(Birthday.eveNotice(emptyList()))
        assertEquals("明天是 阿明、小美 的生日 🎂 可以先想想要說什麼祝福", Birthday.eveNotice(listOf("阿明", "小美")))
    }

    @Test fun days_until_tomorrow() {
        val today = java.time.LocalDate.of(2026, 12, 22).toEpochDay()
        assertEquals(1, Birthday.daysUntil("12-23", today))
    }
}
