package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class FriendsTest {
    private val today = 20_000L

    private fun status(lastLogged: Long?, streak: Int = 5, water: Long? = null) =
        FriendStatus("u", "小明", "KAKA", 3, streak, lastLogged, water)

    @Test
    fun generatedCodesAreValid() {
        val random = Random(42)
        repeat(200) {
            val code = FriendCode.generate(random)
            assertEquals(code, FriendCode.normalize(code))
        }
    }

    @Test
    fun normalizeCleansInput() {
        assertEquals("AB2C3D", FriendCode.normalize(" ab2-c3d "))
        assertNull(FriendCode.normalize("AB2C3"))
        assertNull(FriendCode.normalize("AB0C1D"))
    }

    @Test
    fun friendshipIdIsOrderIndependent() {
        assertEquals(friendshipId("b", "a"), friendshipId("a", "b"))
        assertEquals("a_b", friendshipId("b", "a"))
    }

    @Test
    fun summaryText() {
        assertEquals("今天記錄了 · 連續 5 天 · 喝水達標", status(today, water = today).summary(today))
        assertEquals("今天還沒記錄 · 連續 5 天", status(today - 1).summary(today))
        assertEquals("今天還沒記錄", status(today - 3).summary(today))
    }

    @Test
    fun pausedFriendShowsLittle() {
        // 20_000 是 2024/10/4（10 月第一個週五＝世界微笑日），改用隔週避開節日。
        val day = today + 7
        val paused = status(day, water = day).copy(paused = true)
        assertEquals("暫停分享中", paused.summary(day))
        assertEquals(listOf(FriendInteraction.CHEER, FriendInteraction.VISIT), FriendInteraction.suggestedFor(paused, day))
    }

    @Test
    fun suggestions() {
        val notYet = FriendInteraction.suggestedFor(status(today - 1), today)
        assertTrue(FriendInteraction.POKE in notYet)
        assertFalse(FriendInteraction.HIGH_FIVE in notYet)
        val done = FriendInteraction.suggestedFor(status(today, water = today), today)
        assertFalse(FriendInteraction.POKE in done)
        assertFalse(FriendInteraction.WATER in done)
        assertTrue(FriendInteraction.HIGH_FIVE in done)
        assertFalse(FriendInteraction.THANKS in done)
    }
}

class RecommendFoodTest {
    @org.junit.Test
    fun cleansNameAndChecksFavorite() {
        org.junit.Assert.assertEquals("雞胸 便當", FriendInteraction.cleanFoodName("  雞胸\n便當 "))
        org.junit.Assert.assertEquals(30, FriendInteraction.cleanFoodName("飯".repeat(50)).length)
        org.junit.Assert.assertTrue(FriendInteraction.canFavorite("A0123"))
        org.junit.Assert.assertFalse(FriendInteraction.canFavorite("U1700000000"))
        org.junit.Assert.assertFalse(FriendInteraction.canFavorite(null))
    }

    @org.junit.Test
    fun recommendIsNeverSuggested() {
        val s = FriendStatus("a", "阿明", "KAKA", 1, 3, 20_000L, null)
        org.junit.Assert.assertFalse(FriendInteraction.RECOMMEND in FriendInteraction.suggestedFor(s, 20_000L))
    }
}

class FriendSortTest {
    @org.junit.Test
    fun sorts() {
        val today = 20_000L
        val a = FriendStatus("a", "阿明", "KAKA", 1, 0, today, null, updatedAtMillis = 1)
        val b = FriendStatus("b", "小美", "KAKA", 1, 0, null, null, updatedAtMillis = 3)
        val c = FriendStatus("c", "大雄", "KAKA", 1, 0, null, null, updatedAtMillis = 2)
        org.junit.Assert.assertEquals(listOf("b", "c", "a"), FriendSort.RECENT.apply(listOf(a, b, c), today).map { it.uid })
        org.junit.Assert.assertEquals("a", FriendSort.NOT_LOGGED.apply(listOf(a, b, c), today).last().uid)
        org.junit.Assert.assertEquals(listOf("a", "b", "c"), FriendSort.RECENT.apply(listOf(a, b, c), today, pinned = setOf("a")).map { it.uid })
    }
}
