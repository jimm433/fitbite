package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SummaryKindsTest {
    @Test fun kinds() {
        val five = listOf(FriendInteraction.CHEER, FriendInteraction.WATER, FriendInteraction.HUG, FriendInteraction.VEGGIE, FriendInteraction.BRUNCH)
            .associateWith { 1 } + (FriendInteraction.THANKS to 3)
        assertTrue(SocialSummary.line(5, 0, five)!!.endsWith("已經用過 5 種互動"))
        assertFalse(SocialSummary.line(4, 0, five - FriendInteraction.HUG)!!.contains("種互動"))
    }
}
