package app.fitbite.core.domain

import app.fitbite.core.model.Food
import app.fitbite.core.model.FoodSource

/**
 * 內建的超商、速食店與包裝食品（foods_brand.csv）。
 * 分類寫成「品牌・分組」，例如「麥當勞・漢堡」；品名前面是 [prefix] 加一個空格。
 */
enum class FoodBrand(
    val label: String,
    /** 品名前面的品牌字樣，包裝食品沒有。 */
    val prefix: String,
    /** 大家會打的其他寫法，搜尋時都算。 */
    internal val aliases: List<String>,
    /** 數字從哪裡來、哪些是估的。 */
    val sourceNote: String,
) {
    SEVEN(
        "7-ELEVEN", "7-ELEVEN", listOf("7-11", "711", "小七", "統一超商", "7eleven", "seven", "citycafe"),
        "食物的熱量來自 7-ELEVEN 官網，官網沒有寫蛋白質、碳水、脂肪，這裡是依同類食品估的。現做飲料是官方熱量表的最高值（茶飲是全糖），寫「估算」的半糖、無糖是換算的，三大營養素沒有公布所以留空。沒有過敏原資料，請看包裝或問店家。",
    ),
    FAMILY(
        "全家", "全家", listOf("全家便利商店", "familymart"),
        "資料來源：全家「食在購安心」網站的營養標示與過敏原；部分現做飲料是日日營養整理的官方數字，沒有過敏原資料。",
    ),
    HILIFE("萊爾富", "萊爾富", listOf("hilife", "hi-life"), "資料來源：萊爾富公告的現做飲料熱量與糖量（日日營養整理）。沒有三大營養素與過敏原資料，請問店家。"),
    MCDONALDS(
        "麥當勞", "麥當勞", listOf("麥噹噹", "麥當當", "mcdonald"),
        "資料來源：台灣麥當勞官網的營養標示；成分依官網列的食材判斷，過敏原請再問店家。",
    ),
    KFC("肯德基", "肯德基", listOf("kfc"), "資料來源：肯德基官方營養標示（日日營養整理）。沒有過敏原資料，請問店家。"),
    MOS("摩斯漢堡", "摩斯", listOf("mos"), "資料來源：摩斯漢堡官網的營養分析表。沒有過敏原資料，請問店家。"),
    BURGER_KING("漢堡王", "漢堡王", listOf("burger king", "burgerking"), "資料來源：漢堡王官網的營養與過敏原表。"),
    PACKAGED("包裝食品", "", emptyList(), "資料來源：包裝上的營養標示與過敏原（全家「食在購安心」網站）。"),
    ;

    companion object {
        /** 「全家福」這類不是在找全家。 */
        private val NOT_BRAND = listOf("全家福")

        /** 所有寫法，長的先比，才不會把「摩斯漢堡」切成「摩斯」和「漢堡」。 */
        private val NAMES: List<Pair<String, FoodBrand>> = entries
            .flatMap { b -> (b.aliases + b.label + b.prefix).filter { it.isNotEmpty() }.distinct().map { it to b } }
            .sortedByDescending { it.first.length }

        fun of(food: Food): FoodBrand? =
            if (food.source != FoodSource.BRAND) null else entries.find { food.category.startsWith(it.label + "・") }

        /** 「麥當勞・漢堡」→「漢堡」。 */
        fun groupOf(food: Food): String = food.category.substringAfter('・')

        /** 不含品牌的品名：「麥當勞 大麥克」→「大麥克」。 */
        fun shortName(food: Food): String = of(food)?.let { food.nameZh.removePrefix(it.prefix + " ") } ?: food.nameZh

        /** 這個字是不是品牌的一種寫法。 */
        internal fun named(term: String): FoodBrand? = NAMES.find { it.first.equals(term, ignoreCase = true) }?.second

        /** 品牌和品名黏在一起時分開：「711鮪魚御飯糰」→「711」「鮪魚御飯糰」。 */
        internal fun split(term: String): List<String> {
            if (NOT_BRAND.any { term.startsWith(it) }) return listOf(term)
            val name = NAMES.firstOrNull { term.startsWith(it.first, ignoreCase = true) }?.first ?: return listOf(term)
            // 不要把 seventeen 這類英文字切開。
            val rest = term.drop(name.length)
            if (rest.isEmpty() || isLatin(name.last()) && isLatin(rest.first())) return listOf(term)
            return listOf(term.take(name.length), rest)
        }

        private fun isLatin(c: Char) = c in 'a'..'z' || c in 'A'..'Z'
    }
}
