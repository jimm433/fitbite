package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetReceivedTest {
    @Test fun suffix() {
        assertEquals("", CareHint.widgetReceivedSuffix(0))
        assertEquals(" · 💝 3", CareHint.widgetReceivedSuffix(3))
    }
}
