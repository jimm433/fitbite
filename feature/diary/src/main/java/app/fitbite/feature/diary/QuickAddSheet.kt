package app.fitbite.feature.diary

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import app.fitbite.core.designsystem.component.NumberInputBox
import app.fitbite.core.designsystem.component.NutrientFields
import app.fitbite.core.designsystem.component.FormSheet
import app.fitbite.core.designsystem.component.PrimaryButton
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.designsystem.component.SegmentedSelector
import app.fitbite.core.model.MealType
import app.fitbite.core.model.NutrientEdits
import app.fitbite.core.model.Nutrients

/** 花費欄位轉成元；空白、0 或不合理的數字當作沒填。 */
internal fun String.toPrice(): Int? = toDoubleOrNull()?.toInt()?.takeIf { it in 1..100_000 }

/** 不查資料庫，直接輸入名稱與熱量，例如外食或包裝食品；知道營養素的話也可以填。 */
@Composable
fun QuickAddSheet(
    initialMeal: MealType,
    onDismiss: () -> Unit,
    onAdd: (name: String, kcal: Double, meal: MealType, price: Int?, nutrients: Nutrients) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var kcalText by rememberSaveable { mutableStateOf("") }
    var priceText by rememberSaveable { mutableStateOf("") }
    var meal by rememberSaveable { mutableStateOf(initialMeal) }
    var nutrientEdits by rememberSaveable { mutableStateOf(NutrientEdits.NONE) }
    val nutrients = NutrientEdits.apply(nutrientEdits, Nutrients())
    val kcal = kcalText.toDoubleOrNull()?.takeIf { it > 0 && it <= 5000 }

    FormSheet(
        onDismiss = onDismiss,
        actions = {
            PrimaryButton(
                text = "加入${meal.labelZh}",
                enabled = kcal != null && nutrients != null,
                onClick = { if (kcal != null && nutrients != null) onAdd(name.trim(), kcal, meal, priceText.toPrice(), nutrients) },
            )
        },
    ) {
        Text(text = "快速輸入熱量", style = MaterialTheme.typography.headlineSmall)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("名稱（可不填）")
            BasicTextField(
                value = name,
                onValueChange = { name = it.take(40) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
                decorationBox = { inner ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.medium)
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (name.isEmpty()) {
                            Text(
                                text = "例如：便利商店飯糰",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        inner()
                    }
                },
            )
        }

        NumberInputBox(
            label = "熱量",
            value = kcalText,
            onValueChange = { kcalText = it },
            unit = "大卡",
            placeholder = "350",
            isError = kcalText.isNotEmpty() && kcal == null,
        )

        NutrientFields(nutrientEdits, base = Nutrients(), onEdits = { nutrientEdits = it })

        NumberInputBox(
            label = "花費（可不填）",
            value = priceText,
            onValueChange = { priceText = it },
            unit = "元",
            placeholder = "80",
            isError = priceText.isNotEmpty() && priceText.toDoubleOrNull() == null,
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel("餐別")
            SegmentedSelector(
                options = MealType.entries.map { it to it.labelZh },
                selected = meal,
                onSelect = { meal = it },
            )
        }
    }
}
