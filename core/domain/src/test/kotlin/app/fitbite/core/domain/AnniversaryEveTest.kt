package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AnniversaryEveTest {
    @Test fun tomorrow_milestone() {
        assertEquals("明天是你和 阿明 成為好友第 100 天 🎉", FriendDays.eveTitle(listOf("阿明" to 100, "小美" to 42)))
        assertEquals("明天是你和 小美 成為好友滿 1 年 🎉", FriendDays.eveTitle(listOf("小美" to 366)))
    }

    @Test fun nothing_tomorrow() {
        assertNull(FriendDays.eveTitle(listOf("阿明" to 99)))
    }
}
