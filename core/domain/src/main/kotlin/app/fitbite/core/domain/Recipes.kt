package app.fitbite.core.domain

import app.fitbite.core.model.DietPrefs
import app.fitbite.core.model.FoodTag
import app.fitbite.core.model.FoodTag.*

/** 一人份的家常菜。營養是用食材估算的，實際會因調味和份量不同。 */
data class Recipe(
    val name: String,
    val breakfast: Boolean,
    val kcal: Int,
    val proteinG: Int,
    val fatG: Int,
    val carbG: Int,
    val tags: Set<FoodTag>,
    /** 食材名稱到份量。 */
    val ingredients: List<Pair<String, String>>,
    val steps: String,
) {
    fun allowed(prefs: DietPrefs): Boolean =
        tags.none { it in prefs.excludedTags } &&
            prefs.dislikes.none { d -> d in name || ingredients.any { d in it.first } }
}

object Recipes {
    val all: List<Recipe> = listOf(
        Recipe(
            "地瓜蛋沙拉早餐", true, 330, 15, 11, 43, setOf(EGG, MILK),
            listOf("地瓜" to "180 g", "雞蛋" to "1 顆", "小黃瓜" to "50 g", "無糖優格" to "50 g"),
            "地瓜蒸熟切塊，雞蛋水煮，加小黃瓜和優格拌勻。",
        ),
        Recipe(
            "燕麥香蕉牛奶", true, 360, 14, 9, 56, setOf(MILK, GLUTEN),
            listOf("燕麥" to "40 g", "鮮奶" to "240 ml", "香蕉" to "1 根"),
            "燕麥加鮮奶煮 3 分鐘，放上香蕉片。",
        ),
        Recipe(
            "蔬菜蛋吐司", true, 340, 17, 13, 39, setOf(EGG, GLUTEN, MILK),
            listOf("全麥吐司" to "2 片", "雞蛋" to "1 顆", "番茄" to "50 g", "生菜" to "30 g", "起司片" to "1 片"),
            "雞蛋煎熟，和番茄、生菜、起司夾進吐司。",
        ),
        Recipe(
            "鮪魚全麥三明治", true, 320, 24, 8, 38, setOf(FISH, GLUTEN, EGG),
            listOf("全麥吐司" to "2 片", "水煮鮪魚罐頭" to "60 g", "小黃瓜" to "50 g", "美乃滋" to "10 g"),
            "鮪魚瀝乾拌一點美乃滋，加小黃瓜夾進吐司。",
        ),
        Recipe(
            "豆漿燕麥杯", true, 300, 15, 9, 40, setOf(SOY, GLUTEN),
            listOf("無糖豆漿" to "300 ml", "燕麥" to "40 g", "藍莓" to "50 g"),
            "燕麥泡豆漿冷藏一晚，早上加藍莓。",
        ),
        Recipe(
            "豆腐蔬菜味噌湯飯", true, 360, 16, 8, 56, setOf(SOY),
            listOf("白飯" to "120 g", "嫩豆腐" to "150 g", "海帶芽" to "5 g", "味噌" to "15 g", "青菜" to "80 g"),
            "湯滾放豆腐、海帶芽、青菜，關火拌味噌，配飯。",
        ),
        Recipe(
            "優格水果碗", true, 310, 13, 8, 46, setOf(MILK, GLUTEN, NUT),
            listOf("無糖優格" to "200 g", "香蕉" to "半根", "奇異果" to "1 顆", "燕麥" to "15 g", "堅果" to "5 g"),
            "水果切塊放進優格，撒燕麥和堅果。",
        ),
        Recipe(
            "雞胸肉花椰菜飯", false, 480, 42, 9, 57, setOf(POULTRY),
            listOf("雞胸肉" to "150 g", "花椰菜" to "150 g", "白飯" to "150 g", "橄欖油" to "5 ml"),
            "雞胸肉抹鹽和黑胡椒煎熟，花椰菜燙熟，配飯。",
        ),
        Recipe(
            "番茄炒蛋飯", false, 490, 20, 17, 64, setOf(EGG),
            listOf("雞蛋" to "2 顆", "番茄" to "200 g", "白飯" to "150 g", "蔥" to "10 g", "油" to "8 ml"),
            "蛋先炒起來，番茄炒軟再把蛋加回去，配飯。",
        ),
        Recipe(
            "鮭魚燙青菜飯", false, 540, 32, 21, 56, setOf(FISH),
            listOf("鮭魚" to "120 g", "青菜" to "200 g", "白飯" to "150 g", "檸檬" to "1/4 顆"),
            "鮭魚兩面煎熟，青菜燙熟，擠一點檸檬。",
        ),
        Recipe(
            "豬肉高麗菜炒飯", false, 530, 26, 17, 68, setOf(PORK, EGG),
            listOf("豬里肌肉" to "80 g", "高麗菜" to "150 g", "雞蛋" to "1 顆", "白飯" to "180 g", "油" to "8 ml"),
            "蛋和肉先炒熟，加高麗菜，最後下飯炒鬆。",
        ),
        Recipe(
            "麻婆豆腐飯", false, 520, 25, 18, 64, setOf(SOY, GLUTEN, PORK),
            listOf("板豆腐" to "200 g", "豬絞肉" to "50 g", "白飯" to "150 g", "豆瓣醬" to "10 g", "蔥" to "10 g"),
            "絞肉炒香加豆瓣醬和水，放豆腐煮 5 分鐘。",
        ),
        Recipe(
            "牛肉青椒飯", false, 530, 30, 18, 62, setOf(BEEF, SOY, GLUTEN),
            listOf("牛肉片" to "110 g", "青椒" to "100 g", "洋蔥" to "50 g", "白飯" to "150 g", "醬油" to "10 ml", "油" to "5 ml"),
            "牛肉用醬油醃 10 分鐘，大火快炒，加青椒洋蔥。",
        ),
        Recipe(
            "蝦仁蔬菜炒麵", false, 500, 30, 11, 70, setOf(CRUSTACEAN, GLUTEN),
            listOf("蝦仁" to "120 g", "油麵" to "200 g", "高麗菜" to "100 g", "紅蘿蔔" to "30 g", "油" to "5 ml"),
            "蔬菜炒軟，加蝦仁炒變色，再下麵拌炒。",
        ),
        Recipe(
            "雞腿蔬菜湯麵", false, 510, 33, 14, 63, setOf(POULTRY, GLUTEN),
            listOf("去骨雞腿" to "120 g", "麵條" to "80 g", "青菜" to "150 g", "香菇" to "30 g"),
            "雞腿切塊煮湯 15 分鐘，下麵和青菜。",
        ),
        Recipe(
            "毛豆蝦仁飯", false, 500, 37, 10, 65, setOf(SOY, CRUSTACEAN),
            listOf("蝦仁" to "120 g", "毛豆仁" to "80 g", "玉米粒" to "40 g", "白飯" to "140 g", "油" to "5 ml"),
            "毛豆燙熟，和蝦仁、玉米快炒，配飯。",
        ),
        Recipe(
            "香菇雞湯配飯", false, 450, 34, 11, 54, setOf(POULTRY),
            listOf("雞腿肉" to "130 g", "香菇" to "50 g", "薑" to "5 g", "青菜" to "150 g", "白飯" to "130 g"),
            "雞肉汆燙後和香菇、薑燉 30 分鐘，青菜另外燙。",
        ),
        Recipe(
            "鯖魚定食", false, 580, 30, 26, 56, setOf(FISH),
            listOf("鯖魚" to "120 g", "青菜" to "150 g", "白飯" to "150 g", "豆芽菜" to "80 g"),
            "鯖魚用烤箱或平底鍋煎熟，搭配兩樣燙青菜。",
        ),
        Recipe(
            "肉絲炒豆乾飯", false, 560, 33, 20, 62, setOf(PORK, SOY, GLUTEN),
            listOf("豬肉絲" to "70 g", "豆乾" to "80 g", "青椒" to "80 g", "白飯" to "150 g", "醬油" to "10 ml", "油" to "5 ml"),
            "豆乾先煎香，加肉絲和青椒炒熟。",
        ),
        Recipe(
            "親子丼", false, 560, 35, 16, 69, setOf(POULTRY, EGG, SOY, GLUTEN),
            listOf("雞腿肉" to "100 g", "雞蛋" to "2 顆", "洋蔥" to "80 g", "白飯" to "160 g", "醬油" to "15 ml"),
            "洋蔥和雞肉用醬油水煮熟，淋蛋液燜 30 秒。",
        ),
        Recipe(
            "番茄肉醬麵", false, 570, 30, 17, 74, setOf(BEEF, GLUTEN),
            listOf("義大利麵" to "85 g", "牛絞肉" to "90 g", "番茄" to "200 g", "洋蔥" to "50 g", "橄欖油" to "5 ml"),
            "洋蔥絞肉炒香，加番茄煮 15 分鐘，拌麵。",
        ),
        Recipe(
            "日式蔬菜豆腐鍋", false, 430, 25, 14, 51, setOf(SOY),
            listOf("板豆腐" to "200 g", "高麗菜" to "200 g", "香菇" to "50 g", "金針菇" to "80 g", "冬粉" to "40 g"),
            "全部放進鍋裡煮滾，冬粉最後放。",
        ),
        Recipe(
            "咖哩雞肉飯", false, 590, 34, 18, 73, setOf(POULTRY, GLUTEN, MILK),
            listOf("雞胸肉" to "120 g", "馬鈴薯" to "100 g", "紅蘿蔔" to "50 g", "洋蔥" to "50 g", "咖哩塊" to "20 g", "白飯" to "130 g"),
            "料炒香加水煮軟，放咖哩塊煮到濃稠。",
        ),
        Recipe(
            "香煎豆腐時蔬飯", false, 460, 21, 15, 60, setOf(SOY, GLUTEN),
            listOf("板豆腐" to "200 g", "花椰菜" to "100 g", "紅蘿蔔" to "30 g", "白飯" to "140 g", "醬油" to "10 ml", "油" to "6 ml"),
            "豆腐煎到金黃，蔬菜燙熟，淋一點醬油。",
        ),
        Recipe(
            "鷹嘴豆蔬菜咖哩", false, 520, 18, 14, 80, emptySet(),
            listOf("鷹嘴豆罐頭" to "120 g", "番茄" to "150 g", "洋蔥" to "50 g", "菠菜" to "80 g", "椰奶" to "40 ml", "白飯" to "130 g", "咖哩粉" to "5 g"),
            "洋蔥和咖哩粉炒香，加番茄、鷹嘴豆、椰奶煮 10 分鐘。",
        ),
        Recipe(
            "素炒三菇烏龍麵", false, 450, 16, 10, 74, setOf(GLUTEN, SOY),
            listOf("烏龍麵" to "200 g", "鴻喜菇" to "80 g", "香菇" to "50 g", "青江菜" to "100 g", "豆皮" to "20 g", "醬油" to "10 ml", "油" to "5 ml"),
            "菇類煎香，加豆皮、青菜和烏龍麵拌炒。",
        ),
        Recipe(
            "雞胸肉大沙拉", false, 420, 38, 15, 33, setOf(POULTRY, EGG),
            listOf("雞胸肉" to "130 g", "雞蛋" to "1 顆", "生菜" to "120 g", "玉米粒" to "50 g", "番茄" to "80 g", "地瓜" to "80 g", "橄欖油" to "6 ml"),
            "雞胸肉和蛋煮熟，和蔬菜、地瓜拌一點橄欖油。",
        ),
        Recipe(
            "蛤蜊絲瓜冬粉", false, 380, 20, 7, 59, setOf(MOLLUSK),
            listOf("蛤蜊" to "250 g", "絲瓜" to "250 g", "冬粉" to "50 g", "薑" to "5 g", "油" to "5 ml"),
            "薑爆香炒絲瓜，加蛤蜊和冬粉燜到開口。",
        ),
    )

    fun byName(name: String): Recipe? = all.firstOrNull { it.name == name }

    /** 冰箱裡的東西能做什麼：用到最多現有食材的排前面，至少要有一半的食材。 */
    fun fromPantry(pantry: List<String>, prefs: DietPrefs, limit: Int = 3): List<Pair<Recipe, List<String>>> =
        all.filter { it.allowed(prefs) }
            .map { r -> r to r.ingredients.map { it.first }.filterNot { i -> pantry.any { ShoppingList.sameItem(it, i) } } }
            .filter { (r, missing) -> missing.size * 2 <= r.ingredients.size }
            .sortedBy { it.second.size }
            .take(limit)
}
