package app.fitbite.feature.diary

import app.fitbite.core.model.DayClock
import app.fitbite.core.designsystem.component.cardShadow
import app.fitbite.core.designsystem.component.EmojiBadge
import app.fitbite.core.designsystem.component.PillButton
import app.fitbite.core.designsystem.component.heroBackground
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import java.time.ZoneOffset
import java.time.Instant
import androidx.compose.ui.draw.clip
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePicker
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.domain.DiaryMath
import app.fitbite.core.model.DiaryEntry
import app.fitbite.core.model.MealType
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun DiaryRoute(
    onSearchFood: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DiaryViewModel = viewModel(factory = DiaryViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var quickAddMeal by rememberSaveable { mutableStateOf<MealType?>(null) }
    var drinkMeal by rememberSaveable { mutableStateOf<MealType?>(null) }
    var eatOutMeal by rememberSaveable { mutableStateOf<MealType?>(null) }
    var editing by remember { mutableStateOf<DiaryEntry?>(null) }
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val topFoods by viewModel.topFoods.collectAsStateWithLifecycle()
    val nutrition by viewModel.nutrition.collectAsStateWithLifecycle()
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val spending by viewModel.spending.collectAsStateWithLifecycle()
    val budget by viewModel.dailyBudget.collectAsStateWithLifecycle()
    var savingTemplateFor by remember { mutableStateOf<MealType?>(null) }
    var pickingTemplateFor by remember { mutableStateOf<MealType?>(null) }

    val deleteWithUndo: (DiaryEntry) -> Unit = { entry ->
        viewModel.delete(entry)
        scope.launch {
            val result = snackbar.showSnackbar(
                message = "已刪除 ${entry.name}",
                actionLabel = "復原",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.restore(entry)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        state?.let { s ->
            DiaryScreen(
                state = s,
                onPrevious = viewModel::previousDay,
                onNext = viewModel::nextDay,
                onSearchFood = onSearchFood,
                onQuickAdd = { quickAddMeal = it },
                onDrink = { drinkMeal = it },
                onEatOut = { eatOutMeal = it },
                onDelete = deleteWithUndo,
                onEdit = { editing = it },
                onCopyPrevious = viewModel::copyFromPreviousDay,
                onReportLengthChange = viewModel::setReportLength,
                topFoods = topFoods,
                nutrition = nutrition,
                habits = habits,
                spending = spending,
                dailyBudget = budget,
                onBudgetChange = viewModel::setDailyBudget,
                onPickDate = viewModel::goTo,
                hasTemplates = templates.isNotEmpty(),
                onSaveTemplate = { savingTemplateFor = it },
                onUseTemplate = { pickingTemplateFor = it },
            )
        }
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }

    editing?.let { entry ->
        EditEntrySheet(
            entry = entry,
            food = entry.foodId?.let { state?.servingFoods?.get(it) },
            onDismiss = { editing = null },
            onSave = {
                viewModel.update(it)
                editing = null
            },
            onDelete = {
                editing = null
                deleteWithUndo(entry)
            },
        )
    }

    savingTemplateFor?.let { meal ->
        SaveTemplateDialog(
            meal = meal,
            onDismiss = { savingTemplateFor = null },
            onSave = { name ->
                viewModel.saveTemplate(name, meal)
                savingTemplateFor = null
                scope.launch { snackbar.showSnackbar("已存成常用組合「$name」") }
            },
        )
    }

    pickingTemplateFor?.let { meal ->
        TemplatePickerSheet(
            meal = meal,
            templates = templates,
            onDismiss = { pickingTemplateFor = null },
            onPick = {
                viewModel.useTemplate(it, meal)
                pickingTemplateFor = null
            },
            onDelete = viewModel::deleteTemplate,
        )
    }

    eatOutMeal?.let { meal ->
        EatOutSheet(
            initialMeal = meal,
            onDismiss = { eatOutMeal = null },
            onAdd = { name, kcal, mealType, macros ->
                viewModel.quickAdd(name, kcal, mealType, macros)
                eatOutMeal = null
                scope.launch { snackbar.showSnackbar("已記錄 $name") }
            },
        )
    }

    drinkMeal?.let { meal ->
        DrinkSheet(
            initialMeal = meal,
            onDismiss = { drinkMeal = null },
            onAdd = { name, kcal, mealType ->
                viewModel.quickAdd(name, kcal, mealType)
                drinkMeal = null
                scope.launch { snackbar.showSnackbar("已記錄 $name") }
            },
        )
    }

    quickAddMeal?.let { meal ->
        QuickAddSheet(
            initialMeal = meal,
            onDismiss = { quickAddMeal = null },
            onAdd = { name, kcal, mealType, price ->
                viewModel.quickAdd(name, kcal, mealType, price = price)
                quickAddMeal = null
            },
        )
    }
}

@Composable
fun DiaryScreen(
    state: DiaryUiState,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSearchFood: () -> Unit,
    onQuickAdd: (MealType) -> Unit,
    onDelete: (DiaryEntry) -> Unit,
    modifier: Modifier = Modifier,
    onEdit: (DiaryEntry) -> Unit = {},
    onCopyPrevious: (MealType) -> Unit = {},
    onReportLengthChange: (Int) -> Unit = {},
    onPickDate: (LocalDate) -> Unit = {},
    hasTemplates: Boolean = false,
    onSaveTemplate: (MealType) -> Unit = {},
    onUseTemplate: (MealType) -> Unit = {},
    onDrink: (MealType) -> Unit = {},
    onEatOut: (MealType) -> Unit = {},
    topFoods: List<app.fitbite.core.domain.TopFoods.Item> = emptyList(),
    nutrition: app.fitbite.core.domain.NutritionReport.Summary? = null,
    habits: app.fitbite.core.domain.HabitReport.Summary? = null,
    spending: app.fitbite.core.domain.Spending.Summary? = null,
    dailyBudget: Int? = null,
    onBudgetChange: (Int?) -> Unit = {},
) {
    androidx.compose.runtime.CompositionLocalProvider(LocalPortionLabels provides state.portionLabels) {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item { DateHeader(state.date, state.isToday, onPrevious, onNext, onPickDate) }
            item { SummaryPanel(state) }
            item { MealStampsRow(state) }
            if (state.entries.isNotEmpty()) item { MicrosRow(state.micros) }
            MealType.entries.forEach { meal ->
                item(key = meal.name) {
                    MealSection(
                        meal = meal,
                        entries = state.byMeal[meal].orEmpty(),
                        onSearchFood = onSearchFood.takeIf { state.isToday },
                        onQuickAdd = { onQuickAdd(meal) },
                        onDrink = { onDrink(meal) },
                        onEatOut = { onEatOut(meal) },
                        onDelete = onDelete,
                        onEdit = onEdit,
                        previous = state.previousByMeal[meal].orEmpty(),
                        onCopyPrevious = { onCopyPrevious(meal) },
                        onSaveTemplate = { onSaveTemplate(meal) },
                        onUseTemplate = if (hasTemplates) ({ onUseTemplate(meal) }) else null,
                    )
                }
            }
            val week = state.week
            val target = state.targetKcal
            if (week != null && target != null) {
                item { WeeklyPanel(week, target, onLengthChange = onReportLengthChange) }
                nutrition?.let { n -> item { NutritionPanel(n, week.days.size) } }
                item { SpendingPanel(spending, app.fitbite.core.domain.Spending.ofDay(state.entries), dailyBudget, week.days.size, onBudgetChange) }
                if (habits != null && !habits.isEmpty) item { HabitsPanel(habits, week.days.size) }
                if (topFoods.isNotEmpty()) item { TopFoodsPanel(topFoods, week.days.size) }
            }
        }
    }
}

@Composable
private fun DateHeader(
    date: LocalDate,
    isToday: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onPickDate: (LocalDate) -> Unit = {},
) {
    val today = DayClock.today()
    var picking by remember { mutableStateOf(false) }
    if (picking) {
        PickDateDialog(initial = date, onDismiss = { picking = false }, onPick = {
            picking = false
            onPickDate(it)
        })
    }
    val title = when (date) {
        today -> "今天"
        today.minusDays(1) -> "昨天"
        else -> date.format(DateTimeFormatter.ofPattern("M 月 d 日", Locale.TRADITIONAL_CHINESE))
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(MaterialTheme.shapes.small)
                .clickable(onClickLabel = "選擇日期") { picking = true },
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = date.format(DateTimeFormatter.ofPattern("yyyy 年 M 月 d 日 EEEE", Locale.TRADITIONAL_CHINESE)),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(text = "$title 的紀錄", style = MaterialTheme.typography.headlineLarge)
        }
        IconButton(onClick = onPrevious) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "前一天")
        }
        IconButton(onClick = onNext, enabled = !isToday) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "後一天")
        }
    }
}

@Composable
private fun SummaryPanel(state: DiaryUiState) {
    val brand = app.fitbite.core.designsystem.theme.LocalBrandPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .cardShadow()
            .heroBackground(MaterialTheme.shapes.large)
            .padding(20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Column {
            Text("已攝取", style = MaterialTheme.typography.labelMedium, color = brand.onHero.copy(alpha = 0.7f))
            Text(text = "${state.totals.kcal} 大卡", style = MaterialTheme.typography.headlineMedium, color = brand.onHero)
            state.targetKcal?.let { target ->
                val remaining = target - state.totals.kcal
                Text(
                    text = if (remaining >= 0) "目標 $target，還可以吃 $remaining" else "目標 $target，超過 ${-remaining}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = brand.onHero.copy(alpha = 0.75f),
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            MacroLine("蛋白質", state.totals.proteinG)
            MacroLine("碳水", state.totals.carbG)
            MacroLine("脂肪", state.totals.fatG)
        }
    }
}

/** 三餐打卡：🍳🍱🍲 有記錄就點亮，下面一句鼓勵。 */
@Composable
private fun MealStampsRow(state: DiaryUiState) {
    val brand = app.fitbite.core.designsystem.theme.LocalBrandPalette.current
    val logged = state.byMeal.keys
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        app.fitbite.core.domain.MealStamps.MAIN.forEach { meal ->
            val done = meal in logged
            Text(
                text = when (meal) {
                    MealType.BREAKFAST -> "🍳"
                    MealType.LUNCH -> "🍱"
                    else -> "🍲"
                },
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .background(if (done) brand.highlight.copy(alpha = 0.5f) else brand.containerHigh, CircleShape)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .alpha(if (done) 1f else 0.45f),
            )
        }
        Text(
            text = app.fitbite.core.domain.MealStamps.line(logged, state.isToday),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
}

/** 糖、纖維、鈉：纖維往「吃夠」看，鈉看上限；資料不完整時寫「至少」。 */
@Composable
private fun MicrosRow(micros: DiaryMath.Micros) {
    Panel {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                MicroStat("膳食纖維", micros.fiberG, "g", "建議 ${DiaryMath.FIBER_GOAL_G} g 以上", Modifier.weight(1f))
                MicroStat("鈉", micros.sodiumMg, "mg", "建議 %,d mg 內".format(DiaryMath.SODIUM_LIMIT_MG), Modifier.weight(1f))
                MicroStat("糖", micros.sugarG, "g", "含食物天然的糖", Modifier.weight(1f))
            }
            if (micros.fiberG.partial || micros.sodiumMg.partial || micros.sugarG.partial) {
                Text(
                    text = "有些食物沒有這幾項資料，實際會再多一點",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun MicroStat(label: String, micro: DiaryMath.Micro, unit: String, hint: String, modifier: Modifier = Modifier) {
    val amount = micro.amount
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = if (amount == null) "—" else "%,d %s".format(amount, unit),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(hint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MacroLine(label: String, grams: Int) {
    Text(
        text = "$label $grams g",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MealSection(
    meal: MealType,
    entries: List<DiaryEntry>,
    onSearchFood: (() -> Unit)?,
    onQuickAdd: () -> Unit,
    onDelete: (DiaryEntry) -> Unit,
    onEdit: (DiaryEntry) -> Unit,
    onDrink: () -> Unit = {},
    onEatOut: () -> Unit = {},
    previous: List<DiaryEntry> = emptyList(),
    onCopyPrevious: () -> Unit = {},
    onSaveTemplate: () -> Unit = {},
    onUseTemplate: (() -> Unit)? = null,
) {
    Panel {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                EmojiBadge(
                    when (meal) {
                        MealType.BREAKFAST -> "🍳"
                        MealType.LUNCH -> "🍱"
                        MealType.DINNER -> "🍲"
                        MealType.SNACK -> "🍪"
                        MealType.LATE_NIGHT -> "🌙"
                    },
                )
                Text(
                    text = meal.labelZh,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f).padding(start = 12.dp),
                )
                Text(
                    text = "${entries.sumOf { it.kcal }.roundToInt()} 大卡",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            entries.forEach { entry ->
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(top = 12.dp),
                )
                EntryRow(entry, onDelete = { onDelete(entry) }, onClick = { onEdit(entry) })
            }
            if (entries.isEmpty() && previous.isNotEmpty()) {
                TextButton(onClick = onCopyPrevious, modifier = Modifier.padding(top = 4.dp)) {
                    Text("照前一天的（${previous.size} 項 · ${previous.sumOf { it.kcal }.roundToInt()} 大卡）")
                }
            }
            FlowRow(
                modifier = Modifier.padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (onSearchFood != null) PillButton("＋ 搜尋食物", onSearchFood, filled = true)
                PillButton("快速輸入熱量", onQuickAdd)
                PillButton("手搖飲", onDrink)
                PillButton("外食快選", onEatOut)
                if (onUseTemplate != null) PillButton("加入常用組合", onUseTemplate)
                if (entries.size >= 2) PillButton("存成常用組合", onSaveTemplate)
            }
        }
    }
}

@Composable
private fun EntryRow(entry: DiaryEntry, onDelete: () -> Unit, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClickLabel = "修改", onClick = onClick).padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = entry.name,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val portion = LocalPortionLabels.current[entry.id]
            val detail = listOfNotNull(
                portion ?: entry.grams?.let { "${it.roundToInt()} g" },
                entry.proteinG?.let { "蛋白質 ${"%.1f".format(it)} g" },
                entry.price?.let { "$it 元" },
            ).joinToString(" · ")
            if (detail.isNotEmpty()) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(text = "${entry.kcal.roundToInt()}", style = MaterialTheme.typography.titleMedium)
        IconButton(onClick = onDelete) {
            Icon(
                Icons.Filled.Close,
                contentDescription = "刪除 ${entry.name}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun Panel(content: @Composable () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.cardShadow().fillMaxWidth(),
        content = content,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PickDateDialog(initial: LocalDate, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    val todayMillis = DayClock.today().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= todayMillis
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                    ?: onDismiss()
            }) { Text("前往") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    ) {
        DatePicker(state = state)
    }
}

/** 紀錄 id → 份量說明（例如「1 碗（200 g）」）。 */
internal val LocalPortionLabels = androidx.compose.runtime.staticCompositionLocalOf<Map<Long, String>> { emptyMap() }
