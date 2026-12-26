package app.fitbite.feature.diary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.fitbite.core.designsystem.component.PrimaryButton
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.designsystem.component.SegmentedSelector
import app.fitbite.core.domain.DiaryMath
import app.fitbite.core.domain.EatOutEstimator
import app.fitbite.core.domain.EatOutEstimator.Mode
import app.fitbite.core.domain.EatOutEstimator.SoupBase
import app.fitbite.core.model.MealType
import kotlin.math.roundToInt

/** 滷味、鹽酥雞、超商、火鍋等外食模式：用份數快速估算一整餐的熱量。 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun EatOutSheet(
    initialMeal: MealType,
    onDismiss: () -> Unit,
    onAdd: (name: String, kcal: Double, meal: MealType, macros: DiaryMath.Macros) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var mode by rememberSaveable { mutableStateOf(Mode.STORE) }
    var soup by rememberSaveable { mutableStateOf(SoupBase.CLEAR) }
    // 每種模式各自記份數，切換時不會互相清掉。
    var counts by rememberSaveable { mutableStateOf(mapOf<String, Int>()) }
    var meal by rememberSaveable { mutableStateOf(initialMeal) }
    val modeCounts = counts.filterKeys { it.startsWith("${mode.name}/") }
        .mapKeys { it.key.substringAfter('/') }
    val kcal = EatOutEstimator.kcal(mode, modeCounts, soup)
    val name = EatOutEstimator.name(mode, modeCounts, soup)
    val macros = EatOutEstimator.macros(mode, modeCounts, soup)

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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(text = "外食估算", style = MaterialTheme.typography.headlineSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Mode.entries.forEach { m ->
                    FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m.label) })
                }
            }

            if (mode == Mode.HOTPOT) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("湯底")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SoupBase.entries.forEach { s ->
                            FilterChip(selected = soup == s, onClick = { soup = s }, label = { Text(s.label) })
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SectionLabel("吃了幾份")
                mode.items.forEach { item ->
                    val key = "${mode.name}/${item.key}"
                    val n = counts[key] ?: 0
                    val per = if (mode == Mode.HOTPOT && item.key == "soup") soup.kcalPerBowl else item.kcal
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.label, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "1 ${item.unit} 約 $per 大卡",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        OutlinedButton(
                            onClick = { counts = counts + (key to (n - 1).coerceAtLeast(0)) },
                            enabled = n > 0,
                        ) { Text("−") }
                        Text(
                            "$n",
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(min = 36.dp),
                        )
                        OutlinedButton(onClick = { counts = counts + (key to (n + 1).coerceAtMost(20)) }) { Text("+") }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = "約 $kcal 大卡", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "蛋白質 ${macros.proteinG.roundToInt()} g · 碳水 ${macros.carbG.roundToInt()} g · 脂肪 ${macros.fatG.roundToInt()} g",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "$name\n份量依一般店家估算。偶爾吃一頓沒關係，下一餐清淡一點就好。",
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
                enabled = kcal > 0,
                onClick = { onAdd(name, kcal.toDouble(), meal, macros) },
            )
        }
    }
}
