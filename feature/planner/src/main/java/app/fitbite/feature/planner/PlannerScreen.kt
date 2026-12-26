package app.fitbite.feature.planner

import app.fitbite.core.designsystem.component.NoticeHost
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.size
import app.fitbite.core.designsystem.component.NumberInputBox
import app.fitbite.core.designsystem.component.TextBox
import app.fitbite.core.designsystem.component.FitIcons
import app.fitbite.core.designsystem.component.FitIcon
import app.fitbite.core.designsystem.component.BackHeader
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.fitbite.core.data.PantryItem
import app.fitbite.core.data.PlanEntry
import app.fitbite.core.data.ShoppingItem
import app.fitbite.core.designsystem.component.PillButton
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.designsystem.component.SegmentedSelector
import app.fitbite.core.designsystem.component.cardShadow
import app.fitbite.core.domain.Recipe
import app.fitbite.core.domain.Recipes
import app.fitbite.core.domain.WeekPlanner
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class Tab(val label: String) { PLAN("七日計畫"), SHOPPING("採購清單"), PANTRY("冰箱") }

/** 七日計畫、採購清單、冰箱。 */
@Composable
fun PlannerRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlannerViewModel = viewModel(factory = PlannerViewModel.Factory),
) {
    val plan by viewModel.plan.collectAsStateWithLifecycle()
    val shopping by viewModel.shopping.collectAsStateWithLifecycle()
    val pantry by viewModel.pantry.collectAsStateWithLifecycle()
    val cookable by viewModel.cookable.collectAsStateWithLifecycle()
    val target by viewModel.targetKcal.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(Tab.PLAN) }
    var recipe by remember { mutableStateOf<Recipe?>(null) }
    var picked by remember { mutableStateOf<PlanEntry?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val say: (String, (() -> Unit)?) -> Unit = { message, undo ->
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(message, actionLabel = if (undo != null) "復原" else null, duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) undo?.invoke()
        }
    }

    recipe?.let { RecipeDialog(it, onDismiss = { recipe = null }) }
    picked?.let { entry ->
        PlanEntryDialog(
            entry = entry,
            onDismiss = { picked = null },
            onSwap = {
                viewModel.swap(entry) { say("沒有其他合適的可以換", null) }
                picked = null
            },
            onRemove = {
                viewModel.remove(entry)
                say("已移除 ${entry.slot.name}") { viewModel.restore(entry) }
                picked = null
            },
        )
    }

    Box(modifier = modifier.fillMaxSize().imePadding()) {
        Column(modifier = Modifier.fillMaxSize()) {
            BackHeader("飲食計畫", onBack)
            SegmentedSelector(
                options = Tab.entries.map { it to it.label },
                selected = tab,
                onSelect = { tab = it },
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            when (tab) {
                Tab.PLAN -> PlanTab(
                    plan = plan,
                    targetKcal = target,
                    today = viewModel.today,
                    onGenerate = { style -> viewModel.generate(style) { undo -> say("重新排好了，已經吃過的留著", undo) } },
                    onEat = { entry ->
                        viewModel.eat(entry) { undo -> say("已把 ${entry.slot.name} 記進${entry.slot.meal.labelZh}", undo) }
                    },
                    onPick = { picked = it },
                    onShop = {
                        viewModel.shopForPlan { n ->
                            if (n > 0) tab = Tab.SHOPPING
                            say(if (n > 0) "加了 $n 樣到採購清單" else "食材冰箱都有了", null)
                        }
                    },
                )
                Tab.SHOPPING -> ShoppingTab(
                    items = shopping,
                    onAdd = viewModel::addShopping,
                    onCheck = viewModel::setChecked,
                    onRemove = {
                        viewModel.removeShopping(it)
                        say("已刪除 ${it.name}") { viewModel.restoreShopping(it) }
                    },
                    onStore = {
                        viewModel.checkedToPantry()
                        say("已放進冰箱", null)
                    },
                )
                Tab.PANTRY -> PantryTab(
                    items = pantry,
                    today = viewModel.today,
                    cookable = cookable,
                    onSave = viewModel::savePantry,
                    onRemove = {
                        viewModel.removePantry(it)
                        say("已刪除 ${it.name}") { viewModel.restorePantry(it) }
                    },
                    onRecipe = { recipe = it },
                    onShopMissing = { r, missing ->
                        viewModel.shopFor(r, missing)
                        say("缺的食材已加到採購清單", null)
                    },
                )
            }
        }
        NoticeHost(snackbar)
    }
}

private val listPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 80.dp)

@Composable
private fun PlanTab(
    plan: List<PlanEntry>?,
    targetKcal: Int?,
    today: Long,
    onGenerate: (WeekPlanner.Style) -> Unit,
    onEat: (PlanEntry) -> Unit,
    onPick: (PlanEntry) -> Unit,
    onShop: () -> Unit,
) {
    if (plan == null) return
    var style by rememberSaveable { mutableStateOf(WeekPlanner.styleOf(plan.map { it.slot })) }
    // 排好之後最上面留給今天要吃什麼，要重排再打開。
    var arranging by rememberSaveable { mutableStateOf(false) }
    LazyColumn(contentPadding = listPadding, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (plan.isNotEmpty()) item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton(if (arranging) "先不排" else "重新排", { arranging = !arranging })
                if (plan.any { it.slot.recipe && !it.done }) PillButton("列出要買的食材", onShop)
            }
        }
        if (plan.isEmpty() || arranging) item {
            Panel {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (plan.isEmpty()) "幫你排接下來 7 天" else "重新排接下來 7 天",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "依每天約 ${targetKcal?.let { "%,d".format(it) } ?: "—"} 大卡分配三餐，避開你不吃的東西，同一道菜隔 3 天以上。" +
                            if (plan.isEmpty()) "" else "已經吃過的會留著；只想換一餐的話，點那一餐就好。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    SegmentedSelector(
                        options = WeekPlanner.Style.entries.map { it to it.labelZh },
                        selected = style,
                        onSelect = { style = it },
                    )
                    PillButton(
                        text = "排計畫",
                        onClick = {
                            arranging = false
                            onGenerate(style)
                        },
                        filled = true,
                    )
                }
            }
        }
        plan.groupBy { it.slot.epochDay }.forEach { (day, entries) ->
            item(key = day) {
                Panel {
                    Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                            Text(dayLabel(day, today), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text(
                                "約 %,d 大卡".format(entries.sumOf { it.slot.kcal }),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        entries.sortedBy { it.slot.meal.ordinal }.forEach { entry ->
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            PlanRow(entry, canEat = day == today, onEat, onPick)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanRow(
    entry: PlanEntry,
    canEat: Boolean,
    onEat: (PlanEntry) -> Unit,
    onPick: (PlanEntry) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "看內容或換一道") { onPick(entry) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            SectionLabel(entry.slot.meal.labelZh)
            Text(entry.slot.name, style = MaterialTheme.typography.bodyLarge)
        }
        Text("${entry.slot.kcal}", style = MaterialTheme.typography.titleMedium)
        when {
            entry.done -> Text("已記錄", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            canEat -> PillButton("吃了", { onEat(entry) })
            else -> FitIcon(FitIcons.CaretRight, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ShoppingTab(
    items: List<ShoppingItem>,
    onAdd: (String, String) -> Unit,
    onCheck: (ShoppingItem, Boolean) -> Unit,
    onRemove: (ShoppingItem) -> Unit,
    onStore: () -> Unit,
) {
    LazyColumn(contentPadding = listPadding, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { AddRow(nameLabel = "要買什麼", onAdd = onAdd) }
        if (items.isEmpty()) {
            item { Hint("清單是空的。可以自己加，或到「七日計畫」排自己煮的菜，再按「列出要買的食材」。") }
        }
        if (items.isNotEmpty()) {
            item {
                Panel {
                    Column {
                        items.forEachIndexed { i, item ->
                            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onCheck(item, !item.checked) }
                                    .padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(checked = item.checked, onCheckedChange = { onCheck(item, it) })
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    textDecoration = if (item.checked) TextDecoration.LineThrough else null,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(item.amount, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                RemoveButton(item.name) { onRemove(item) }
                            }
                        }
                    }
                }
            }
        }
        if (items.any { it.checked }) {
            item { PillButton("買好的放進冰箱", onStore, filled = true) }
        }
    }
}

@Composable
private fun PantryTab(
    items: List<PantryItem>,
    today: Long,
    cookable: List<Pair<Recipe, List<String>>>,
    onSave: (PantryItem) -> Unit,
    onRemove: (PantryItem) -> Unit,
    onRecipe: (Recipe) -> Unit,
    onShopMissing: (Recipe, List<String>) -> Unit,
) {
    var editing by remember { mutableStateOf<PantryItem?>(null) }
    editing?.let { item ->
        ExpiryDialog(
            item = item,
            today = today,
            onDismiss = { editing = null },
            onSave = {
                onSave(item.copy(expiresOn = it))
                editing = null
            },
        )
    }
    LazyColumn(contentPadding = listPadding, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { AddRow(nameLabel = "冰箱裡有什麼") { name, amount -> onSave(PantryItem(0, name.trim(), amount.trim(), null)) } }
        if (cookable.isNotEmpty()) {
            item {
                Panel {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionLabel("現在可以煮")
                        cookable.forEach { (r, missing) ->
                            Column(modifier = Modifier.fillMaxWidth().clickable { onRecipe(r) }) {
                                Text("${r.name}（${r.kcal} 大卡）", style = MaterialTheme.typography.bodyLarge)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (missing.isEmpty()) "食材都有了" else "還缺 " + missing.joinToString("、"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (missing.isNotEmpty()) TextButton(onClick = { onShopMissing(r, missing) }) { Text("加到採購") }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (items.isEmpty()) item { Hint("把冰箱裡的食材加進來，就會告訴你能煮什麼，快到期的也會排在最前面。") }
        if (items.isNotEmpty()) {
            item {
                Panel {
                    Column {
                        items.forEachIndexed { i, item ->
                            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClickLabel = "設定到期日") { editing = item }
                                    .padding(start = 20.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.bodyLarge)
                                    val left = item.expiresOn?.let { it - today }
                                    Text(
                                        text = when {
                                            left == null -> "點一下設定到期日"
                                            left < 0 -> "過期 ${-left} 天了，丟掉比較安全"
                                            left == 0L -> "今天到期"
                                            else -> "還有 $left 天到期"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (left != null && left <= 2) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(item.amount, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                RemoveButton(item.name) { onRemove(item) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddRow(nameLabel: String, onAdd: (String, String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TextBox(name, { name = it.take(20) }, placeholder = nameLabel, modifier = Modifier.weight(1.8f))
        TextBox(amount, { amount = it.take(12) }, placeholder = "數量", modifier = Modifier.weight(1f))
        PillButton(
            text = "加入",
            enabled = name.isNotBlank(),
            filled = true,
            onClick = {
                onAdd(name, amount)
                name = ""
                amount = ""
            },
        )
    }
}

@Composable
private fun ExpiryDialog(item: PantryItem, today: Long, onDismiss: () -> Unit, onSave: (Long?) -> Unit) {
    var days by remember { mutableStateOf(item.expiresOn?.let { (it - today).coerceAtLeast(0).toString() } ?: "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${item.name}還能放幾天？") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 7, 14).forEach { PillButton("$it 天", { days = "$it" }) }
                }
                NumberInputBox(
                    label = "天數",
                    value = days,
                    onValueChange = { v -> days = v.filter { it.isDigit() }.take(4) },
                    unit = "天",
                    placeholder = "7",
                )
            }
        },
        confirmButton = { TextButton(onClick = { onSave(days.toLongOrNull()?.let { today + it }) }) { Text("儲存") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun RecipeDialog(recipe: Recipe, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(recipe.name) },
        text = { RecipeBody(recipe) },
        confirmButton = { TextButton(onClick = onDismiss) { Text("關閉") } },
    )
}

@Composable
private fun RecipeBody(recipe: Recipe) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text("1 人份約 ${recipe.kcal} 大卡 · 蛋白質 ${recipe.proteinG} g · 碳水 ${recipe.carbG} g · 脂肪 ${recipe.fatG} g")
        Text(recipe.ingredients.joinToString("\n") { "・${it.first} ${it.second}" })
        Text(recipe.steps)
        Text("營養是用食材估算的，調味多寡會有差。", style = MaterialTheme.typography.labelMedium)
    }
}

/** 點了計畫裡的一餐：自己煮的看作法，也可以換一道或移除。 */
@Composable
private fun PlanEntryDialog(entry: PlanEntry, onDismiss: () -> Unit, onSwap: () -> Unit, onRemove: () -> Unit) {
    val recipe = if (entry.slot.recipe) Recipes.byName(entry.slot.name) else null
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(entry.slot.name) },
        text = { if (recipe != null) RecipeBody(recipe) else Text("約 ${entry.slot.kcal} 大卡") },
        confirmButton = { if (!entry.done) TextButton(onClick = onSwap) { Text("換一道") } },
        dismissButton = {
            Row {
                if (!entry.done) TextButton(onClick = onRemove) { Text("移除") }
                TextButton(onClick = onDismiss) { Text("關閉") }
            }
        },
    )
}

@Composable
private fun RemoveButton(name: String, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(Icons.Filled.Close, contentDescription = "刪除 $name", tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Hint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 12.dp),
    )
}

@Composable
private fun Panel(content: @Composable () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.cardShadow().fillMaxWidth(),
        content = content,
    )
}

private fun dayLabel(day: Long, today: Long): String {
    val date = LocalDate.ofEpochDay(day).format(DateTimeFormatter.ofPattern("M/d EEEE", Locale.TRADITIONAL_CHINESE))
    return when (day) {
        today -> "今天 · $date"
        today + 1 -> "明天 · $date"
        else -> date
    }
}
