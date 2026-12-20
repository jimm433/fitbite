package app.fitbite.core.domain

import app.fitbite.core.model.MealType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class ReminderScheduleTest {
    private fun at(h: Int, m: Int) = LocalDateTime.of(2026, 12, 20, h, m)

    @Test fun earlyMorningGetsBreakfast() {
        assertEquals(at(8, 30) to MealType.BREAKFAST, ReminderSchedule.next(at(6, 0)))
    }

    @Test fun exactlyAtSlotMovesToNext() {
        assertEquals(at(12, 30) to MealType.LUNCH, ReminderSchedule.next(at(8, 30)))
    }

    @Test fun afternoonGetsDinner() {
        assertEquals(at(18, 30) to MealType.DINNER, ReminderSchedule.next(at(15, 0)))
    }

    @Test fun nightRollsToTomorrow() {
        assertEquals(LocalDateTime.of(2026, 12, 21, 8, 30) to MealType.BREAKFAST, ReminderSchedule.next(at(21, 0)))
    }
}
