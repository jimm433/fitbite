package app.fitbite.feature.search

import app.fitbite.core.model.DayClock
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import app.fitbite.core.designsystem.component.NumberInputBox
import app.fitbite.core.designsystem.component.PrimaryButton
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.designsystem.component.SegmentedSelector
import app.fitbite.core.domain.DiaryMath
import app.fitbite.core.domain.Portion
import app.fitbite.core.model.Food
import app.fitbite.core.model.FoodSource
import app.fitbite.core.model.MealType
import kotlin.math.roundToInt

/** 選份量與餐別後加入今天的紀錄。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddFoodSheet(
    food: Food,
    initialGrams: Double = 100.0,
    initialMeal: MealType = DiaryMath.defaultMealType(DayClock.routineHour()),
    onDismiss: () -> Unit,
    onAdd: (grams: Double, mealType: MealType, price: Int?) -> Unit,
    isFavorite: Boolean = false,
    dietWarning: String? = null,
    onFavoriteChange: ((favorite: Boolean, grams: Double) -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var gramsText by rememberSaveable(food.id) { mutableStateOf(initialGrams.cleanGrams()) }
    var meal by rememberSaveable(food.id) { mutableStateOf(initialMeal) }
    var priceText by rememberSaveable(food.id) { mutableStateOf("") }
    val grams = gramsText.toDoubleOrNull()?.takeIf { it > 0 && it <= 3000 }
    val factor = (grams ?: 0.0) / 100.0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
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
                        text = "⚠️ $dietWarning。這是依常見做法和名稱判斷的，請再確認一次。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Text(
                    text = when (food.source) {
                        FoodSource.TFDA -> "資料來源：衛福部食藥署食品營養成分資料庫"
                        FoodSource.COMMON -> "資料來源：App 內建的一般估算，各家店會有差異"
                        FoodSource.USER -> "資料來源：你自己新增的"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NumberInputBox(
                    label = "份量",
                    value = gramsText,
                    onValueChange = { gramsText = it },
                    unit = "g",
                    placeholder = "100",
                    isError = gramsText.isNotEmpty() && grams == null,
                )
                if (food.servingG != null && grams != null) {
                    Text(
                        text = Portion.describe(food, grams),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Portion.options(food).forEach { option ->
                        val selected = grams == option.grams
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.small)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceContainer,
                                )
                                .clickable { gramsText = option.grams.cleanGrams() }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        )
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column {
                    SectionLabel("這份熱量")
                    Text(
                        text = "${(food.kcalPer100g * factor).roundToInt()} 大卡",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    MacroText("蛋白質", food.proteinG, factor)
                    MacroText("碳水", food.carbG, factor)
                    MacroText("脂肪", food.fatG, factor)
                }
            }

            PrimaryButton(
                text = "加入${meal.labelZh}",
                enabled = grams != null,
                onClick = { grams?.let { onAdd(it, meal, priceText.toDoubleOrNull()?.toInt()?.takeIf { p -> p in 1..100_000 }) } },
            )
        }
    }
}

@Composable
private fun MacroText(label: String, per100: Double?, factor: Double) {
    val value = per100?.let { "%.1f g".format(it * factor) } ?: "—"
    Text(
        text = "$label $value",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private fun Double.cleanGrams(): String = if (this % 1.0 == 0.0) toInt().toString() else toString()
