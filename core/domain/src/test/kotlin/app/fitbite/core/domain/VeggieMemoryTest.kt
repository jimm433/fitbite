package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VeggieMemoryTest {
    @Test fun line() {
        assertEquals("📨 對方最近揪你多吃青菜 3 次 🥦", FriendMemories.veggiesReceived(List(3) { FriendInteraction.VEGGIE }))
        assertNull(FriendMemories.veggiesReceived(listOf(FriendInteraction.VEGGIE)))
    }
}
