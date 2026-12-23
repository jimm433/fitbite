package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FriendNotifyKindTest {
    @Test fun mapping() {
        assertEquals(FriendNotifyKind.MESSAGES, FriendNotifyKind.of(4101))
        assertEquals(FriendNotifyKind.CELEBRATIONS, FriendNotifyKind.of(4122))
        assertEquals(FriendNotifyKind.GENTLE, FriendNotifyKind.of(4124))
        assertNull(FriendNotifyKind.of(4106))
    }

    @Test fun noOverlap() {
        val all = FriendNotifyKind.entries.flatMap { it.ids }
        assertEquals(all.size, all.toSet().size)
    }
}

class QuietHourTest {
    @Test fun hours() {
        org.junit.Assert.assertTrue(FriendNotifyKind.isQuietHour(23))
        org.junit.Assert.assertTrue(FriendNotifyKind.isQuietHour(3))
        org.junit.Assert.assertFalse(FriendNotifyKind.isQuietHour(7))
        org.junit.Assert.assertFalse(FriendNotifyKind.isQuietHour(22))
    }
}
