package app.fitbite.feature.diary

import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.fitbite.core.designsystem.component.FitIcon
import app.fitbite.core.designsystem.component.FitIcons
import app.fitbite.core.model.MealType
import java.time.LocalDate

private enum class Way(val label: String, val icon: Int) {
    EAT_OUT("外食快選", FitIcons.Hamburger),
    DRINK("手搖飲", FitIcons.PintGlass),
    KCAL("輸入熱量", FitIcons.Calculator),
    TEMPLATE("常用組合", FitIcons.Stack),
}

/** 「記一筆」頁的四種快速記錄方式，記到 [day] 的 [meal]；完成後用 [onMessage] 回報一句話。 */
@Composable
fun QuickWays(
    meal: MealType,
    day: LocalDate,
    onMessage: (message: String, undo: (() -> Unit)?) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DiaryViewModel = viewModel(factory = DiaryViewModel.Factory),
) {
    LaunchedEffect(day) { viewModel.goTo(day) }
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    var open by rememberSaveable { mutableStateOf<Way?>(null) }
    val close = { open = null }
    val added: (String, List<Long>) -> Unit = { message, ids -> onMessage(message) { viewModel.undoAdd(ids) } }

    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Way.entries.forEach { way ->
            WayTile(way) {
                if (way == Way.TEMPLATE && templates.isEmpty()) {
                    onMessage("還沒有常用組合。在日記裡，一餐記了兩樣以上就能存成組合", null)
                } else {
                    open = way
                }
            }
        }
    }

    when (open) {
        Way.EAT_OUT -> EatOutSheet(
            initialMeal = meal,
            brandFoods = viewModel.brandFoods.collectAsStateWithLifecycle().value,
            diet = viewModel.diet.collectAsStateWithLifecycle().value,
            onDismiss = close,
            onAddFoods = { items, mealType ->
                val name = items.first().first.nameZh + if (items.size > 1) " 等 ${items.size} 項" else ""
                viewModel.addFoods(items, mealType, day) { added("已把 $name 加入${mealType.labelZh}", it) }
                close()
            },
            onAdd = { name, kcal, mealType, macros ->
                viewModel.quickAdd(name, kcal, mealType, macros, day = day) { added("已記錄 $name", it) }
                close()
            },
        )
        Way.DRINK -> DrinkSheet(
            initialMeal = meal,
            onDismiss = close,
            onAdd = { name, kcal, mealType, macros ->
                viewModel.quickAdd(name, kcal, mealType, macros, day = day) { added("已記錄 $name", it) }
                close()
            },
        )
        Way.KCAL -> QuickAddSheet(
            initialMeal = meal,
            onDismiss = close,
            onAdd = { name, kcal, mealType, price, nutrients ->
                viewModel.quickAdd(name, kcal, mealType, price = price, nutrients = nutrients, day = day) { added("已加入${mealType.labelZh}", it) }
                close()
            },
        )
        Way.TEMPLATE -> TemplatePickerSheet(
            meal = meal,
            templates = templates,
            onDismiss = close,
            onPick = {
                viewModel.useTemplate(it, meal, day) { ids -> added("已把「${it.name}」加入${meal.labelZh}", ids) }
                close()
            },
            onDelete = {
                viewModel.deleteTemplate(it)
                close()
                onMessage("已刪除「${it.name}」") { viewModel.restoreTemplate(it) }
            },
        )
        null -> Unit
    }
}

@Composable
private fun RowScope.WayTile(way: Way, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier.size(60.dp).background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.medium),
            contentAlignment = Alignment.Center,
        ) {
            FitIcon(way.icon, modifier = Modifier.size(28.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Text(way.label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
    }
}
