package app.fitbite.core.domain

import org.junit.Assert.assertTrue
import org.junit.Test

class FeedSameMealTest {
    private val t = 20000L
    private val f = FriendStatus("a", "A", "KAKA", 1, 0, null, null, meals = listOf("雞胸沙拉", "豆漿"), mealsDay = t)

    @Test fun highlightsCommon() {
        val items = FriendFeed.today(listOf(f), t, myMeals = listOf("豆漿"))
        assertTrue(items.any { it.text == "你們今天都吃了 豆漿 🍽️" && it.highlight })
    }

    @Test fun summaryOtherwise() {
        val items = FriendFeed.today(listOf(f), t, myMeals = listOf("拉麵"))
        assertTrue(items.any { it.text == "今天吃了：雞胸沙拉、豆漿" })
    }
}
