package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatQuickLinesTest {
    private val today = LocalDate.of(2026, 12, 21).toEpochDay()
    private fun friend() = FriendStatus("u", "A", "KAKA", 1, 0, null, null)

    @Test
    fun noFriend_afternoon_isBaseWithoutGoodNight() {
        val lines = ChatQuickLines.forFriend(null, today, 15)
        // 12/21 是週一：下午會多一句一起動一動、揪喝杯茶和誇誇。
        assertEquals(listOf("坐好久了，一起起來動一動吧 🙆", "下午了，一起泡杯茶休息一下？🍵", "今天有沒有一件小事，做得很棒？🌟") + (ChatQuickLines.BASE - "晚安～"), lines)
    }

    @Test
    fun night_keepsGoodNight() {
        assertTrue("晚安～" in ChatQuickLines.forFriend(null, today, 22))
    }

    @Test
    fun birthdayAndTiredMood_comeFirst() {
        val f = friend().copy(birthday = "12-21", mood = "TIRED", moodDay = today)
        val lines = ChatQuickLines.forFriend(f, today, 8)
        assertEquals(listOf("生日快樂 🎂", "辛苦了，抱一個", "今天早點休息喔 🌙", "早安！"), lines.take(4))
    }

    @Test
    fun pausedFriend_moodIgnored() {
        val f = friend().copy(paused = true, mood = "TIRED", moodDay = today)
        assertFalse("辛苦了，抱一個" in ChatQuickLines.forFriend(f, today, 15))
    }

    @Test
    fun sharedMeals_addCompliment() {
        val f = friend().copy(meals = listOf("便當"), mealsDay = today)
        assertTrue("你今天吃的看起來好好吃" in ChatQuickLines.forFriend(f, today, 15))
    }
}
