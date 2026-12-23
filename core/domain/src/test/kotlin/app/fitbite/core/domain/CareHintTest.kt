package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CareHintTest {
    @Test fun line() {
        val t = FriendStatus("t", "T", "KAKA", 1, 1, null, null, mood = Mood.TIRED.name, moodDay = 10)
        val p = FriendStatus("p", "P", "KAKA", 1, 1, null, null, paused = true, mood = Mood.TIRED.name, moodDay = 10)
        val g = FriendStatus("g", "G", "KAKA", 1, 1, null, null, mood = Mood.GREAT.name, moodDay = 10)
        assertEquals("今天有 1 位好友說累了或有壓力，送個抱抱吧 🤗", CareHint.line(listOf(t, p, g), 10))
        assertNull(CareHint.line(listOf(g), 10))
        assertEquals(listOf("t"), CareHint.uids(listOf(t, p, g), 10))
    }

    @Test fun notifyRules() {
        org.junit.Assert.assertTrue(CareHint.shouldNotify(20, 10, 9))
        org.junit.Assert.assertFalse(CareHint.shouldNotify(20, 10, 10))
        org.junit.Assert.assertFalse(CareHint.shouldNotify(15, 10, null))
        assertEquals("小美 今天說累了，送個抱抱吧 🤗", CareHint.notice(listOf("小美")))
        assertEquals("今天有 2 位好友說累了，送個抱抱吧 🤗", CareHint.notice(listOf("A", "B")))
        assertNull(CareHint.notice(emptyList()))
    }
}

class CareHintReceivedTest {
    @org.junit.Test fun receivedLine() {
        org.junit.Assert.assertNull(CareHint.receivedLine(0, Mood.TIRED))
        org.junit.Assert.assertEquals("🤗 今天收到 2 個抱抱", CareHint.receivedLine(2, Mood.GREAT))
        org.junit.Assert.assertEquals("🤗 今天收到 1 個抱抱，辛苦了，早點休息", CareHint.receivedLine(1, Mood.STRESSED))
    }
}

class CareHintWidgetTest {
    @org.junit.Test fun widgetMark() {
        val t = 20000L
        val tired = FriendStatus("t", "T", "KAKA", 1, 0, null, null, mood = "STRESSED", moodDay = t)
        val ok = FriendStatus("o", "O", "KAKA", 1, 0, null, null, mood = "GREAT", moodDay = t)
        org.junit.Assert.assertEquals(" 🤗", CareHint.widgetMark(tired, t, hugged = false))
        org.junit.Assert.assertEquals("", CareHint.widgetMark(tired, t, hugged = true))
        org.junit.Assert.assertEquals("", CareHint.widgetMark(ok, t, hugged = false))
        org.junit.Assert.assertEquals("", CareHint.widgetMark(tired, t + 1, hugged = false))
    }
}

class CareHintLikesTest {
    @org.junit.Test fun likesLine() {
        org.junit.Assert.assertNull(CareHint.likesLine(0))
        org.junit.Assert.assertEquals("👍 今天你的分享收到 3 個讚", CareHint.likesLine(3))
    }
}
