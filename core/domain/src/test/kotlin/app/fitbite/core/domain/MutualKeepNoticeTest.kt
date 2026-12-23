package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MutualKeepNoticeTest {
    @Test fun notice() {
        assertEquals("你和阿明已經連續 3 天互相關心，今天也打聲招呼吧 💞", MutualCare.keepNotice(listOf("阿明" to 3, "小美" to 2)))
        assertEquals("你和 2 位好友連續互相關心中，今天也打聲招呼吧 💞", MutualCare.keepNotice(listOf("阿明" to 3, "小美" to 5)))
        assertNull(MutualCare.keepNotice(listOf("阿明" to 2)))
    }

    @Test fun eveningOnce() {
        assertTrue(MutualCare.shouldNotifyKeep(20, 10, 9))
        assertFalse(MutualCare.shouldNotifyKeep(20, 10, 10))
        assertFalse(MutualCare.shouldNotifyKeep(18, 10, null))
    }

    @Test fun gentleKind() {
        assertEquals(FriendNotifyKind.GENTLE, FriendNotifyKind.of(4130))
    }
}
