package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoodThingChatTest {
    @Test fun onlyGoodThing() {
        assertTrue(FriendFeed.opensChat(FriendInteraction.GOOD_THING))
        assertTrue(FriendFeed.opensChat(FriendInteraction.HELLO))
        assertFalse(FriendFeed.opensChat(FriendInteraction.HUG))
    }
}
