package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class HighFiveTargetsTest {
    private fun c(done: Set<Long>) = Challenge(
        "c", Challenge.Type.LOG, startDay = 100, days = 7, ownerUid = "me",
        members = listOf(Challenge.Member("me", "我", done), Challenge.Member("f", "小美", done), Challenge.Member("x", "路人", done)),
    )

    @Test fun targets() {
        val friends = setOf("f")
        assertEquals(listOf("f"), c(setOf(102)).highFiveTargets(102, "me", friends))
        assertEquals(emptyList<String>(), c(emptySet()).highFiveTargets(102, "me", friends))
        val end = c(emptySet()).endDay
        assertEquals(listOf("f"), c(emptySet()).highFiveTargets(end + 1, "me", friends))
        assertEquals(emptyList<String>(), c(emptySet()).highFiveTargets(end + 4, "me", friends))
    }
}
