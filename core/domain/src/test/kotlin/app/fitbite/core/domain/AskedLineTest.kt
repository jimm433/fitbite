package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AskedLineTest {
    @Test fun line() {
        assertNull(DailyQuestion.askedLine(emptyList()))
        assertEquals("小美 想知道你的答案 💭", DailyQuestion.askedLine(listOf("小美", "小美")))
        assertEquals("小美 等 2 位好友想知道你的答案 💭", DailyQuestion.askedLine(listOf("小美", "阿明")))
    }
}
