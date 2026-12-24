package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuestsTogetherNoticeTest {
    @Test fun text() {
        assertNull(DailyQuests.togetherNotice(emptyList()))
        assertEquals("你和小明今天都完成了小任務，幫對方拍拍手吧", DailyQuests.togetherNotice(listOf("小明")))
        assertEquals("你和小明、小美等 3 位好友今天都完成了小任務，幫大家拍拍手吧", DailyQuests.togetherNotice(listOf("小明", "小美", "阿華")))
    }
}
