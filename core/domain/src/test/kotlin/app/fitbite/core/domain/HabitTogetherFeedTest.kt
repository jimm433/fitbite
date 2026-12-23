package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitTogetherFeedTest {
    private val today = 4L + 7 * 3000
    private val a = FriendStatus("a", "A", "KAKA", 1, 1, today, null)

    @Test fun showsWhenBothInvited() {
        val items = FriendFeed.today(listOf(a), today, habitsTogether = mapOf("a" to FriendInteraction.SUNSHINE))
        assertTrue(items.any { it.text == "今天你們互相揪了「曬太陽」，一起做好習慣 🌱" })
        assertFalse(FriendFeed.today(listOf(a), today).any { it.text.contains("一起做好習慣") })
    }
}
