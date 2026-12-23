package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WarmMemoryTest {
    @Test fun needsTwo() {
        assertNull(FriendMemories.warmUpsReceived(listOf(FriendInteraction.WARM_UP, FriendInteraction.HELLO)))
        assertEquals(
            "📨 對方最近提醒你穿暖 2 次 🧣",
            FriendMemories.warmUpsReceived(listOf(FriendInteraction.WARM_UP, FriendInteraction.WARM_UP)),
        )
    }
}
