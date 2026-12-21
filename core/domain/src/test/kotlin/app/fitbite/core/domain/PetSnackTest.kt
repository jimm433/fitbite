package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PetSnackTest {
    @Test
    fun fromKey_parsesOrNull() {
        assertEquals(PetSnack.CARROT, PetSnack.fromKey("CARROT"))
        assertNull(PetSnack.fromKey("PIZZA"))
        assertNull(PetSnack.fromKey(null))
    }

    @Test
    fun line_withAndWithoutSnack() {
        assertEquals("小明 送你的夥伴一份 🍓 草莓", PetSnack.line("小明", PetSnack.STRAWBERRY))
        assertEquals("小明 送你的夥伴一份點心", PetSnack.line("小明", null))
    }

    @Test
    fun snackInteraction_notSuggestedByDefault() {
        val s = FriendStatus("u", "A", "KAKA", 1, 5, 10L, 10L)
        assert(FriendInteraction.SNACK !in FriendInteraction.suggestedFor(s, 10L))
    }

    @Test
    fun receivedLine_listsEmojis() {
        assertNull(PetSnack.receivedLine(emptyList()))
        assertEquals("夥伴今天收到 2 份點心 🍓🍪", PetSnack.receivedLine(listOf("STRAWBERRY", null)))
    }
}
