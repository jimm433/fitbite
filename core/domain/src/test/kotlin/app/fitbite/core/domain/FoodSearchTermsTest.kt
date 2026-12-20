package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodSearchTermsTest {
    @Test fun singleTermWithoutSynonyms() {
        assertEquals(listOf(listOf("雞胸肉")), FoodSearchTerms.expand("雞胸肉"))
    }

    @Test fun synonymsKeepOriginalFirst() {
        val terms = FoodSearchTerms.expand("地瓜")
        assertEquals("地瓜", terms.single().first())
        assertTrue("甘藷" in terms.single())
    }

    @Test fun splitsOnSpacesAndCommas() {
        val terms = FoodSearchTerms.expand(" 雞 胸，  肉 ")
        assertEquals(listOf("雞", "胸", "肉"), terms.map { it.first() })
    }

    @Test fun capsTermCount() {
        assertEquals(4, FoodSearchTerms.expand("a b c d e f").size)
    }

    @Test fun emptyQuery() {
        assertTrue(FoodSearchTerms.expand("   ").isEmpty())
    }
}
