package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChallengeTogetherTest {
    private fun c(id: String, friend: Set<Long>) = Challenge(
        id, Challenge.Type.LOG, startDay = 100, days = 7, ownerUid = "me",
        members = listOf(Challenge.Member("me", "我", emptySet()), Challenge.Member("f", "小美", friend)),
    )

    @Test fun line() {
        assertEquals("🏁 一起挑戰中", ChallengeTogether.cardLine(listOf(c("a", emptySet())), "f", 102))
        assertEquals("🏁 一起挑戰中 · 對方今天打勾了 ✓", ChallengeTogether.cardLine(listOf(c("a", setOf(102))), "f", 102))
        assertEquals("🏁 一起挑戰 2 個 · 對方今天打勾 1 個", ChallengeTogether.cardLine(listOf(c("a", setOf(102)), c("b", emptySet())), "f", 102))
        assertNull(ChallengeTogether.cardLine(listOf(c("a", emptySet())), "x", 102))
        assertNull(ChallengeTogether.cardLine(listOf(c("a", emptySet())), "f", 200))
    }

    @Test fun pending() {
        org.junit.Assert.assertTrue(ChallengeTogether.friendPending(listOf(c("a", emptySet())), "f", 102))
        org.junit.Assert.assertFalse(ChallengeTogether.friendPending(listOf(c("a", setOf(102))), "f", 102))
        org.junit.Assert.assertFalse(ChallengeTogether.friendPending(listOf(c("a", emptySet())), "x", 102))
    }

    @Test fun widget() {
        assertEquals(" 🏁", ChallengeTogether.widgetMark(listOf(c("a", emptySet())), "f", 102))
        assertEquals(" 🏁✓", ChallengeTogether.widgetMark(listOf(c("a", setOf(102))), "f", 102))
        assertEquals("", ChallengeTogether.widgetMark(listOf(c("a", emptySet())), "x", 102))
    }
}
