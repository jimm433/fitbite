package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LuckMemoryTest {
    @Test fun needsTwo() {
        assertNull(FriendMemories.goodLucksReceived(listOf(FriendInteraction.GOOD_LUCK)))
        assertEquals("📨 對方最近祝你順利 3 次 🍀", FriendMemories.goodLucksReceived(List(3) { FriendInteraction.GOOD_LUCK }))
    }
}
