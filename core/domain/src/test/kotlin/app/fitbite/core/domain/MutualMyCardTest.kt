package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MutualMyCardTest {
    @Test fun line() {
        assertEquals("🔥 你跟 2 位好友連續互相關心中", MutualCare.myCardLine(2))
        assertNull(MutualCare.myCardLine(0))
    }
}
