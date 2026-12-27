package app.fitbite.core.domain

import app.fitbite.core.model.Food
import app.fitbite.core.model.FoodSource
import app.fitbite.core.model.FoodTag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

/** 用真正的品牌資料檢查：編號不重複、數字合理、常見說法找得到。 */
class BrandFoodsTest {
    private val rows: List<Map<String, String>> by lazy {
        val lines = File("../../app/src/main/assets/foods_brand.csv").readLines().filter { it.isNotBlank() }
        val header = lines.first().split(',')
        lines.drop(1).map { line ->
            header.zip(line.replace(Regex("\"([^\"]*)\"")) { it.groupValues[1].replace(',', '，') }.split(',')).toMap()
        }
    }

    private val foods: List<Food> by lazy {
        rows.map { r ->
            val grams = r.getValue("serving_g").toDoubleOrNull() ?: 100.0
            fun per100(key: String) = r[key]?.toDoubleOrNull()?.let { it / grams * 100 }
            Food(
                id = r.getValue("id"), nameZh = r.getValue("name_zh"), alias = r["alias"].orEmpty(), nameEn = "", category = r.getValue("category"),
                kcalPer100g = per100("kcal")!!, proteinG = per100("protein_g"), fatG = per100("fat_g"), carbG = per100("carb_g"),
                sugarG = null, fiberG = null, sodiumMg = null, source = FoodSource.BRAND, servingG = grams, servingUnit = r["unit"], tags = FoodTag.parse(r["tags"]),
            )
        }
    }

    private fun search(query: String) = BrandMenu.search(foods, query).map { it.nameZh }
    private fun tags(name: String) = DietCheck.tagsOf(foods.first { it.nameZh == name })

    @Test fun rowsAreConsistent() {
        assertTrue(rows.size >= 2500)
        assertEquals(rows.size, rows.map { it["id"] }.distinct().size)
        assertEquals(rows.size, rows.map { it["name_zh"] }.distinct().size)
        rows.forEach { r ->
            val name = r["name_zh"]
            assertEquals("$name 沒有重量的 id 要是 BP 開頭", r["serving_g"].isNullOrEmpty(), Food.isByPortion(r["id"]))
            assertTrue("$name 單位", !r["unit"].isNullOrBlank())
            assertEquals("$name 標籤", r["tags"].orEmpty().split(';').count { it.isNotEmpty() }, FoodTag.parse(r["tags"]).size)
            val kcal = r.getValue("kcal").toDouble()
            assertTrue("$name 熱量 $kcal", kcal in 0.0..1500.0)
            val macros = listOf("protein_g", "carb_g", "fat_g").map { r.getValue(it).toDoubleOrNull() }
            if (macros.all { it != null }) {
                val sum = macros[0]!! * 4 + macros[1]!! * 4 + macros[2]!! * 9
                assertTrue("$name 熱量 $kcal 和營養素 $sum 差太多", abs(kcal - sum) <= maxOf(45.0, kcal * 0.3))
            }
        }
        foods.forEach { assertTrue(it.category, FoodBrand.of(it) != null) }
    }

    @Test fun everyBrandHasItems() = FoodBrand.entries.forEach { b ->
        assertTrue(b.label, BrandMenu.groups(foods, b).isNotEmpty())
        assertTrue(b.label, BrandMenu.items(foods, b, null).size >= 40)
    }

    /** 使用者舉的例子，和其他常見打法。 */
    @Test fun everydayNamesAreFound() {
        assertEquals("7-ELEVEN 雙蔬鮪魚飯糰", search("711鮪魚御飯糰").first())
        assertEquals("麥當勞 大麥克", search("麥當勞 大麥克").first())
        assertEquals("麥當勞 薯條（大）", search("麥當勞 大薯").first())
        assertEquals("麥當勞 薯條（大）", search("麥當勞大薯").first())
        assertTrue(search("711 起司熱狗").first().endsWith("起司熱狗"))
        assertTrue(search("7-11起司熱狗").first().startsWith("7-ELEVEN "))
        assertTrue(search("小七 大亨堡").first().startsWith("7-ELEVEN 大亨堡"))
        assertEquals("全家 鮪魚飯糰", search("全家鮪魚御飯糰").first())
        assertTrue(search("kfc 蛋撻").first().startsWith("肯德基 "))
        assertEquals("摩斯漢堡", search("摩斯漢堡").first())
        assertEquals("漢堡王 華堡", search("漢堡王華堡").first())
        assertTrue(search("麥噹噹 雞塊").all { it.startsWith("麥當勞 ") })
    }

    /** 現做飲料分杯型、冰熱，常見的打法都要找得到。 */
    @Test fun storeDrinksAreFound() {
        assertEquals("7-ELEVEN 大冰拿鐵", search("711大杯冰拿鐵").first())
        assertEquals("7-ELEVEN 大冰拿鐵", search("711 大冰拿鐵").first())
        assertTrue(search("citycafe拿鐵").first().startsWith("7-ELEVEN "))
        assertTrue(search("city cafe 美式").first().endsWith("美式"))
        assertEquals("全家 大冰拿鐵", search("全家大杯冰拿鐵").first())
        assertEquals("萊爾富 中熱美式", search("萊爾富 中杯熱美式").first())
        assertTrue(search("711珍奶").first().endsWith("珍珠奶茶"))
        assertEquals(254, Portion.kcalPerServing(foods.first { it.nameZh == "7-ELEVEN 大熱拿鐵" }))
        assertTrue(FoodTag.MILK in tags("7-ELEVEN 大熱拿鐵"))
        assertFalse(FoodTag.PORK in tags("7-ELEVEN 大熱這不是豬血糕 芝麻風味奶茶"))
    }

    @Test fun brandWordsAreSplitOnlyWhenTheyAreBrands() {
        assertEquals(listOf("全家福"), FoodSearchTerms.expand("全家福").map { it.first() })
        assertEquals(listOf("mosaic"), FoodSearchTerms.expand("mosaic").map { it.first() })
        assertEquals(listOf("牛奶"), FoodSearchTerms.expand("牛奶").map { it.first() })
    }

    /** 品牌名稱裡的「麥」「漢堡」不能算成分；食材列得出來的要標到。 */
    @Test fun tagsComeFromTheFoodNotTheBrand() {
        assertTrue(tags("麥當勞 可口可樂（大）").isEmpty())
        assertTrue(tags("漢堡王 百事可樂（中）").isEmpty())
        assertTrue(tags("麥當勞 大麥克").containsAll(listOf(FoodTag.BEEF, FoodTag.MILK, FoodTag.GLUTEN)))
        assertTrue(FoodTag.FISH in tags("7-ELEVEN 雙蔬鮪魚飯糰"))
        assertTrue(FoodTag.PORK in tags("7-ELEVEN 爆汁起司熱狗"))
        assertTrue(FoodTag.BEEF in tags("摩斯漢堡"))
    }

    @Test fun portionOnlyFoodsNeverShowGrams() {
        val whopper = foods.first { it.nameZh == "漢堡王 華堡" }
        assertTrue(whopper.byPortion)
        assertEquals("1 個", Portion.describe(whopper, 100.0))
        assertEquals("1.5 個", Portion.describe(whopper, 150.0))
        assertEquals(630, Portion.kcalPerServing(whopper))
        assertEquals("3 個", Portion.options(whopper).last().label)
        assertFalse(foods.first { it.nameZh == "麥當勞 大麥克" }.byPortion)
    }

    @Test fun orderAddsUp() {
        val meal = listOf("麥當勞 大麥克" to 1, "麥當勞 薯條（大）" to 2).associate { (n, c) -> foods.first { it.nameZh == n }.id to c }
        val total = BrandMenu.total(foods, meal)
        assertEquals(3, total.count)
        assertEquals(1448, total.kcal)
    }
}
