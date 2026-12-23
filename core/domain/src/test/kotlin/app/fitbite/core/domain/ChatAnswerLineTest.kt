package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ChatAnswerLineTest {
    @Test fun lines() {
        assertEquals("我們今天的回答一樣耶 😆", ChatQuickLines.answerLine("拉麵！", "拉麵"))
        assertEquals("看到你回答「滷肉飯」，好有趣！", ChatQuickLines.answerLine("滷肉飯", "拉麵"))
        assertEquals("看到你回答「一二三四五六七八九十一二…」，好有趣！", ChatQuickLines.answerLine("一二三四五六七八九十一二三", null))
    }
}
