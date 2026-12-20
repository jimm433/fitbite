package app.fitbite.core.data

import org.junit.Assert.assertEquals
import org.junit.Test

class CsvParserTest {
    @Test
    fun plainFields() {
        assertEquals(listOf("a", "b", ""), CsvParser.parseLine("a,b,"))
    }

    @Test
    fun quotedFieldWithComma() {
        assertEquals(
            listOf("J0200201", "雙髻鯊", "丫髻鯊(鮫),犛頭沙", "117"),
            CsvParser.parseLine("J0200201,雙髻鯊,\"丫髻鯊(鮫),犛頭沙\",117"),
        )
    }

    @Test
    fun escapedQuote() {
        assertEquals(listOf("say \"hi\"", "x"), CsvParser.parseLine("\"say \"\"hi\"\"\",x"))
    }
}
