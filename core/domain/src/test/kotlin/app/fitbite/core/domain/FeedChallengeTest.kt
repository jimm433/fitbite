package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedChallengeTest {
    private val f = FriendStatus("f", "小美", "KAKA", 1, 1, null, null)
    private fun c(me: Set<Long>, friend: Set<Long>) = Challenge(
        "c", Challenge.Type.LOG, startDay = 100, days = 7, ownerUid = "me",
        members = listOf(Challenge.Member("me", "我", me), Challenge.Member("f", "小美", friend)),
    )

    @Test fun feed() {
        val texts = { ch: Challenge -> FriendFeed.today(listOf(f), 102, challenges = listOf(ch)).map { it.text } }
        assertTrue("挑戰今天打勾了 ✅" in texts(c(emptySet(), setOf(102))))
        assertTrue("挑戰打勾了，今天大家都到齊 🙌" in texts(c(setOf(102), setOf(102))))
        assertFalse(texts(c(emptySet(), emptySet())).any { it.startsWith("挑戰") })
    }
}
