package app.fitbite.core.domain

import app.fitbite.core.model.Food
import app.fitbite.core.model.FoodSource

/**
 * 搜尋結果的排序。名稱或俗名就是輸入的字排最前面，再來是吃過的、自己新增的、常見外食，最後才是食材資料；
 * 這樣找「牛奶」先看到鮮奶，而不是牛奶果。
 */
object FoodRank {
    /** [eatenIds] 是吃過的食物，最近吃的在前。 */
    fun sort(foods: List<Food>, query: String, eatenIds: List<String> = emptyList()): List<Food> {
        val term = FoodSearchTerms.expand(query).firstOrNull() ?: return foods
        val whole = query.trim()
        val eaten = eatenIds.withIndex().associate { (i, id) -> id to i }
        return foods.sortedWith(
            compareBy<Food> { exactness(it, whole, term) }
                .thenBy { eaten[it.id] ?: Int.MAX_VALUE }
                .thenBy { if (it.source == FoodSource.TFDA) 1 else 0 }
                .thenBy { position(it, term.first()) }
                .thenBy { if (it.source == FoodSource.USER) 0 else 1 }
                .thenBy { it.nameZh.length },
        )
    }

    /** 0：名稱一字不差；1：去掉括號說明後相同，或同義詞、俗名相同；2：其他。 */
    private fun exactness(food: Food, whole: String, term: List<String>): Int {
        if (food.nameZh == whole) return 0
        val base = baseName(food.nameZh)
        if (base == whole || base in term) return 1
        val aliases = food.alias.split(',', '、', '，', ';').map { it.trim() }
        // 食材資料的俗名很雜，只有外食和自訂食物的俗名算數。
        return if (food.source != FoodSource.TFDA && whole in aliases) 1 else 2
    }

    private fun position(food: Food, term: String): Int = when {
        food.nameZh.startsWith(term) -> 0
        term in food.nameZh -> 1
        else -> 2
    }

    /** 「拿鐵咖啡(無糖)」→「拿鐵咖啡」、「雞蛋平均值」→「雞蛋」。 */
    private fun baseName(name: String): String = name.substringBefore('（').substringBefore('(').removeSuffix("平均值").trim()
}
