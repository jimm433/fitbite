package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SparkTest {
    private val today = 100L
    private val past = setOf(97L, 98L, 99L)

    @Test
    fun `both sides on the same day keep the spark`() {
        val spark = Spark.of(past + today, past + today, today)
        assertEquals(4, spark.days)
        assertTrue(spark.shown && spark.lit)
        assertEquals("今天續上了", spark.hint)
    }

    @Test
    fun `not yet today keeps yesterday's count and says who is missing`() {
        assertEquals(3, Spark.of(past, past, today).days)
        assertEquals("今天傳一則就能續", Spark.of(past, past + today, today).hint)
        assertEquals("等對方回你就續上", Spark.of(past + today, past, today).hint)
    }

    @Test
    fun `a missed day puts the spark out`() {
        val spark = Spark.of(past - 99L, past, today)
        assertEquals(0, spark.days)
        assertFalse(spark.shown)
        assertEquals("每天互傳一則，連續 3 天就會點亮", spark.hint)
    }

    @Test
    fun `under three days counts down to the spark`() {
        val spark = Spark.of(setOf(98L, 99L), setOf(98L, 99L), today)
        assertFalse(spark.shown)
        assertEquals("再連續互傳 1 天就會點亮", spark.hint)
    }
}
