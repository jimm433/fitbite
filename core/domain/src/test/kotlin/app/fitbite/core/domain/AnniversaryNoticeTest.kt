package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AnniversaryNoticeTest {
    @Test fun title() {
        assertNull(FriendDays.noticeTitle(listOf("阿明" to 8, "小美" to null)))
        assertEquals("今天是你和 阿明 成為好友第 30 天 🎉", FriendDays.noticeTitle(listOf("阿明" to 30, "小美" to 5)))
        assertEquals("今天是你和 小美 成為好友滿 1 年 🎉", FriendDays.noticeTitle(listOf("小美" to 366)))
        assertEquals("今天是你和 阿明、小美 等人 的好友紀念日 🎉", FriendDays.noticeTitle(listOf("阿明" to 7, "小美" to 100, "阿華" to 30)))
    }
}
