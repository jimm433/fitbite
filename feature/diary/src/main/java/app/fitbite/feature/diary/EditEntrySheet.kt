package app.fitbite.feature.diary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.fitbite.core.designsystem.component.ChipGroup
import app.fitbite.core.designsystem.component.NumberInputBox
import app.fitbite.core.designsystem.component.NutrientFields
import app.fitbite.core.designsystem.component.FormSheet
import app.fitbite.core.designsystem.component.PrimaryButton
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.designsystem.component.SegmentedSelector
import app.fitbite.core.domain.DiaryMath
import app.fitbite.core.domain.Portion
import app.fitbite.core.model.DiaryEntry
import app.fitbite.core.model.MealType
import app.fitbite.core.model.NutrientEdits
import app.fitbite.core.model.NutrientField
import app.fitbite.core.model.Nutrients
import app.fitbite.core.model.nutrients
import app.fitbite.core.model.nutrientsPer100g
import app.fitbite.core.model.with
import kotlin.math.roundToInt

/** 修改一筆紀錄的份量（或熱量）與餐別。 */
@Composable
fun EditEntrySheet(
    entry: DiaryEntry,
    onDismiss: () -> Unit,
    onSave: (DiaryEntry) -> Unit,
    onDelete: () -> Unit,
    /** 有一般份量的食物時，可以直接選「½／1／2 碗」。 */
    food: app.fitbite.core.model.Food? = null,
) {
    val byGrams = entry.grams != null
    val original = if (byGrams) Portion.input(entry.grams ?: 0.0) else entry.kcal.roundToInt().toString()
    var amount by rememberSaveable(entry.id) {
        mutableStateOf(original)
    }
    var meal by rememberSaveable(entry.id) { mutableStateOf(entry.mealType) }
    var priceText by rememberSaveable(entry.id) { mutableStateOf(entry.price?.toString().orEmpty()) }
    // 份量沒改就用原本的數字，只改餐別或花費時熱量才不會跟著變。
    val value = if (amount == original) (if (byGrams) entry.grams else entry.kcal) else amount.toDoubleOrNull()?.takeIf { it > 0 && it <= 5000 }
    var edits by rememberSaveable(entry.id) { mutableStateOf(NutrientEdits.NONE) }
    // 沒有克數的（自己輸入熱量、外食估算）改熱量時，營養素不會自己變；按「一起調整」才等比例換算。
    var scaledKcal by rememberSaveable(entry.id) { mutableStateOf<Double?>(null) }
    val base = when {
        value == null -> entry
        byGrams -> DiaryMath.rescale(entry, value, null, meal)
        else -> scaledKcal?.let { DiaryMath.rescale(entry, null, it, meal) } ?: entry
    }
    // 有克數的只補資料裡沒有的（店家沒公布）；補過的下次還能改。
    val fields = if (byGrams) NutrientField.missingIn(entry.nutrients, food?.nutrientsPer100g ?: entry.nutrients) else NutrientField.entries
    val nutrients = NutrientEdits.apply(edits, base.nutrients)
    val preview = if (value == null || nutrients == null) null else {
        base.copy(mealType = meal, kcal = if (byGrams) base.kcal else value, price = priceText.toPrice()).with(nutrients)
    }

    FormSheet(
        onDismiss = onDismiss,
        actions = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = value?.let { if (byGrams) base.kcal else it }?.let { "${it.roundToInt()} 大卡" } ?: "—",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onDelete) { Text("刪除這筆", color = MaterialTheme.colorScheme.error) }
            }
            PrimaryButton(text = "儲存", enabled = preview != null, onClick = { preview?.let(onSave) })
        },
    ) {
        Text(text = entry.name, style = MaterialTheme.typography.headlineSmall)
        val servingFood = food?.takeIf { it.servingG != null }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (byGrams && servingFood != null) {
                SectionLabel("份量")
                val options = Portion.options(servingFood)
                ChipGroup(
                    options = options.map { it to it.label },
                    selected = options.filter { Portion.matches(it, value) }.toSet(),
                    onToggle = { amount = Portion.input(it.grams) },
                )
            }
            // 店家沒公布重量的只能選幾份。
            if (servingFood?.byPortion != true) NumberInputBox(
                label = when {
                    !byGrams -> "熱量"
                    servingFood != null && value != null -> Portion.describe(servingFood, value)
                    else -> "份量"
                },
                value = amount,
                onValueChange = { amount = it },
                unit = if (byGrams) "g" else "大卡",
                placeholder = "100",
                isError = amount.isNotEmpty() && value == null,
            )
        }
        if (fields.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                NutrientFields(
                    edits = edits,
                    base = base.nutrients,
                    onEdits = { edits = it },
                    fields = fields,
                    title = if (byGrams) "資料裡沒有的營養素（可不填）" else "營養素（可不填，沒填的當作不知道）",
                )
                val hasNutrients = entry.nutrients != Nutrients()
                if (!byGrams && hasNutrients && value != null && entry.kcal > 0 && value != (scaledKcal ?: entry.kcal)) {
                    TextButton(onClick = {
                        scaledKcal = value
                        edits = NutrientEdits.NONE
                    }) { Text("營養素跟著熱量一起調整") }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel("餐別")
            SegmentedSelector(
                options = MealType.entries.map { it to it.labelZh },
                selected = meal,
                onSelect = { meal = it },
            )
        }
        NumberInputBox(
            label = "花費（可不填）",
            value = priceText,
            onValueChange = { priceText = it },
            unit = "元",
            placeholder = "80",
            isError = priceText.isNotEmpty() && priceText.toDoubleOrNull() == null,
        )
    }
}
