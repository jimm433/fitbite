package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestionNotifyTest {
    private val t = 20000L

    @Test fun rules() {
        assertTrue(DailyQuestion.shouldNotify(20, t, null, iAnswered = false, friendsAnswered = 1))
        assertFalse(DailyQuestion.shouldNotify(19, t, null, false, 1))
        assertFalse(DailyQuestion.shouldNotify(20, t, t, false, 1))
        assertFalse(DailyQuestion.shouldNotify(21, t, null, true, 2))
        assertFalse(DailyQuestion.shouldNotify(21, t, null, false, 0))
    }

    @Test fun notice() {
        assertEquals("2 位好友回答了「${DailyQuestion.questionOf(t)}」，你也來分享吧 💭", DailyQuestion.notice(2, t))
        assertEquals(FriendNotifyKind.FRIEND_NEWS, FriendNotifyKind.of(4128))
    }
}

class SameAnswerNoticeTest {
    @org.junit.Test fun notice() {
        org.junit.Assert.assertNull(DailyQuestion.sameNotice(emptyList(), "麵"))
        org.junit.Assert.assertEquals("你和 小美 今天的回答一樣：「麵」💭", DailyQuestion.sameNotice(listOf("小美"), "麵"))
        org.junit.Assert.assertEquals("有 2 位好友今天的回答跟你一樣：「麵」💭", DailyQuestion.sameNotice(listOf("A", "B"), "麵"))
        org.junit.Assert.assertEquals(FriendNotifyKind.FRIEND_NEWS, FriendNotifyKind.of(4129))
    }
}

class SameAnswerWidgetTest {
    @org.junit.Test fun mark() {
        org.junit.Assert.assertEquals(" 💭", DailyQuestion.widgetMark("麵 ", "麵"))
        org.junit.Assert.assertEquals("", DailyQuestion.widgetMark("飯", "麵"))
        org.junit.Assert.assertEquals("", DailyQuestion.widgetMark("麵", null))
    }
}
