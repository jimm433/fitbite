package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ClapMemoryTest {
    @Test fun clapsReceived() {
        assertNull(FriendMemories.clapsReceived(listOf(FriendInteraction.QUEST_CLAP)))
        assertEquals("📨 對方最近幫你拍拍手 2 次 👏", FriendMemories.clapsReceived(List(2) { FriendInteraction.QUEST_CLAP }))
    }
}
