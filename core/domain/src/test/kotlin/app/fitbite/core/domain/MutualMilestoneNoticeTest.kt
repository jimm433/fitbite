package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MutualMilestoneNoticeTest {
    @Test fun notice() {
        assertEquals("你和阿明連續互相關心 7 天了 💞 跟對方擊個掌吧", MutualCare.milestoneNotice(listOf("阿明" to 7)))
        assertEquals("阿明 7 天、小美 14 天，你們連續互相關心好久了 💞", MutualCare.milestoneNotice(listOf("阿明" to 7, "小美" to 14)))
        assertNull(MutualCare.milestoneNotice(emptyList()))
        assertEquals(FriendNotifyKind.FRIEND_NEWS, FriendNotifyKind.of(4131))
    }
}
