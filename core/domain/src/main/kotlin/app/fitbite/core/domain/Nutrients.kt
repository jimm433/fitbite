package app.fitbite.core.domain

import app.fitbite.core.model.DiaryEntry

/** 熱量以外的營養素，不知道的是 null，不能當成 0。 */
data class Nutrients(
    val proteinG: Double? = null,
    val carbG: Double? = null,
    val fatG: Double? = null,
    val sugarG: Double? = null,
    val fiberG: Double? = null,
    val sodiumMg: Double? = null,
)

/** 自己填營養素的欄位，順序就是畫面上的順序；前三個一定顯示，其他的可以收起來。 */
enum class NutrientField(val labelZh: String, val unit: String, val max: Double, val of: (Nutrients) -> Double?) {
    PROTEIN("蛋白質", "g", 1_000.0, { it.proteinG }),
    CARB("碳水", "g", 1_000.0, { it.carbG }),
    FAT("脂肪", "g", 1_000.0, { it.fatG }),
    SUGAR("糖", "g", 1_000.0, { it.sugarG }),
    FIBER("膳食纖維", "g", 1_000.0, { it.fiberG }),
    SODIUM("鈉", "mg", 20_000.0, { it.sodiumMg }),
    ;

    val isMacro: Boolean get() = ordinal < 3
}

/** 營養素輸入框的文字與數字互換；文字清單的順序和 [NutrientField] 相同，空白代表不知道。 */
object NutrientInput {
    fun texts(nutrients: Nutrients): List<String> =
        NutrientField.entries.map { f -> f.of(nutrients)?.let(Portion::input).orEmpty() }

    fun isValid(field: NutrientField, text: String): Boolean =
        text.isBlank() || text.toDoubleOrNull()?.let { it in 0.0..field.max } == true

    /** 有欄位填錯時回傳 null。沒改過的欄位沿用 [original] 的數字，不會被輸入框的小數位數四捨五入。 */
    fun parse(texts: List<String>, original: Nutrients = Nutrients()): Nutrients? {
        val shown = texts(original)
        val values = NutrientField.entries.map { f ->
            val text = texts[f.ordinal]
            if (!isValid(f, text)) return null
            if (text == shown[f.ordinal]) f.of(original) else text.toDoubleOrNull()
        }
        return Nutrients(values[0], values[1], values[2], values[3], values[4], values[5])
    }
}

val DiaryEntry.nutrients: Nutrients get() = Nutrients(proteinG, carbG, fatG, sugarG, fiberG, sodiumMg)

fun DiaryEntry.with(n: Nutrients): DiaryEntry =
    copy(proteinG = n.proteinG, carbG = n.carbG, fatG = n.fatG, sugarG = n.sugarG, fiberG = n.fiberG, sodiumMg = n.sodiumMg)
