package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FriendCodeQrTest {
    @Test
    fun roundTrip() {
        assertEquals("ABC234", FriendCode.fromQr(FriendCode.qrPayload("ABC234")))
        assertEquals("ABC234", FriendCode.fromQr(" abc-234 "))
        assertNull(FriendCode.fromQr("https://example.com"))
        assertNull(FriendCode.fromQr(null))
    }
}
