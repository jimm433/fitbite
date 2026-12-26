package app.fitbite.core.domain

import app.fitbite.core.model.Mascot
import app.fitbite.core.model.MascotAction
import app.fitbite.core.model.MealType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PetFriendTest {
    private val threeMeals = setOf(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER)

    private fun pet(
        mascot: Mascot = Mascot.KAKA,
        loggedDays: Int = 0,
        petDays: Int = 0,
        meals: Set<MealType> = emptySet(),
        water: Int = 0,
        hour: Int = 15,
    ) = PetFriend.of(mascot, loggedDays, petDays, false, meals, water, 2000, hour)

    @Test fun newUserAlreadyHasAPetFriend() {
        val p = pet(hour = 8)
        assertEquals(1, p.level)
        assertEquals("剛認識", p.bondStage)
        assertEquals(MascotAction.WAVE, p.action)
        assertTrue(p.line.startsWith("早安"))
    }

    @Test fun followsTheChosenMascotAndProgress() {
        val p = pet(mascot = Mascot.SHIBA, loggedDays = 7, petDays = 10)
        assertEquals(3, p.level)
        assertEquals("好朋友", p.bondStage)
        assertEquals(MascotAction.MEAL, p.action)
        assertTrue(p.line.startsWith("小柴"))
    }

    @Test fun actionFollowsWhatIsMissing() {
        assertEquals(MascotAction.WATER, pet(meals = threeMeals).action)
        assertEquals(MascotAction.CHEER, pet(meals = threeMeals, water = 2000).action)
    }

    @Test fun sleepsLateAtNightEvenWhenMealsAreMissing() {
        val p = pet(hour = 23)
        assertEquals(MascotAction.SLEEP, p.action)
        assertTrue(p.line.contains("早點休息"))
    }
}
