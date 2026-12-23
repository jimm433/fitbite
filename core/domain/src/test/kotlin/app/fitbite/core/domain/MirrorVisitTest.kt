package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class MirrorVisitTest {
    @Test fun visit_visitsBack() {
        assertEquals("換我去串門子 🐾", FriendInteraction.mirrorLabel(FriendInteraction.VISIT))
    }
}
