package app.fitbite.feature.diary

import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.fitbite.core.designsystem.component.NumberInputBox
import app.fitbite.core.designsystem.component.PrimaryButton
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.designsystem.component.SegmentedSelector
import app.fitbite.core.domain.DiaryMath
import app.fitbite.core.model.DiaryEntry
import kotlin.math.roundToInt

/** 修改一筆紀錄的份量（或熱量）與餐別。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditEntrySheet(
    entry: DiaryEntry,
    onDismiss: () -> Unit,
    onSave: (DiaryEntry) -> Unit,
    onDelete: () -> Unit,
    /** 有一般份量的食物時，可以直接選「½／1／2 碗」。 */
    food: app.fitbite.core.model.Food? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val byGrams = entry.grams != null
    var amount by rememberSaveable(entry.id) {
        mutableStateOf(((if (byGrams) entry.grams else entry.kcal) ?: 0.0).roundToInt().toString())
    }
    var meal by rememberSaveable(entry.id) { mutableStateOf(entry.mealType) }
    var priceText by rememberSaveable(entry.id) { mutableStateOf(entry.price?.toString().orEmpty()) }
    val value = amount.toDoubleOrNull()?.takeIf { it > 0 && it <= 5000 }
    val preview = value?.let {
        DiaryMath.rescale(entry, if (byGrams) it else null, if (byGrams) null else it, meal).copy(price = priceText.toPrice())
    }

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
            Text(text = entry.name, style = MaterialTheme.typography.headlineSmall)
            NumberInputBox(
                label = if (byGrams) "份量" else "熱量",
                value = amount,
                onValueChange = { amount = it },
                unit = if (byGrams) "g" else "大卡",
                placeholder = "100",
                isError = amount.isNotEmpty() && value == null,
            )
            val servingFood = food?.takeIf { it.servingG != null }
            if (byGrams && servingFood != null) {
                value?.let {
                    Text(
                        text = app.fitbite.core.domain.Portion.describe(servingFood, it),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    app.fitbite.core.domain.Portion.options(servingFood).forEach { option ->
                        val selected = value == option.grams
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.small)
                                .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer)
                                .clickable { amount = option.grams.roundToInt().toString() }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("餐別")
                SegmentedSelector(
                    options = app.fitbite.core.model.MealType.entries.map { it to it.labelZh },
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
            preview?.let {
                Text(
                    text = "這份 ${it.kcal.roundToInt()} 大卡",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            PrimaryButton(text = "儲存", enabled = preview != null, onClick = { preview?.let(onSave) })
            TextButton(onClick = onDelete) {
                Text("刪除這筆", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
