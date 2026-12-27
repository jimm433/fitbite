package app.fitbite.feature.diary

import app.fitbite.core.designsystem.component.ChipGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.fitbite.core.designsystem.component.FormSheet
import app.fitbite.core.designsystem.component.PrimaryButton
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.designsystem.component.SegmentedSelector
import app.fitbite.core.domain.BrandMenu
import app.fitbite.core.domain.DiaryMath
import app.fitbite.core.domain.EatOutEstimator
import app.fitbite.core.domain.EatOutEstimator.Mode
import app.fitbite.core.domain.EatOutEstimator.SoupBase
import app.fitbite.core.model.DietPrefs
import app.fitbite.core.model.Food
import app.fitbite.core.model.MealType
import kotlin.math.roundToInt

/** 外食快選：照品牌點品項，或用份數估一整餐（滷味、鹽酥雞、火鍋…）。 */
@Composable
internal fun EatOutSheet(
    initialMeal: MealType,
    /** 超商、速食店與包裝食品，還沒讀好時是空的。 */
    brandFoods: List<Food>,
    diet: DietPrefs,
    onDismiss: () -> Unit,
    onAdd: (name: String, kcal: Double, meal: MealType, macros: DiaryMath.Macros) -> Unit,
    /** 選好的品項與各幾份，每一項記成一筆。 */
    onAddFoods: (items: List<Pair<Food, Int>>, meal: MealType) -> Unit,
) {
    var byBrand by rememberSaveable { mutableStateOf(true) }
    var order by rememberSaveable { mutableStateOf(mapOf<String, Int>()) }
    var mode by rememberSaveable { mutableStateOf(Mode.STORE) }
    var soup by rememberSaveable { mutableStateOf(SoupBase.CLEAR) }
    // 每種模式各自記份數，切換時不會互相清掉。
    var counts by rememberSaveable { mutableStateOf(mapOf<String, Int>()) }
    var meal by rememberSaveable { mutableStateOf(initialMeal) }
    val modeCounts = counts.filterKeys { it.startsWith("${mode.name}/") }
        .mapKeys { it.key.substringAfter('/') }
    val total = remember(brandFoods, order) { BrandMenu.total(brandFoods, order) }
    val kcal = if (byBrand) total.kcal else EatOutEstimator.kcal(mode, modeCounts, soup)
    val macros = if (byBrand) total.macros else EatOutEstimator.macros(mode, modeCounts, soup)
    val partial = if (byBrand) total.partial else DiaryMath.PartialMacros()
    val picked = if (byBrand) total.count > 0 else kcal > 0

    FormSheet(
        onDismiss = onDismiss,
        actions = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (byBrand) "$kcal 大卡" + (if (picked) "（${total.count} 份）" else "") else "約 $kcal 大卡",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = if (!picked) "選你吃了哪些、各幾份" else "蛋白質 ${DiaryMath.amount(macros.proteinG.roundToInt(), partial.protein)} g · 碳水 ${DiaryMath.amount(macros.carbG.roundToInt(), partial.carb)} g · 脂肪 ${DiaryMath.amount(macros.fatG.roundToInt(), partial.fat)} g",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            PrimaryButton(
                text = "加入${meal.labelZh}",
                enabled = picked,
                onClick = {
                    if (byBrand) {
                        onAddFoods(brandFoods.mapNotNull { f -> order[f.id]?.takeIf { it > 0 }?.let { f to it } }, meal)
                    } else {
                        onAdd(EatOutEstimator.name(mode, modeCounts, soup), kcal.toDouble(), meal, macros)
                    }
                },
            )
        },
    ) {
        Text(text = "外食快選", style = MaterialTheme.typography.headlineSmall)
        SegmentedSelector(listOf(true to "品牌品項", false to "估算一餐"), byBrand, { byBrand = it })
        if (byBrand) {
            BrandMenuPicker(brandFoods, order, diet) { food, n -> order = if (n > 0) order + (food.id to n) else order - food.id }
        } else {
            Estimate(mode, { mode = it }, soup, { soup = it }, counts, { counts = it })
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("餐別")
            SegmentedSelector(MealType.entries.map { it to it.labelZh }, meal, { meal = it })
        }
        if (!byBrand) {
            Text(
                text = "份量依一般店家估算。偶爾吃一頓沒關係，下一餐清淡一點就好。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** 選種類與份數；[counts] 的 key 是「種類/品項」。 */
@Composable
private fun Estimate(
    mode: Mode,
    onMode: (Mode) -> Unit,
    soup: SoupBase,
    onSoup: (SoupBase) -> Unit,
    counts: Map<String, Int>,
    onCounts: (Map<String, Int>) -> Unit,
) {
    SegmentedSelector(Mode.entries.map { it to it.label }, mode, onMode)

    if (mode == Mode.HOTPOT) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("湯底")
            ChipGroup(SoupBase.entries.map { it to it.label }, setOf(soup), onSoup)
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
                // 沒選的只留「＋」，選了哪些一眼就看得出來。
                if (n > 0) {
                    OutlinedButton(onClick = { onCounts(counts + (key to n - 1)) }) { Text("−") }
                    Text(
                        "$n",
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(min = 36.dp),
                    )
                }
                OutlinedButton(onClick = { onCounts(counts + (key to (n + 1).coerceAtMost(20))) }) { Text("+") }
            }
        }
    }
}
