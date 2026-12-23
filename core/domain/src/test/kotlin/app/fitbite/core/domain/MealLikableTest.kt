package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class MealLikableTest {
    @Test fun likable() {
        val t = 20000L
        val a = FriendStatus("a", "A", "KAKA", 1, 0, null, null, meals = listOf("沙拉"), mealsDay = t)
        val b = FriendStatus("b", "B", "KAKA", 1, 0, null, null, meals = listOf("麵"), mealsDay = t)
        val c = FriendStatus("c", "C", "KAKA", 1, 0, null, null, meals = listOf("飯"), mealsDay = t - 1)
        assertEquals(listOf("a"), MealShare.likable(listOf(a, b, c), t) { it == "b" })
    }
}
