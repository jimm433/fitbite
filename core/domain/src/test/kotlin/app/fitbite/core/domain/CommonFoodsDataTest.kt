package app.fitbite.core.domain

import app.fitbite.core.model.FoodTag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/** 內建外食資料的基本檢查：編號與名稱不重複、熱量和營養素對得上、成分標籤都認得。 */
class CommonFoodsDataTest {
    private val file = File("../../app/src/main/assets/foods_common.csv")

    @Test fun rowsAreConsistent() {
        assumeTrue(file.exists())
        val lines = file.readLines().filter { it.isNotBlank() }
        val header = lines.first().split(',')
        val rows = lines.drop(1).map { header.zip(it.replace(Regex("\"([^\"]*)\"")) { m -> m.groupValues[1].replace(',', ' ') }.split(',')).toMap() }
        assertTrue(rows.size >= 500)
        assertEquals(rows.size, rows.map { it["id"] }.distinct().size)
        assertEquals(rows.size, rows.map { it["name_zh"] }.distinct().size)
        rows.forEach { r ->
            val name = r["name_zh"]
            assertTrue("$name 份量", r.getValue("serving_g").toDouble() > 0)
            val tokens = r["tags"].orEmpty().split(';').filter { it.isNotEmpty() }
            assertEquals("$name 標籤", tokens.size, FoodTag.parse(r["tags"]).size)
            if (FoodTag.ALCOHOL !in FoodTag.parse(r["tags"])) {
                val kcal = r.getValue("kcal").toDouble()
                val fromMacros = r.getValue("protein_g").toDouble() * 4 + r.getValue("carb_g").toDouble() * 4 + r.getValue("fat_g").toDouble() * 9
                assertTrue("$name 熱量 $kcal 和營養素 $fromMacros 差太多", kotlin.math.abs(kcal - fromMacros) <= maxOf(40.0, kcal * 0.2))
            }
        }
    }
}
