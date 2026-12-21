package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FriendFeedTest {
    private val today = 20_000L

    @Test
    fun buildsItemsAndPutsMilestonesFirst() {
        val a = FriendStatus("a", "阿明", "KAKA", 1, 3, today, today)
        val b = FriendStatus("b", "小美", "CAT", 1, 30, today, null, mood = "GREAT", moodDay = today, meals = listOf("沙拉"), mealsDay = today)
        val c = FriendStatus("c", "阿華", "KAKA", 1, 30, today, today, paused = true)
        val feed = FriendFeed.today(listOf(a, b, c), today)
        assertEquals("連續記錄 30 天了 🎉", feed.first().text)
        assertTrue(feed.none { it.uid == "c" })
        assertEquals(setOf("今天有記錄 ✓", "喝水達標了 💧"), feed.filter { it.uid == "a" }.map { it.text }.toSet())
        assertTrue(feed.any { it.uid == "b" && it.text == "今天吃了：沙拉" })
    }
}

class FriendFeedExtrasTest {
    private val today = 20_000L

    @org.junit.Test
    fun includesAnswerAndAnniversary() {
        val a = FriendStatus("a", "阿明", "KAKA", 1, 0, null, null, friendSinceDay = today - 29, answer = "牛肉麵", answerDay = today)
        val feed = FriendFeed.today(listOf(a), today)
        org.junit.Assert.assertEquals("🎉 今天是你們成為好友第 30 天！", feed.first().text)
        org.junit.Assert.assertTrue(feed.first().highlight)
        org.junit.Assert.assertTrue(feed.any { it.text == "回答今日一問：牛肉麵" })
        val plain = a.copy(friendSinceDay = today - 10, answerDay = today - 1)
        org.junit.Assert.assertTrue(FriendFeed.today(listOf(plain), today).isEmpty())
    }

    @org.junit.Test
    fun greetsNewFriendOnFirstDay() {
        val today = 20_000L
        val f = FriendStatus("n", "新朋友", "KAKA", 1, 0, null, null, friendSinceDay = today)
        val items = FriendFeed.today(listOf(f), today)
        org.junit.Assert.assertTrue(items.first().highlight)
        org.junit.Assert.assertTrue(items.first().text.startsWith("今天成為好友"))
        org.junit.Assert.assertTrue(FriendFeed.today(listOf(f.copy(friendSinceDay = today - 1)), today).isEmpty())
    }

    @org.junit.Test
    fun duoMilestoneOnTop() {
        val today = 20_000L
        val f = FriendStatus("d", "阿明", "KAKA", 1, 0, null, null)
        val items = FriendFeed.today(listOf(f), today, mapOf("d" to 7))
        org.junit.Assert.assertEquals("你們一起記錄 7 天了 🤝", items.first().text)
        org.junit.Assert.assertTrue(FriendFeed.today(listOf(f), today, mapOf("d" to 8)).isEmpty())
    }

    @Test
    fun sameMood_addsNote() {
        val today = 100L
        val f = FriendStatus("m", "M", "KAKA", 1, 0, null, null, mood = "GREAT", moodDay = today)
        val texts = FriendFeed.today(listOf(f), today, myMood = Mood.GREAT).map { it.text }
        org.junit.Assert.assertTrue("今天心情 😄 很棒，跟你一樣" in texts)
        val other = FriendFeed.today(listOf(f), today, myMood = Mood.OK).map { it.text }
        org.junit.Assert.assertTrue("今天心情 😄 很棒" in other)
    }

    @Test
    fun missingFriend_gentleNudgeWithinTwoWeeks() {
        val today = 100L
        val msg = "好幾天沒看到你了，有空聊聊嗎？"
        fun texts(last: Long?) = FriendFeed.today(listOf(FriendStatus("x", "X", "KAKA", 1, 0, last, null)), today).map { it.text }
        org.junit.Assert.assertTrue(msg in texts(97L))
        org.junit.Assert.assertTrue(msg in texts(86L))
        org.junit.Assert.assertFalse(msg in texts(98L))
        org.junit.Assert.assertFalse(msg in texts(85L))
        org.junit.Assert.assertFalse(msg in texts(null))
    }
}

class FriendFeedNearMilestoneTest {
    private val today = 20_000L

    @Test
    fun cheersWhenOneDayFromMilestone() {
        val f = FriendStatus("n", "阿明", "KAKA", 1, 29, today - 1, null)
        assertEquals(30, FriendSquad.nearMilestoneOf(f, today))
        assertTrue(FriendFeed.today(listOf(f), today).any { it.text == "再記錄一天就連續 30 天了，一起幫忙加油 💪" })
        // 今天已記錄、不是昨天記錄、暫停分享、差不只一天，都不提。
        assertEquals(null, FriendSquad.nearMilestoneOf(f.copy(lastLoggedDay = today), today))
        assertEquals(null, FriendSquad.nearMilestoneOf(f.copy(lastLoggedDay = today - 2), today))
        assertEquals(null, FriendSquad.nearMilestoneOf(f.copy(paused = true), today))
        assertEquals(null, FriendSquad.nearMilestoneOf(f.copy(streak = 27), today))
    }
}

class AlmostInteractionTest {
    @Test
    fun suggestsAlmostOnlyOneDayBeforeMilestone() {
        val today = 20_000L
        val f = FriendStatus("n", "阿明", "KAKA", 1, 13, today - 1, null)
        assertTrue(FriendInteraction.ALMOST in FriendInteraction.suggestedFor(f, today))
        assertTrue(FriendInteraction.ALMOST !in FriendInteraction.suggestedFor(f.copy(streak = 10), today))
    }
}

class SameAnswerFeedTest {
    @Test
    fun highlightsSameAnswer() {
        val today = 20_000L
        val f = FriendStatus("a", "阿明", "KAKA", 1, 0, null, null, answer = "牛肉麵！", answerDay = today)
        val item = FriendFeed.today(listOf(f), today, myAnswer = " 牛肉麵").single()
        assertEquals("回答今日一問：牛肉麵！（跟你一樣！）", item.text)
        assertTrue(item.highlight)
        assertEquals("回答今日一問：牛肉麵！", FriendFeed.today(listOf(f), today, myAnswer = "拉麵").single().text)
        assertTrue(!FriendFeed.sameAnswer("", ""))
    }
}
