package app.fitbite.feature.diary

import app.fitbite.core.designsystem.component.ChipGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import app.fitbite.core.designsystem.component.FormSheet
import app.fitbite.core.designsystem.component.PrimaryButton
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.designsystem.component.SegmentedSelector
import app.fitbite.core.domain.DiaryMath
import app.fitbite.core.domain.DrinkCalculator
import app.fitbite.core.domain.DrinkCalculator.Base
import app.fitbite.core.domain.DrinkCalculator.Ice
import app.fitbite.core.domain.DrinkCalculator.Size
import app.fitbite.core.domain.DrinkCalculator.Sugar
import app.fitbite.core.domain.DrinkCalculator.Topping
import app.fitbite.core.model.MealType

/** 手搖飲計算器：選飲料、杯量、甜度、冰塊與配料，估算熱量後記錄。 */
@Composable
internal fun DrinkSheet(
    initialMeal: MealType,
    onDismiss: () -> Unit,
    onAdd: (name: String, kcal: Double, meal: MealType, macros: DiaryMath.Macros) -> Unit,
) {
    var base by rememberSaveable { mutableStateOf(Base.MILK_TEA) }
    var size by rememberSaveable { mutableStateOf(Size.LARGE) }
    var sugar by rememberSaveable { mutableStateOf(Sugar.HALF) }
    var ice by rememberSaveable { mutableStateOf(Ice.LESS) }
    var toppings by rememberSaveable { mutableStateOf(emptySet<Topping>()) }
    var meal by rememberSaveable { mutableStateOf(initialMeal) }
    val kcal = DrinkCalculator.kcal(base, sugar, ice, size, toppings)
    val name = DrinkCalculator.name(base, sugar, ice, size, toppings)

    FormSheet(
        onDismiss = onDismiss,
        actions = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = "約 $kcal 大卡", style = MaterialTheme.typography.headlineMedium)
                Text(name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            PrimaryButton(
                text = "加入${meal.labelZh}",
                onClick = { onAdd(name, kcal.toDouble(), meal, DrinkCalculator.macros(base, sugar, ice, size, toppings)) },
            )
        },
    ) {
        Text(text = "手搖飲計算器", style = MaterialTheme.typography.headlineSmall)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("飲料")
            ChipGroup(Base.entries.map { it to it.label }, setOf(base), { base = it })
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("杯量")
            SegmentedSelector(Size.entries.map { it to it.label }, size, { size = it })
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("甜度")
            SegmentedSelector(Sugar.entries.map { it to it.label }, sugar, { sugar = it })
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("冰塊")
            SegmentedSelector(Ice.entries.map { it to it.label }, ice, { ice = it })
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("加料（可複選）")
            ChipGroup(
                options = Topping.entries.map { it to "${it.label} +${it.kcal}" },
                selected = toppings,
                onToggle = { toppings = if (it in toppings) toppings - it else toppings + it },
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("餐別")
            SegmentedSelector(MealType.entries.map { it to it.labelZh }, meal, { meal = it })
        }

        Text(
            text = "依一般連鎖店估算，各店會有差異。想少一點，先從降一級甜度開始就好。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
