package app.fitbite.feature.diary

import app.fitbite.core.designsystem.component.isLargeText
import app.fitbite.core.designsystem.component.centered
import app.fitbite.core.designsystem.component.SingleColumnWidth
import app.fitbite.core.designsystem.component.TwoColumnWidth
import app.fitbite.core.designsystem.component.LocalBarInset
import app.fitbite.core.designsystem.component.LocalWindowShape
import app.fitbite.core.designsystem.component.NoticeHost
import app.fitbite.core.model.DayClock
import app.fitbite.core.designsystem.component.cardShadow
import app.fitbite.core.designsystem.component.AddButton
import app.fitbite.core.designsystem.component.FitIcons
import app.fitbite.core.designsystem.component.GroupCard
import app.fitbite.core.designsystem.component.IconRow
import app.fitbite.core.designsystem.component.RowDivider
import app.fitbite.core.designsystem.component.SegmentedSelector
import app.fitbite.core.designsystem.component.heroBackground
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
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
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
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
    /** 打開「記一筆」，加到指定的餐別與日期。 */
    onAddFood: (MealType, LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DiaryViewModel = viewModel(factory = DiaryViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf<DiaryEntry?>(null) }
    val topFoods by viewModel.topFoods.collectAsStateWithLifecycle()
    val nutrition by viewModel.nutrition.collectAsStateWithLifecycle()
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val spending by viewModel.spending.collectAsStateWithLifecycle()
    val budget by viewModel.dailyBudget.collectAsStateWithLifecycle()
    var savingTemplateFor by remember { mutableStateOf<MealType?>(null) }

    LifecycleResumeEffect(viewModel) {
        viewModel.refreshToday()
        onPauseOrDispose { }
    }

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
                onAddFood = { onAddFood(it, s.date) },
                onDelete = deleteWithUndo,
                onEdit = { editing = it },
                onCopyPrevious = { meal ->
                    viewModel.copyFromPreviousDay(meal) { ids ->
                        scope.launch {
                            val result = snackbar.showSnackbar("已加入${meal.labelZh}", actionLabel = "復原", duration = SnackbarDuration.Short)
                            if (result == SnackbarResult.ActionPerformed) viewModel.undoAdd(ids)
                        }
                    }
                },
                onReportLengthChange = viewModel::setReportLength,
                topFoods = topFoods,
                nutrition = nutrition,
                habits = habits,
                spending = spending,
                dailyBudget = budget,
                onBudgetChange = viewModel::setDailyBudget,
                onPickDate = viewModel::goTo,
                onSaveTemplate = { savingTemplateFor = it },
            )
        }
        NoticeHost(snackbar)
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
}

/** 日記頁的兩個分頁。 */
private enum class DiaryTab(val label: String) { DAY("每天"), REPORT("報表") }

@Composable
fun DiaryScreen(
    state: DiaryUiState,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onAddFood: (MealType) -> Unit,
    onDelete: (DiaryEntry) -> Unit,
    modifier: Modifier = Modifier,
    onEdit: (DiaryEntry) -> Unit = {},
    onCopyPrevious: (MealType) -> Unit = {},
    onReportLengthChange: (Int) -> Unit = {},
    onPickDate: (LocalDate) -> Unit = {},
    onSaveTemplate: (MealType) -> Unit = {},
    topFoods: List<app.fitbite.core.domain.TopFoods.Item> = emptyList(),
    nutrition: app.fitbite.core.domain.NutritionReport.Summary? = null,
    habits: app.fitbite.core.domain.HabitReport.Summary? = null,
    spending: app.fitbite.core.domain.Spending.Summary? = null,
    dailyBudget: Int? = null,
    onBudgetChange: (Int?) -> Unit = {},
) {
    var tab by rememberSaveable { mutableStateOf(DiaryTab.DAY) }
    val week = state.week
    val target = state.targetKcal
    androidx.compose.runtime.CompositionLocalProvider(LocalPortionLabels provides state.portionLabels) {
        val wide = LocalWindowShape.current.wide
        val meals: @Composable () -> Unit = {
            GroupCard {
                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                    MealType.entries.forEachIndexed { i, meal ->
                        if (i > 0) RowDivider()
                        MealSection(
                            meal = meal,
                            entries = state.byMeal[meal].orEmpty(),
                            onAddFood = { onAddFood(meal) },
                            onDelete = onDelete,
                            onEdit = onEdit,
                            previous = state.previousByMeal[meal].orEmpty(),
                            onCopyPrevious = { onCopyPrevious(meal) },
                            onSaveTemplate = { onSaveTemplate(meal) },
                        )
                    }
                }
            }
        }
        // 每一塊各自一格；寬螢幕分成左右兩欄。
        val day = buildList<@Composable () -> Unit> {
            add { SummaryPanel(state) }
            add(meals)
            if (state.entries.isNotEmpty()) add { MicrosRow(state.micros) }
        }
        val report = if (week == null || target == null) emptyList() else buildList<@Composable () -> Unit> {
            add { WeeklyPanel(week, target, onLengthChange = onReportLengthChange) }
            nutrition?.let { n -> add { NutritionPanel(n, week.days.size) } }
            add { SpendingPanel(spending, app.fitbite.core.domain.Spending.ofDay(state.entries), dailyBudget, week.days.size, onBudgetChange) }
            if (habits != null && !habits.isEmpty) add { HabitsPanel(habits, week.days.size) }
            if (topFoods.isNotEmpty()) add { TopFoodsPanel(topFoods, week.days.size) }
        }
        LazyColumn(
            modifier = modifier.centered(if (wide) TwoColumnWidth else SingleColumnWidth),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 32.dp + LocalBarInset.current),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "tabs") {
                SegmentedSelector(
                    options = DiaryTab.entries.map { it to it.label },
                    selected = tab,
                    onSelect = { tab = it },
                )
            }
            item(key = "date") { DateHeader(state.date, state.isToday, onPrevious, onNext, onPickDate) }
            val blocks = if (tab == DiaryTab.DAY) day else report
            when {
                blocks.isEmpty() -> item(key = "empty") {
                    Text(
                        "填好身體資料、記錄幾餐之後，這裡會有熱量、營養和花費的趨勢。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                wide -> item(key = "columns-$tab") {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        repeat(2) { side ->
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                blocks.filterIndexed { i, _ -> i % 2 == side }.forEach { it() }
                            }
                        }
                    }
                }
                else -> blocks.forEachIndexed { i, block -> item(key = "$tab-$i") { block() } }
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
            Text(text = title, style = MaterialTheme.typography.headlineMedium)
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
    val macros: @Composable () -> Unit = {
        Column(horizontalAlignment = if (isLargeText()) Alignment.Start else Alignment.End) {
            MacroLine("蛋白質", state.totals.proteinG)
            MacroLine("碳水", state.totals.carbG)
            MacroLine("脂肪", state.totals.fatG)
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .cardShadow()
            .heroBackground(MaterialTheme.shapes.large)
            .padding(20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("已攝取", style = MaterialTheme.typography.labelMedium, color = brand.onHero.copy(alpha = 0.7f))
            Text(text = "%,d 大卡".format(state.totals.kcal), style = MaterialTheme.typography.headlineMedium, color = brand.onHero)
            state.targetKcal?.let { target ->
                val remaining = target - state.totals.kcal
                Text(
                    text = if (remaining >= 0) "目標 %,d，還可以吃 %,d".format(target, remaining) else "目標 %,d，超過 %,d".format(target, -remaining),
                    style = MaterialTheme.typography.bodyMedium,
                    color = brand.onHero.copy(alpha = 0.75f),
                )
            }
            Text(
                text = app.fitbite.core.domain.MealStamps.line(state.byMeal.keys, state.isToday),
                style = MaterialTheme.typography.bodyMedium,
                color = brand.onHero.copy(alpha = 0.75f),
            )
            // 字體放大時放在下面，左邊的數字才不會被擠到換行。
            if (isLargeText()) Box(Modifier.padding(top = 8.dp)) { macros() }
        }
        if (!isLargeText()) macros()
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
        color = app.fitbite.core.designsystem.theme.LocalBrandPalette.current.onHero,
    )
}

/** 一餐：標題列右邊只有一個「＋」，所有記錄方式都在「記一筆」頁。 */
@Composable
private fun MealSection(
    meal: MealType,
    entries: List<DiaryEntry>,
    onAddFood: () -> Unit,
    onDelete: (DiaryEntry) -> Unit,
    onEdit: (DiaryEntry) -> Unit,
    previous: List<DiaryEntry> = emptyList(),
    onCopyPrevious: () -> Unit = {},
    onSaveTemplate: () -> Unit = {},
) {
    Column {
        IconRow(
            icon = FitIcons.of(meal),
            title = meal.labelZh,
            subtitle = if (entries.isEmpty()) "還沒記" else "${entries.sumOf { it.kcal }.roundToInt()} 大卡",
        ) {
            AddButton("加到${meal.labelZh}", onAddFood, filled = entries.isEmpty() && meal in app.fitbite.core.domain.MealStamps.MAIN)
        }
        Column(modifier = Modifier.padding(start = 76.dp, end = 8.dp, bottom = if (entries.isEmpty()) 0.dp else 8.dp)) {
            entries.forEach { entry ->
                EntryRow(entry, onDelete = { onDelete(entry) }, onClick = { onEdit(entry) })
            }
            if (entries.isEmpty() && previous.isNotEmpty()) {
                TextButton(onClick = onCopyPrevious, contentPadding = PaddingValues(0.dp)) {
                    Text("照前一天的，${previous.size} 項 ${previous.sumOf { it.kcal }.roundToInt()} 大卡")
                }
            }
            if (entries.size >= 2) {
                TextButton(onClick = onSaveTemplate, contentPadding = PaddingValues(0.dp)) { Text("存成常用組合") }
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
