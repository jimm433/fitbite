package app.fitbite.core.domain

import app.fitbite.core.model.ActivityLevel
import app.fitbite.core.model.GoalType
import app.fitbite.core.model.ProfileSettings
import app.fitbite.core.model.Sex
import org.junit.Assert.assertEquals
import org.junit.Test

class ProfileSettingsTest {

    private val settings = ProfileSettings(
        sex = Sex.FEMALE,
        birthYear = 1996,
        heightCm = 160.0,
        weightKg = 60.0,
        activityLevel = ActivityLevel.LIGHT,
        goalType = GoalType.LOSE,
        weightGoalRestricted = false,
    )

    @Test
    fun ageIsDerivedFromBirthYear() {
        assertEquals(30, settings.toUserProfile(currentYear = 2026).ageYears)
    }

    @Test
    fun restrictedProfileAlwaysMaintains() {
        val restricted = settings.copy(weightGoalRestricted = true)
        assertEquals(GoalType.MAINTAIN, restricted.toUserProfile(2026).goalType)
        val target = NutritionCalculator.dailyKcalTarget(restricted.toUserProfile(2026))
        assertEquals(NutritionCalculator.tdee(restricted.toUserProfile(2026)), target.toDouble(), 1.0)
    }
}
