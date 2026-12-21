package app.fitbite.core.domain

import org.junit.Test

class FriendCodeTest {
    @Test
    fun extract_fromPastedMessage() {
        org.junit.Assert.assertEquals("ABC234", FriendCode.extract("一起用 FitBite 記錄吃什麼吧！打開「好友」輸入我的代碼：ABC234"))
        org.junit.Assert.assertEquals("ABC234", FriendCode.extract("輸入我的好友代碼 abc 234 就能一起記錄！"))
        org.junit.Assert.assertEquals("ABC234", FriendCode.extract("abc-234"))
        org.junit.Assert.assertNull(FriendCode.extract("FitBite 好棒"))
    }
}
