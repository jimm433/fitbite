package app.fitbite.core.domain

import app.fitbite.core.model.MealType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MealStampsTest {
    @Test
    fun allThree() {
        assertTrue(MealStamps.line(MealStamps.MAIN + MealType.SNACK, true).startsWith("三餐都記錄了"))
    }

    @Test
    fun missingListed() {
        assertEquals("還差午餐、晚餐，記得好好吃", MealStamps.line(listOf(MealType.BREAKFAST), true))
    }

    @Test
    fun pastDayCounts() {
        assertEquals("這天記錄了 1 餐", MealStamps.line(listOf(MealType.DINNER, MealType.SNACK), false))
    }

    @Test
    fun nothingYet() {
        assertEquals("今天還沒記錄，從下一餐開始就好", MealStamps.line(emptyList(), true))
    }
}
