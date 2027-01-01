package app.fitbite.feature.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.fitbite.core.data.PlanEntry
import app.fitbite.core.designsystem.component.AddButton
import app.fitbite.core.designsystem.component.BentoCell
import app.fitbite.core.domain.Fasting
import app.fitbite.core.domain.NextMeal

/** 一個推薦：名稱、份量說明，和按「＋」時要記下的東西。 */
private data class Choice(val name: String, val detail: String, val picks: List<MealPick>)

private fun NextMeal.EatOut.choice() =
    Choice(food.nameZh, "1 $unit · $kcal 大卡 · 蛋白質 $proteinG g", listOf(pick()))

private fun NextMeal.EatOut.pick() = MealPick(food, food.servingG ?: 100.0)

private fun NextMeal.Suggestion.choice() =
    Choice(label, "$grams g · $kcal 大卡 · 蛋白質 $proteinG g", listOf(MealPick(food, grams.toDouble())))

private fun NextMeal.StoreCombo.choice() =
    Choice(label, "$kcal 大卡 · 蛋白質 $proteinG g", items.map { it.pick() })

/** 下一餐建議：平常只給一個選擇，想多看再展開；每一個都能按「＋」直接記下來。 */
@Composable
internal fun NextMealCell(
    plan: NextMeal.Plan?,
    planned: PlanEntry?,
    dietSummary: String,
    onShuffle: () -> Unit,
    onOpenPlanner: () -> Unit,
    onLog: (List<MealPick>, String) -> Unit,
    onEatPlanned: (PlanEntry) -> Unit,
    color: Color,
    fasting: Fasting.Now? = null,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val eatOut = plan?.eatOut.orEmpty().map { it.choice() }
    val simple = plan?.suggestions.orEmpty().map { it.choice() }
    val store = plan?.storeCombos.orEmpty().map { it.choice() }
    // 先看外食，再看食材，最後是便利商店。
    val top = eatOut.firstOrNull() ?: simple.firstOrNull() ?: store.firstOrNull()
    val mealName = plan?.meal?.labelZh
    // 還沒到可以吃的時間，就說幾點之後；真的餓了也照樣推薦。
    val opensAt = fasting?.takeIf { it.phase == Fasting.Phase.FASTING }?.let { Fasting.clock(it.plan.open) }
    BentoCell(modifier = Modifier.fillMaxWidth(), color = color) {
        Column(modifier = Modifier.padding(start = 18.dp, end = 10.dp, top = 12.dp, bottom = 2.dp)) {
            if (plan == null || (top == null && planned == null)) {
                Text(
                    text = if (dietSummary.isEmpty()) "記錄幾餐之後，這裡會依剩餘熱量推薦吃什麼。" else "符合偏好的選擇不多，可以按「＋」找找看。",
                    style = MaterialTheme.typography.bodyMedium,
                )
                TextButton(onClick = onOpenPlanner) { Text("排一週的三餐") }
                return@Column
            }
            when {
                planned != null -> TopPick(
                    title = if (opensAt == null) "計畫好的${planned.slot.meal.labelZh}" else "$opensAt 之後，計畫好的${planned.slot.meal.labelZh}",
                    choice = Choice(planned.slot.name, "約 ${planned.slot.kcal} 大卡", emptyList()),
                    onAdd = { onEatPlanned(planned) },
                )
                top != null -> TopPick(
                    title = when {
                        mealName == null -> if (opensAt == null) "想吃點東西的話" else "真的餓了，可以先吃"
                        opensAt == null -> "${mealName}可以吃"
                        else -> "$opensAt 之後，${mealName}可以吃"
                    },
                    choice = top,
                    onAdd = { onLog(top.picks, top.name) },
                )
            }
            if (plan.gentle && planned == null) {
                Text(
                    text = "今天已經吃得差不多了，這餐清淡一點就好，不用跳過。",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 6.dp, end = 8.dp),
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = buildString {
                            append("${mealName ?: "現在"}大約 ${plan.mealBudgetKcal} 大卡")
                            if (plan.proteinGapG > 10 && !plan.light) append("，蛋白質今天還差 ${plan.proteinGapG} g")
                            append("。")
                            if (dietSummary.isNotEmpty()) append("已依你的偏好挑選：$dietSummary。")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(end = 8.dp),
                    )
                    // 已經放在最上面的就不再列一次。
                    val shown = if (planned == null) top else null
                    Choices("外食可以點", eatOut - setOfNotNull(shown), onLog)
                    Choices("自己準備", simple - setOfNotNull(shown), onLog)
                    Choices("便利商店", store - setOfNotNull(shown), onLog)
                }
            }
            // 文字按鈕自己有左右留白，往左推才會和上面的字對齊。
            FlowRow(modifier = Modifier.offset(x = (-12).dp)) {
                if (planned == null || expanded) TextButton(onClick = onShuffle) { Text("換一批") }
                TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "收起" else "更多選擇") }
                TextButton(onClick = onOpenPlanner) { Text(if (planned == null) "排一週的三餐" else "看七日計畫") }
            }
        }
    }
}

@Composable
private fun TopPick(title: String, choice: Choice, onAdd: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(choice.name, style = MaterialTheme.typography.titleLarge)
            Text(choice.detail, style = MaterialTheme.typography.bodyMedium)
        }
        AddButton("吃了 ${choice.name}，記下來", onAdd, filled = false)
    }
}

@Composable
private fun Choices(title: String, choices: List<Choice>, onLog: (List<MealPick>, String) -> Unit) {
    if (choices.isEmpty()) return
    Text(title, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
    choices.forEach { c ->
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(c.name, style = MaterialTheme.typography.bodyLarge)
                Text(c.detail, style = MaterialTheme.typography.labelMedium)
            }
            AddButton("吃了 ${c.name}，記下來", { onLog(c.picks, c.name) }, filled = false)
        }
    }
}
