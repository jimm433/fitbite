package app.fitbite.core.domain

import app.fitbite.core.model.MealType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.LocalTime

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

    @Test fun customTimesAreUsed() {
        val times = mapOf(
            MealType.BREAKFAST to LocalTime.of(7, 0),
            MealType.LUNCH to LocalTime.of(11, 45),
            MealType.DINNER to LocalTime.of(19, 15),
        )
        assertEquals(at(11, 45) to MealType.LUNCH, ReminderSchedule.next(at(7, 0), times))
        assertEquals(LocalDateTime.of(2026, 12, 21, 7, 0) to MealType.BREAKFAST, ReminderSchedule.next(at(20, 0), times))
    }

    @Test fun missingMealFallsBackToDefault() {
        val times = mapOf(MealType.LUNCH to LocalTime.of(13, 0))
        assertEquals(at(13, 0) to MealType.LUNCH, ReminderSchedule.next(at(9, 0), times))
    }
}
