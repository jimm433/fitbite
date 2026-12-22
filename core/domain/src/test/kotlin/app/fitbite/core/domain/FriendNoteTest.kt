package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FriendNoteTest {
    @Test fun cleansSpacesAndBlank() {
        assertEquals("不吃辣 喜歡珍奶", FriendNote.clean("  不吃辣 \n 喜歡珍奶 "))
        assertNull(FriendNote.clean("   "))
        assertNull(FriendNote.clean(null))
    }

    @Test fun limitsLength() {
        assertEquals(FriendNote.MAX, FriendNote.clean("a".repeat(100))!!.length)
    }

    @Test fun lineForMemories() {
        assertEquals("📝 備註：不吃辣", FriendNote.line("不吃辣"))
        assertNull(FriendNote.line(""))
    }
}
