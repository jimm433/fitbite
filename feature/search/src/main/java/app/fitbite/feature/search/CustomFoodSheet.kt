package app.fitbite.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import app.fitbite.core.designsystem.component.NumberInputBox
import app.fitbite.core.designsystem.component.FormSheet
import app.fitbite.core.designsystem.component.PrimaryButton
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.domain.Portion
import app.fitbite.core.model.Food
import app.fitbite.core.model.FoodSource

/**
 * 新增或修改自訂食物：照包裝上的營養標示填「每一份」的數字，存成每 100 g。
 * 存好後回傳食物與一份的克數；新增時直接接著加入紀錄。
 */
@Composable
fun CustomFoodSheet(
    initialName: String,
    onDismiss: () -> Unit,
    onSave: (food: Food, servingGrams: Double) -> Unit,
    /** 要修改的食物；沒有就是新增。 */
    editing: Food? = null,
) {
    val oldServing = editing?.servingG ?: 100.0
    fun perServing(per100: Double?): String = per100?.let { Portion.input(it * oldServing / 100) }.orEmpty()
    var name by rememberSaveable { mutableStateOf(editing?.nameZh ?: initialName) }
    var serving by rememberSaveable { mutableStateOf(if (editing == null) "" else Portion.input(oldServing)) }
    var kcal by rememberSaveable { mutableStateOf(perServing(editing?.kcalPer100g)) }
    var protein by rememberSaveable { mutableStateOf(perServing(editing?.proteinG)) }
    var carb by rememberSaveable { mutableStateOf(perServing(editing?.carbG)) }
    var fat by rememberSaveable { mutableStateOf(perServing(editing?.fatG)) }
    var sugar by rememberSaveable { mutableStateOf(perServing(editing?.sugarG)) }
    var fiber by rememberSaveable { mutableStateOf(perServing(editing?.fiberG)) }
    var sodium by rememberSaveable { mutableStateOf(perServing(editing?.sodiumMg)) }

    val servingG = serving.toDoubleOrNull()?.takeIf { it > 0 && it <= 3000 }
    val kcalV = kcal.toDoubleOrNull()?.takeIf { it >= 0 && it <= 5000 }
    val valid = name.isNotBlank() && servingG != null && kcalV != null

    FormSheet(
        onDismiss = onDismiss,
        actions = {
            PrimaryButton(
                text = if (editing == null) "儲存並記錄" else "儲存",
                enabled = valid,
                onClick = {
                    if (servingG == null || kcalV == null) return@PrimaryButton
                    val per100 = 100.0 / servingG
                    val food = Food(
                        id = editing?.id.orEmpty(),
                        nameZh = name.trim(),
                        alias = editing?.alias.orEmpty(),
                        nameEn = editing?.nameEn.orEmpty(),
                        category = "我的食物",
                        kcalPer100g = kcalV * per100,
                        proteinG = protein.toDoubleOrNull()?.times(per100),
                        fatG = fat.toDoubleOrNull()?.times(per100),
                        carbG = carb.toDoubleOrNull()?.times(per100),
                        sugarG = sugar.toDoubleOrNull()?.times(per100),
                        fiberG = fiber.toDoubleOrNull()?.times(per100),
                        sodiumMg = sodium.toDoubleOrNull()?.times(per100),
                        source = FoodSource.USER,
                        servingG = servingG,
                        servingUnit = editing?.servingUnit?.takeIf { it.isNotBlank() } ?: "份",
                    )
                    onSave(food, servingG)
                },
            )
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = if (editing == null) "新增自訂食物" else "修改自訂食物", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "照包裝上的營養標示填「每一份」的數字。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("名稱")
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
                                "例如：全家雞胸肉沙拉",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        inner()
                    }
                },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberInputBox("每份", serving, { serving = it }, "g", "100", Modifier.weight(1f))
            NumberInputBox("熱量", kcal, { kcal = it }, "大卡", "250", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberInputBox("蛋白質", protein, { protein = it }, "g", "—", Modifier.weight(1f))
            NumberInputBox("碳水", carb, { carb = it }, "g", "—", Modifier.weight(1f))
            NumberInputBox("脂肪", fat, { fat = it }, "g", "—", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberInputBox("糖", sugar, { sugar = it }, "g", "—", Modifier.weight(1f))
            NumberInputBox("膳食纖維", fiber, { fiber = it }, "g", "—", Modifier.weight(1f))
            NumberInputBox("鈉", sodium, { sodium = it }, "mg", "—", Modifier.weight(1f))
        }
    }
}
