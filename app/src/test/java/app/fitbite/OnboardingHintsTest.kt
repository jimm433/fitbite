package app.fitbite

import app.fitbite.core.model.GoalType
import app.fitbite.feature.onboarding.OnboardingUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Year

class OnboardingHintsTest {
    private val filled = OnboardingUiState(birthYear = "1996", heightCm = "162", weightKg = "60")

    @Test fun explainsWhatToFix() {
        assertNull(filled.problem)
        assertEquals("出生年請填西元年，民國 85 年是 1996", filled.copy(birthYear = "85").problem)
        assertTrue(filled.copy(birthYear = "1896").problem!!.startsWith("出生年"))
        assertTrue(filled.copy(heightCm = "1620").problem!!.startsWith("身高"))
        assertTrue(filled.copy(weightKg = "20").problem!!.startsWith("體重"))
        // 才打到一半，不要說錯。
        assertEquals(OnboardingUiState().problem, filled.copy(birthYear = "19").problem)
    }

    @Test fun lightOrMinorIsNotEncouragedToLose() {
        assertFalse(filled.alreadyLight)
        assertTrue(filled.copy(weightKg = "45").alreadyLight)
        assertFalse(filled.copy(weightKg = "45", goalType = GoalType.MAINTAIN).alreadyLight)
        val teen = filled.copy(birthYear = "${Year.now().value - 15}")
        assertTrue(teen.isMinor && teen.toSettings()!!.weightGoalRestricted)
    }
}
