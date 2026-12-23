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
