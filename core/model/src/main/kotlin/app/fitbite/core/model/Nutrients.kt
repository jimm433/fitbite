package app.fitbite.core.model

import kotlin.math.roundToInt

/** 熱量以外的營養素，不知道的是 null，不能當成 0。 */
data class Nutrients(
    val proteinG: Double? = null,
    val carbG: Double? = null,
    val fatG: Double? = null,
    val sugarG: Double? = null,
    val fiberG: Double? = null,
    val sodiumMg: Double? = null,
) {
    operator fun times(factor: Double) = Nutrients(
        proteinG?.times(factor), carbG?.times(factor), fatG?.times(factor),
        sugarG?.times(factor), fiberG?.times(factor), sodiumMg?.times(factor),
    )

    /** 不知道的用 [other] 補上，已經知道的不變。 */
    fun orElse(other: Nutrients) = Nutrients(
        proteinG ?: other.proteinG, carbG ?: other.carbG, fatG ?: other.fatG,
        sugarG ?: other.sugarG, fiberG ?: other.fiberG, sodiumMg ?: other.sodiumMg,
    )
}

val Food.nutrientsPer100g: Nutrients get() = Nutrients(proteinG, carbG, fatG, sugarG, fiberG, sodiumMg)

val DiaryEntry.nutrients: Nutrients get() = Nutrients(proteinG, carbG, fatG, sugarG, fiberG, sodiumMg)

fun DiaryEntry.with(n: Nutrients): DiaryEntry =
    copy(proteinG = n.proteinG, carbG = n.carbG, fatG = n.fatG, sugarG = n.sugarG, fiberG = n.fiberG, sodiumMg = n.sodiumMg)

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

    fun isValid(text: String): Boolean = text.isBlank() || text.toDoubleOrNull()?.let { it in 0.0..max } == true

    companion object {
        /** 任何一份資料缺的欄位；三大營養素都齊全時不必請人補填，回傳空的。 */
        fun missingIn(vararg known: Nutrients): List<NutrientField> =
            entries.filter { f -> known.any { f.of(it) == null } }.takeIf { list -> list.any { it.isMacro } }.orEmpty()
    }
}

/** 使用者在營養素欄位裡打的字；順序和 [NutrientField] 相同，null 代表沒動過、空白代表不知道。 */
object NutrientEdits {
    val NONE: List<String?> = ArrayList<String?>().apply { repeat(NutrientField.entries.size) { add(null) } }

    fun edit(edits: List<String?>, field: NutrientField, text: String): List<String?> =
        edits.mapIndexed { i, old -> if (i == field.ordinal) text else old }

    /** 欄位裡要顯示的文字：沒動過的顯示 [base] 的數字。 */
    fun text(edits: List<String?>, field: NutrientField, base: Nutrients): String =
        edits[field.ordinal] ?: field.of(base)?.let(::inputText).orEmpty()

    /** 有欄位填錯時回傳 null。沒改過的沿用 [base] 的數字，不會被輸入框的小數位數四捨五入。 */
    fun apply(edits: List<String?>, base: Nutrients): Nutrients? {
        val values = NutrientField.entries.map { f ->
            val text = edits[f.ordinal]
            when {
                text == null || text == text(NONE, f, base) -> f.of(base)
                !f.isValid(text) -> return null
                else -> text.toDoubleOrNull()
            }
        }
        return Nutrients(values[0], values[1], values[2], values[3], values[4], values[5])
    }
}

/** 填進輸入框的數字：最多一位小數，整數不帶小數點。 */
fun inputText(value: Double): String {
    val tenths = (value * 10).roundToInt()
    return if (tenths % 10 == 0) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"
}
