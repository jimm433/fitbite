package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatHungryMealTest {
    private val t = 20000L

    @Test fun recommendWhenHungry() {
        val f = FriendStatus("a", "A", "KAKA", 1, 1, t, null, mood = "HUNGRY", moodDay = t)
        assertTrue("我今天吃了「雞肉飯」，推薦給你 😋" in ChatQuickLines.forFriend(f, t, 15, myMeals = listOf("雞肉飯")))
        assertFalse(ChatQuickLines.forFriend(f.copy(mood = "OK"), t, 15, myMeals = listOf("雞肉飯")).any { it.contains("推薦給你") })
    }
}
