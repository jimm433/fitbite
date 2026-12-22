package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WaterCheersTest {
    private val today = 100L
    private val friend = FriendStatus("a", "阿明", "KAKA", 1, 0, null, waterDoneDay = today)

    @Test
    fun feedHighlightsWhenBothDrankEnough() {
        val both = FriendFeed.today(listOf(friend), today, myWaterDone = true)
        assertTrue(both.any { it.text.contains("你們今天都喝夠水了") && it.highlight })
        val onlyFriend = FriendFeed.today(listOf(friend), today, myWaterDone = false)
        assertFalse(onlyFriend.any { it.text.contains("你們今天都喝夠水了") })
        assertTrue(onlyFriend.any { it.text == "喝水達標了 💧" })
    }

    @Test
    fun notSuggestedByDefault() {
        // 乾杯只由好友卡在兩人都達標時另外加，不在一般建議裡。
        assertFalse(FriendInteraction.WATER_CHEERS in FriendInteraction.suggestedFor(friend, today, 12))
    }
}
