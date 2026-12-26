package app.fitbite.feature.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import app.fitbite.core.designsystem.component.PillButton
import app.fitbite.core.domain.NextMeal

/** 推薦的第一個選擇：先看外食，再看食材，最後是便利商店。 */
private fun NextMeal.Plan.topPick(): Pair<String, String>? =
    eatOut.firstOrNull()?.let { it.food.nameZh to "1 ${it.unit}約 ${it.kcal} 大卡" }
        ?: suggestions.firstOrNull()?.let { it.label to "${it.grams} g 約 ${it.kcal} 大卡" }
        ?: storeCombos.firstOrNull()?.let { it.label to "約 ${it.kcal} 大卡" }

/** 下一餐建議：平常只給一個選擇，想多看再展開。 */
@Composable
internal fun NextMealCard(plan: NextMeal.Plan?, dietSummary: String, onShuffle: () -> Unit, onOpenPlanner: () -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val pick = plan?.topPick()
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 6.dp)) {
            if (plan == null || pick == null) {
                Text(
                    text = if (dietSummary.isEmpty()) "記錄幾餐之後，這裡會依剩餘熱量推薦吃什麼。" else "符合偏好的選擇不多，可以按「＋」找找看。",
                    style = MaterialTheme.typography.bodyMedium,
                )
                TextButton(onClick = onOpenPlanner) { Text("排一週的三餐") }
                return@Column
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(if (plan.light) "想吃點東西的話" else "下一餐可以吃", style = MaterialTheme.typography.bodyMedium)
                    Text(pick.first, style = MaterialTheme.typography.titleLarge)
                    Text(pick.second, style = MaterialTheme.typography.bodyMedium)
                }
                PillButton("換一批", onShuffle, filled = true, modifier = Modifier.padding(end = 8.dp))
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 12.dp, end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (dietSummary.isNotEmpty()) {
                        Text(text = "已依你的偏好挑選：$dietSummary", style = MaterialTheme.typography.labelMedium)
                    }
                    Text(
                        text = buildString {
                            append("這餐大約 ${plan.mealBudgetKcal} 大卡")
                            if (plan.proteinGapG > 10 && !plan.light) append("，蛋白質今天還差 ${plan.proteinGapG} g")
                            append("。可以從這些開始：")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    plan.suggestions.forEach { s ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = s.label,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${s.grams} g · ${s.kcal} 大卡 · 蛋白質 ${s.proteinG} g",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                    if (plan.eatOut.isNotEmpty()) {
                        Text(text = "外食的話可以點：", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                        plan.eatOut.forEach { e ->
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(text = e.food.nameZh, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                Text(
                                    text = "1 ${e.unit} · ${e.kcal} 大卡 · 蛋白質 ${e.proteinG} g",
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }
                    if (plan.storeCombos.isNotEmpty()) {
                        Text(text = "只有便利商店的話：", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                        plan.storeCombos.forEach { c ->
                            Column {
                                Text(text = c.label, style = MaterialTheme.typography.bodyLarge)
                                Text(text = "${c.kcal} 大卡 · 蛋白質 ${c.proteinG} g", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
            Row {
                TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "收起" else "看更多選擇") }
                TextButton(onClick = onOpenPlanner) { Text("排一週的三餐") }
            }
        }
    }
}
