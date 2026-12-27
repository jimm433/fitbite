package app.fitbite.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import app.fitbite.core.designsystem.component.FormSheet
import app.fitbite.core.designsystem.component.NumberInputBox
import app.fitbite.core.designsystem.component.NutrientFields
import app.fitbite.core.designsystem.component.PrimaryButton
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.designsystem.component.SegmentedSelector
import app.fitbite.core.domain.BarcodeFood
import app.fitbite.core.domain.DiaryMath
import app.fitbite.core.domain.FoodBrand
import app.fitbite.core.domain.Portion
import app.fitbite.core.model.DayClock
import app.fitbite.core.model.Food
import app.fitbite.core.model.FoodSource
import app.fitbite.core.model.MealType
import app.fitbite.core.model.NutrientEdits
import app.fitbite.core.model.NutrientField
import app.fitbite.core.model.Nutrients
import app.fitbite.core.model.nutrientsPer100g
import kotlin.math.roundToInt

/** 選份量與餐別後加入今天的紀錄。 */
@Composable
fun AddFoodSheet(
    food: Food,
    initialGrams: Double = 100.0,
    initialMeal: MealType = DiaryMath.defaultMealType(DayClock.routineHour()),
    /** 上次記的花費，先幫忙填好。 */
    initialPrice: Int? = null,
    onDismiss: () -> Unit,
    /** [filled] 是資料裡沒有、使用者自己補的營養素（這個份量的量）。 */
    onAdd: (grams: Double, mealType: MealType, price: Int?, filled: Nutrients) -> Unit,
    /** 上次記這樣食物時的營養素（[initialGrams] 的量），資料裡沒有的先幫忙填好。 */
    initialNutrients: Nutrients = Nutrients(),
    isFavorite: Boolean = false,
    dietWarning: String? = null,
    onFavoriteChange: ((favorite: Boolean, grams: Double) -> Unit)? = null,
    /** 自己新增或掃條碼來的食物才能改內容。 */
    onEdit: (() -> Unit)? = null,
) {
    var gramsText by rememberSaveable(food.id) { mutableStateOf(Portion.input(initialGrams)) }
    var meal by rememberSaveable(food.id) { mutableStateOf(initialMeal) }
    var priceText by rememberSaveable(food.id) { mutableStateOf(initialPrice?.toString().orEmpty()) }
    val typed = gramsText.toDoubleOrNull()?.takeIf { it > 0 && it <= 3000 }
    // 沒改過份量就用原本的數字，不要被輸入框的小數位數四捨五入。
    val grams = if (gramsText == Portion.input(initialGrams)) initialGrams else typed
    val factor = (grams ?: 0.0) / 100.0
    val missing = NutrientField.missingIn(food.nutrientsPer100g)
    var edits by rememberSaveable(food.id) { mutableStateOf(NutrientEdits.NONE) }
    val base = (food.nutrientsPer100g * factor).orElse(initialNutrients * ((grams ?: initialGrams) / initialGrams))
    val nutrients = NutrientEdits.apply(edits, base)

    FormSheet(
        onDismiss = onDismiss,
        actions = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("${(food.kcalPer100g * factor).roundToInt()} 大卡", style = MaterialTheme.typography.headlineMedium)
                Column(horizontalAlignment = Alignment.End) {
                    val shown = nutrients ?: base
                    MacroText("蛋白質", shown.proteinG)
                    MacroText("碳水", shown.carbG)
                    MacroText("脂肪", shown.fatG)
                }
            }
            PrimaryButton(
                text = "加入${meal.labelZh}",
                enabled = grams != null && nutrients != null,
                onClick = {
                    if (grams != null && nutrients != null) {
                        onAdd(grams, meal, priceText.toDoubleOrNull()?.toInt()?.takeIf { p -> p in 1..100_000 }, nutrients)
                    }
                },
            )
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = food.nameZh, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                if (onFavoriteChange != null) {
                    IconButton(onClick = { onFavoriteChange(!isFavorite, grams ?: initialGrams) }) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = if (isFavorite) "取消收藏" else "收藏（記住這個份量）",
                            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        )
                    }
                }
            }
            val perServing = Portion.kcalPerServing(food)
            Text(
                text = if (perServing != null && food.servingG != null) {
                    "${Portion.describe(food, food.servingG!!)}約 $perServing 大卡"
                } else {
                    "每 100 g ${food.kcalPer100g.roundToInt()} 大卡"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (dietWarning != null) {
                Text(
                    text = "$dietWarning。這是依常見做法和名稱判斷的，請再確認一次。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel("份量")
            val options = Portion.options(food)
            ChipGroup(
                options = options.map { it to it.label },
                selected = options.filter { Portion.matches(it, grams) }.toSet(),
                onToggle = { gramsText = Portion.input(it.grams) },
                maxColumns = 5,
            )
            // 店家沒公布重量的只能選幾份。
            if (!food.byPortion) NumberInputBox(
                label = if (food.servingG != null && grams != null) Portion.describe(food, grams) else "或自己輸入",
                value = gramsText,
                onValueChange = { gramsText = it },
                unit = "g",
                placeholder = "100",
                isError = gramsText.isNotEmpty() && grams == null,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel("餐別")
            SegmentedSelector(
                options = MealType.entries.map { it to it.labelZh },
                selected = meal,
                onSelect = { meal = it },
            )
        }

        if (missing.isNotEmpty()) {
            NutrientFields(
                edits = edits,
                base = base,
                onEdits = { edits = it },
                fields = missing,
                title = "資料裡沒有的營養素（可不填）",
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

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = FoodBrand.of(food)?.sourceNote ?: when {
                    food.source == FoodSource.TFDA -> "資料來源：衛福部食藥署食品營養成分資料庫"
                    food.source == FoodSource.COMMON -> "資料來源：App 內建的一般估算，各家店會有差異"
                    food.category == BarcodeFood.CATEGORY -> "資料來源：掃條碼查到的，請對照包裝"
                    else -> "資料來源：你自己新增的"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (onEdit != null) TextButton(onClick = onEdit) { Text("修改") }
        }
    }
}

@Composable
private fun MacroText(label: String, grams: Double?) {
    val value = grams?.let { "%.1f g".format(it) } ?: "—"
    Text(
        text = "$label $value",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
