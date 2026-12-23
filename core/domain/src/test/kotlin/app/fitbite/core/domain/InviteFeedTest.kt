package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InviteFeedTest {
    private val today = 1L + 7 * 3000
    private val a = FriendStatus("a", "A", "KAKA", 1, 1, today, null)

    @Test fun showsInviteLine() {
        val items = FriendFeed.today(listOf(a), today, invitesToAnswer = mapOf("a" to FriendInteraction.LUNCH))
        assertTrue(items.any { it.text == "揪你中午一起吃 🥗 回一聲吧" })
        assertFalse(FriendFeed.today(listOf(a), today).any { it.text.contains("回一聲吧") })
    }

    @Test fun nonInvite_isNull() {
        assertNull(FriendFeed.inviteLine(FriendInteraction.HUG))
    }
}

class GreetFeedTest {
    @Test fun greetingsHaveLines() {
        org.junit.Assert.assertEquals("跟你說早安 ☀️ 也回一聲早安吧", FriendFeed.inviteLine(FriendInteraction.GOOD_MORNING))
        org.junit.Assert.assertEquals("跟你說晚安 🌙 也回一聲晚安吧", FriendFeed.inviteLine(FriendInteraction.GOODNIGHT))
    }
}
