package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Test
import org.junit.Assert.assertEquals

class BirthdayWidgetMarkTest {
    private val today = LocalDate.of(2026, 12, 22).toEpochDay()

    @Test fun todayShowsCake() { assertEquals(" 🎂", Birthday.widgetMark("12-22", today)) }
    @Test fun soonShowsGift() {
        assertEquals(" 🎁", Birthday.widgetMark("12-23", today))
        assertEquals(" 🎁", Birthday.widgetMark("12-25", today))
    }
    @Test fun laterShowsNothing() { assertEquals("", Birthday.widgetMark("12-26", today)) }
    @Test fun acrossNewYear() { assertEquals(" 🎁", Birthday.widgetMark("01-01", LocalDate.of(2026, 12, 30).toEpochDay())) }
    @Test fun missingShowsNothing() { assertEquals("", Birthday.widgetMark(null, today)) }
}
