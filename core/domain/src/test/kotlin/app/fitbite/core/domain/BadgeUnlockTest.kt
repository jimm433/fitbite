package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BadgeUnlockTest {
    private val done = Achievements.Badge("a", "A", "", 1, 1)
    private val todo = Achievements.Badge("b", "B", "", 0, 1)
    private val doneToo = Achievements.Badge("c", "C", "", 3, 3)

    @Test
    fun firstCheckIsSilent() {
        assertTrue(Achievements.newlyUnlocked(listOf(done, todo), null).isEmpty())
    }

    @Test
    fun onlyUnlockedAndUnseen() {
        assertEquals(listOf(doneToo), Achievements.newlyUnlocked(listOf(done, todo, doneToo), setOf("a")))
    }
}
