package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoriesSameAnswerTest {
    private val f = FriendStatus("f", "小美", "KAKA", 1, 1, null, null)

    @Test fun line() {
        assertTrue("💭 每日一問回答一樣過 2 次" in FriendMemories.lines(f, 100, emptySet(), sameAnswers = 2))
        assertFalse(FriendMemories.lines(f, 100, emptySet()).any { it.startsWith("💭") })
    }
}
