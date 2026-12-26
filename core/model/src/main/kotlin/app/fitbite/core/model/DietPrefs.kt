package app.fitbite.core.model

/**
 * 食物裡可能含有的成分，用來判斷過敏原與飲食型態。
 * [token] 是 foods_common.csv 的 tags 欄與資料庫存的字。
 */
enum class FoodTag(val token: String, val labelZh: String) {
    MILK("奶", "牛奶／乳製品"),
    EGG("蛋", "蛋"),
    PEANUT("花生", "花生"),
    NUT("堅果", "堅果"),
    SESAME("芝麻", "芝麻"),
    SOY("豆", "大豆"),
    GLUTEN("麩", "麩質（小麥）"),
    CRUSTACEAN("蝦蟹", "蝦蟹"),
    MOLLUSK("軟體", "貝類／花枝"),
    FISH("魚", "魚"),
    MANGO("芒果", "芒果"),
    BEEF("牛", "牛肉"),
    PORK("豬", "豬肉"),
    POULTRY("禽", "雞鴨鵝"),
    LAMB("羊", "羊肉"),
    ALCOHOL("酒", "酒精"),
    ;

    companion object {
        fun parse(text: String?): Set<FoodTag> =
            text.orEmpty().split(';').mapNotNull { t -> entries.firstOrNull { it.token == t.trim() } }.toSet()

        fun format(tags: Set<FoodTag>): String = tags.joinToString(";") { it.token }
    }
}

enum class DietType(val labelZh: String, val excludes: Set<FoodTag>) {
    ANY("都吃", emptySet()),
    PESCO("海鮮素", MEATS),
    OVO_LACTO("蛋奶素", MEATS + SEAFOOD),
    VEGAN("全素", MEATS + SEAFOOD + FoodTag.MILK + FoodTag.EGG),
}

private val MEATS = setOf(FoodTag.BEEF, FoodTag.PORK, FoodTag.POULTRY, FoodTag.LAMB)
private val SEAFOOD = setOf(FoodTag.FISH, FoodTag.CRUSTACEAN, FoodTag.MOLLUSK)

/** 飲食偏好：飲食型態、過敏或不吃的成分、不喜歡的食物關鍵字。 */
data class DietPrefs(
    val type: DietType = DietType.ANY,
    val avoid: Set<FoodTag> = emptySet(),
    val dislikes: List<String> = emptyList(),
) {
    val excludedTags: Set<FoodTag> get() = type.excludes + avoid
    val isEmpty: Boolean get() = excludedTags.isEmpty() && dislikes.isEmpty()

    /** 「蛋奶素 · 不吃花生、蝦蟹 · 不喜歡香菜」 */
    val summary: String
        get() = listOfNotNull(
            type.labelZh.takeIf { type != DietType.ANY },
            avoid.takeIf { it.isNotEmpty() }?.sortedBy { it.ordinal }?.joinToString("、", prefix = "避開") { it.labelZh },
            dislikes.takeIf { it.isNotEmpty() }?.joinToString("、", prefix = "不喜歡"),
        ).joinToString(" · ")
}
