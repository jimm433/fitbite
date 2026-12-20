package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FriendNicknameTest {
    @Test
    fun cleansSpacesAndLength() {
        assertEquals("小 明", FriendNickname.clean("  小   明 "))
        assertEquals(20, FriendNickname.clean("a".repeat(30))!!.length)
        assertNull(FriendNickname.clean("   "))
        assertNull(FriendNickname.clean(null))
    }

    @Test
    fun fallsBackToName() {
        assertEquals("阿明", FriendNickname.display("阿明", null))
        assertEquals("阿明", FriendNickname.display("阿明", " "))
        assertEquals("室友", FriendNickname.display("阿明", "室友"))
    }
}
