package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuestionWidgetLineTest {
    @Test fun line() {
        assertNull(DailyQuestion.widgetLine(0, 3, false))
        assertEquals("💭 今日一問 2/3 位回答了，換你囉", DailyQuestion.widgetLine(2, 3, false))
        assertEquals("💭 今日一問 2/3 位回答了", DailyQuestion.widgetLine(2, 3, true))
    }
}
