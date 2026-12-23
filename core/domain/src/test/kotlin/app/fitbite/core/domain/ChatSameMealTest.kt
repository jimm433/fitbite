package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatSameMealTest {
    private val t = 20000L
    private val f = FriendStatus("a", "A", "KAKA", 1, 0, null, null, meals = listOf("豆漿"), mealsDay = t)

    @Test fun sameMeal() {
        assertTrue("我們今天都吃了「豆漿」耶 🍽️" in ChatQuickLines.forFriend(f, t, 12, myMeals = listOf("豆漿")))
        assertFalse(ChatQuickLines.forFriend(f, t, 12, myMeals = listOf("拉麵")).any { it.contains("我們今天都吃了") })
    }
}
