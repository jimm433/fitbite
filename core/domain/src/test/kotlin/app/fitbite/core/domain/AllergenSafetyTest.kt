package app.fitbite.core.domain

import app.fitbite.core.model.DiaryEntry
import app.fitbite.core.model.DietPrefs
import app.fitbite.core.model.DietType
import app.fitbite.core.model.Food
import app.fitbite.core.model.FoodSource
import app.fitbite.core.model.FoodTag
import app.fitbite.core.model.MealType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/** 用真正的食物資料確認：勾了不吃的成分，所有會推薦食物的地方都不會出現。 */
class AllergenSafetyTest {
    private val assets = File("../../app/src/main/assets")
    private val common = File(assets, "foods_common.csv")
    private val tfda = File(assets, "foods_tfda.csv")

    private fun rows(file: File): List<Map<String, String>> {
        val lines = file.readLines().filter { it.isNotBlank() }
        val header = lines.first().split(',')
        return lines.drop(1).map { line ->
            header.zip(line.replace(Regex("\"([^\"]*)\"")) { it.groupValues[1].replace(',', ' ') }.split(',')).toMap()
        }
    }

    private val commons: List<Food> by lazy {
        rows(common).map { r ->
            val grams = r.getValue("serving_g").toDouble()
            fun per100(key: String) = r[key]?.toDoubleOrNull()?.let { it / grams * 100 }
            Food(
                id = r.getValue("id"), nameZh = r.getValue("name_zh"), alias = r["alias"].orEmpty(), nameEn = "",
                category = r.getValue("category"), kcalPer100g = per100("kcal")!!, proteinG = per100("protein_g"),
                fatG = per100("fat_g"), carbG = per100("carb_g"), sugarG = null, fiberG = null, sodiumMg = null,
                source = FoodSource.COMMON, servingG = grams, servingUnit = r["unit"], tags = FoodTag.parse(r["tags"]),
            )
        }
    }

    private val prefsToTry = FoodTag.entries.map { DietPrefs(avoid = setOf(it)) } + DietType.entries.map { DietPrefs(type = it) }

    @Test fun suggestionsNeverContainExcludedTags() {
        assumeTrue(common.exists())
        val byId = commons.associateBy { it.id }
        prefsToTry.forEach { prefs ->
            for (hour in listOf(7, 12, 18, 22)) for (seed in 0..5) {
                val plan = NextMeal.plan(
                    commons, 1500, 30, hour, commons, prefs, rotation = NextMeal.Rotation(20_458L + seed, seed),
                )
                val foods = plan.suggestions.map { it.food } + plan.eatOut.map { it.food } + plan.storeCombos.flatMap { c -> c.items.map { it.food } }
                foods.forEach { f ->
                    assertTrue("${prefs.summary} 卻推薦 ${f.nameZh}", byId.getValue(f.id).tags.none { it in prefs.excludedTags })
                }
            }
        }
    }

    @Test fun weekPlanNeverContainsExcludedTags() {
        assumeTrue(common.exists())
        val byId = commons.associateBy { it.id }
        prefsToTry.forEach { prefs ->
            WeekPlanner.Style.entries.forEach { style ->
                WeekPlanner.plan(20_458L, 1600, style, commons, prefs).forEach { slot ->
                    val tags = slot.foodId?.let { byId.getValue(it).tags } ?: Recipes.byName(slot.name)!!.tags
                    assertTrue("${prefs.summary} 卻排了 ${slot.name}", tags.none { it in prefs.excludedTags })
                }
            }
        }
    }

    /** 食譜標的成分要包含食材看得出來的。 */
    @Test fun recipeTagsCoverIngredients() {
        Recipes.all.forEach { r ->
            val implied = r.ingredients.flatMap { DietCheck.infer(it.first, "") }.toSet() - FoodTag.ALCOHOL
            assertEquals("${r.name} 漏標", emptySet<FoodTag>(), implied - r.tags)
        }
    }

    @Test fun lookalikeNamesAreNotShellfishOrFish() {
        assertTrue(FoodTag.MOLLUSK !in DietCheck.infer("杏鮑菇", "菇類"))
        assertTrue(FoodTag.MOLLUSK !in DietCheck.infer("藍莓貝果", ""))
        assertTrue(FoodTag.FISH !in DietCheck.infer("鯛魚燒", ""))
        assertTrue(FoodTag.PORK !in DietCheck.infer("牛肉片", ""))
        assertTrue(FoodTag.PORK in DietCheck.infer("青椒肉絲", ""))
        assertTrue(FoodTag.MOLLUSK in DietCheck.infer("鮑魚", "魚貝類"))
    }

    @Test fun builtInFoodsReachThreeThousand() {
        assumeTrue(common.exists() && tfda.exists())
        assertTrue(rows(common).size + rows(tfda).size >= 3000)
    }

    @Test fun pricierThanHalfTheDailyBudgetIsTooExpensive() {
        fun entry(id: String, price: Int?, at: Long) =
            DiaryEntry(epochDay = 1, mealType = MealType.LUNCH, foodId = id, name = id, grams = null, kcal = 500.0, proteinG = null, carbG = null, fatG = null, createdAtMillis = at, price = price)
        val entries = listOf(entry("A", 200, 1), entry("B", 200, 1), entry("B", 90, 2), entry("C", null, 1))
        assertEquals(setOf("A"), Spending.tooExpensive(entries, 300))
        assertEquals(emptySet<String>(), Spending.tooExpensive(entries, null))
    }
}
