package app.fitbite.core.domain

import org.junit.Assert.assertTrue
import org.junit.Test

class InteractionMilestoneFeedTest {
    private val f = FriendStatus("a", "阿明", "KAKA", 1, 0, null, null)

    @Test
    fun highlightsOnMilestoneDaysOnly() {
        assertTrue(FriendFeed.today(listOf(f), 100L, interactionStreaks = mapOf("a" to 7)).any { it.text == "你們連續互動 7 天了 ✨" && it.highlight })
        assertTrue(FriendFeed.today(listOf(f), 100L, interactionStreaks = mapOf("a" to 8)).none { it.text.contains("連續互動") })
        assertTrue(FriendFeed.today(listOf(f), 100L, interactionStreaks = mapOf("a" to 3)).none { it.text.contains("連續互動") })
    }
}
