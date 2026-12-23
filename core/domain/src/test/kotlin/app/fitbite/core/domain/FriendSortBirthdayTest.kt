package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class FriendSortBirthdayTest {
    @Test fun soonestFirstNoneLast() {
        val today = java.time.LocalDate.of(2026, 12, 23).toEpochDay()
        fun f(uid: String, bday: String?) = FriendStatus(uid, uid, "KAKA", 1, 1, null, null, birthday = bday)
        val list = listOf(f("c", null), f("b", "01-10"), f("a", "12-25"), f("d", "12-23"))
        assertEquals(listOf("d", "a", "b", "c"), FriendSort.BIRTHDAY.apply(list, today).map { it.uid })
    }
}
