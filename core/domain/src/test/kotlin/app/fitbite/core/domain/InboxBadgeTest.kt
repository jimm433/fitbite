package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InboxBadgeTest {
    @Test fun labels() {
        assertNull(InboxBadge.label(0))
        assertEquals("3", InboxBadge.label(3))
        assertEquals("9+", InboxBadge.label(12))
    }
}
