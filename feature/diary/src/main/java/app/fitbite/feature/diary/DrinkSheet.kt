package app.fitbite.feature.diary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.fitbite.core.designsystem.component.PrimaryButton
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.designsystem.component.SegmentedSelector
import app.fitbite.core.domain.DrinkCalculator
import app.fitbite.core.domain.DrinkCalculator.Base
import app.fitbite.core.domain.DrinkCalculator.Ice
import app.fitbite.core.domain.DrinkCalculator.Size
import app.fitbite.core.domain.DrinkCalculator.Sugar
import app.fitbite.core.domain.DrinkCalculator.Topping
import app.fitbite.core.model.MealType

/** 手搖飲計算器：選飲料、杯量、甜度、冰塊與配料，估算熱量後記錄。 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun DrinkSheet(
    initialMeal: MealType,
    onDismiss: () -> Unit,
    onAdd: (name: String, kcal: Double, meal: MealType) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var base by rememberSaveable { mutableStateOf(Base.MILK_TEA) }
    var size by rememberSaveable { mutableStateOf(Size.LARGE) }
    var sugar by rememberSaveable { mutableStateOf(Sugar.HALF) }
    var ice by rememberSaveable { mutableStateOf(Ice.LESS) }
    var toppings by rememberSaveable { mutableStateOf(emptySet<Topping>()) }
    var meal by rememberSaveable { mutableStateOf(initialMeal) }
    val kcal = DrinkCalculator.kcal(base, sugar, ice, size, toppings)
    val name = DrinkCalculator.name(base, sugar, ice, size, toppings)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text(text = "手搖飲計算器", style = MaterialTheme.typography.headlineSmall)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("飲料")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Base.entries.forEach { b ->
                        FilterChip(selected = base == b, onClick = { base = b }, label = { Text(b.label) })
                    }
                }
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
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Topping.entries.forEach { t ->
                        FilterChip(
                            selected = t in toppings,
                            onClick = { toppings = if (t in toppings) toppings - t else toppings + t },
                            label = { Text("${t.label} +${t.kcal}") },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = "約 $kcal 大卡", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "$name\n依一般連鎖店估算，各店會有差異。想少一點，先從降一級甜度開始就好。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("餐別")
                SegmentedSelector(MealType.entries.map { it to it.labelZh }, meal, { meal = it })
            }

            PrimaryButton(
                text = "加入${meal.labelZh}",
                onClick = { onAdd(name, kcal.toDouble(), meal) },
            )
        }
    }
}
