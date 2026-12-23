package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InvitesLineTest {
    @Test fun line() {
        assertNull(CareHint.invitesLine(0, 0))
        assertEquals("🍽️ 今天有 2 位好友揪你吃飯", CareHint.invitesLine(2, 0))
        assertEquals("🚶 今天有 1 位好友揪你散步", CareHint.invitesLine(0, 1))
        assertEquals("🍽️ 今天有 1 位好友揪你吃飯、1 位揪你散步", CareHint.invitesLine(1, 1))
    }
}
