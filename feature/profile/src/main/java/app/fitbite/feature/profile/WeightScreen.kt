package app.fitbite.feature.profile

import kotlinx.coroutines.launch
import app.fitbite.core.domain.WeightCheck
import app.fitbite.core.designsystem.component.PillButton
import app.fitbite.core.designsystem.component.PickDateDialog
import app.fitbite.core.designsystem.component.NoticeHost
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.foundation.layout.imePadding
import app.fitbite.core.designsystem.component.ThinBar
import app.fitbite.core.designsystem.component.BackHeader
import app.fitbite.core.model.DayClock
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeJoin
import app.fitbite.core.designsystem.component.OnHero
import app.fitbite.core.designsystem.component.cardShadow
import app.fitbite.core.designsystem.component.heroBackground
import app.fitbite.core.designsystem.theme.LocalBrandPalette
import app.fitbite.core.domain.Bmi
import app.fitbite.core.domain.GoalWeight
import app.fitbite.core.data.WeightGoal
import androidx.compose.material3.TextButton
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.fitbite.core.data.WeighIn
import app.fitbite.core.designsystem.component.NumberInputBox
import app.fitbite.core.designsystem.component.PrimaryButton
import app.fitbite.core.designsystem.component.SectionLabel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

/** 體重紀錄：記錄今天體重（同步更新個人資料）、趨勢線、歷史。 */
@Composable
fun WeightRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WeightViewModel = viewModel(factory = WeightViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showAll by rememberSaveable { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize().imePadding()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp),
        ) {
            BackHeader("體重紀錄", onBack)
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                val height = state.heightCm

                val heroShape = MaterialTheme.shapes.extraLarge
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .cardShadow(heroShape)
                        .heroBackground(heroShape),
                ) {
                    OnHero {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    SectionLabel("目前")
                                    Text(
                                        text = state.latest?.let { "%.1f kg".format(it.kg) } ?: "—",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = LocalBrandPalette.current.primary,
                                    )
                                }
                                state.change30?.let { d ->
                                    Column(horizontalAlignment = Alignment.End) {
                                        SectionLabel("30 天變化")
                                        Text(
                                            text = (if (d > 0) "+" else if (d < 0) "−" else "") + "%.1f kg".format(abs(d)),
                                            style = MaterialTheme.typography.headlineMedium,
                                        )
                                    }
                                }
                            }
                            if (state.history.size >= 2) WeightChart(state.history)
                            val latestKg = state.latest?.kg
                            if (height != null && latestKg != null && height > 0) {
                                val bmi = Bmi.value(latestKg, height)
                                val range = Bmi.healthyRange(height)
                                Text(
                                    text = "BMI %.1f · %s\n你身高的健康體重範圍約 %.0f～%.0f kg".format(
                                        bmi,
                                        Bmi.category(bmi).label,
                                        range.start,
                                        range.endInclusive,
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            state.tooFast?.let { pace ->
                                Text(
                                    text = "最近每週大約少了 %.1f kg（體重的 %.1f%%），比建議的每週 0.5～1%% 快。".format(
                                        pace.kgPerWeek,
                                        pace.percentPerWeek,
                                    ) + "減太快容易流失肌肉、也比較容易復胖，可以吃多一點、慢慢來。",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                RecordPanel(state.history, onRecord = viewModel::record)

                if (!state.goalRestricted && height != null && height > 0) {
                    GoalPanel(
                        goal = state.goal,
                        heightCm = height,
                        currentKg = state.latest?.kg,
                        dailyGoalType = state.goalType,
                        onDailyGoalType = viewModel::setDailyGoalType,
                        onSet = viewModel::setGoal,
                        onClear = viewModel::clearGoal,
                    )
                }

                BodyMetricsPanel()

                if (state.history.isNotEmpty()) {
                    SectionLabel("體重歷史")
                    Panel {
                        Column {
                            val newest = state.history.asReversed()
                            val shown = if (showAll) newest else newest.take(HISTORY_SHOWN)
                            shown.forEachIndexed { i, w ->
                                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = LocalDate.ofEpochDay(w.epochDay)
                                            .format(DateTimeFormatter.ofPattern("M 月 d 日 EEEE", Locale.TRADITIONAL_CHINESE)),
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(text = "%.1f kg".format(w.kg), style = MaterialTheme.typography.titleMedium)
                                    IconButton(
                                        onClick = {
                                            viewModel.delete(w)
                                            scope.launch {
                                                snackbar.currentSnackbarData?.dismiss()
                                                val result = snackbar.showSnackbar(
                                                    "已刪除 %.1f kg".format(w.kg),
                                                    actionLabel = "復原",
                                                    duration = SnackbarDuration.Short,
                                                )
                                                if (result == SnackbarResult.ActionPerformed) viewModel.record(w.epochDay, w.kg)
                                            }
                                        },
                                    ) {
                                        Icon(
                                            Icons.Filled.Close,
                                            contentDescription = "刪除這筆",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            if (newest.size > HISTORY_SHOWN) {
                                TextButton(onClick = { showAll = !showAll }, modifier = Modifier.padding(horizontal = 8.dp)) {
                                    Text(if (showAll) "收起" else "看全部 ${newest.size} 筆")
                                }
                            }
                        }
                    }
                }
            }
        }
        NoticeHost(snackbar)
    }
}

/** 平常只列最近幾筆，天天量的人才不會要滑很久。 */
private const val HISTORY_SHOWN = 7

/** 記體重：預設今天，忘了記也能補前幾天的。 */
@Composable
private fun RecordPanel(history: List<WeighIn>, onRecord: (Long, Double) -> Unit) {
    var input by rememberSaveable { mutableStateOf("") }
    // null 就是今天，過了換日時間也不會記到昨天。
    var pickedDay by rememberSaveable { mutableStateOf<Long?>(null) }
    var picking by remember { mutableStateOf(false) }
    val today = DayClock.today()
    val date = pickedDay?.let(LocalDate::ofEpochDay) ?: today
    val kg = input.toDoubleOrNull()?.takeIf { it in 25.0..300.0 }
    if (picking) {
        PickDateDialog(initial = date, confirm = "選好了", onDismiss = { picking = false }, onPick = {
            pickedDay = it.toEpochDay().takeIf { d -> d != today.toEpochDay() }
            picking = false
        })
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val label = when (date) {
                today -> "今天"
                today.minusDays(1) -> "昨天"
                else -> "${date.monthValue} 月 ${date.dayOfMonth} 日"
            }
            Text("記體重", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            PillButton("$label ▾", { picking = true })
        }
        NumberInputBox(
            label = "體重",
            value = input,
            onValueChange = { input = it },
            unit = "kg",
            placeholder = history.lastOrNull()?.let { "%.1f".format(it.kg) } ?: "60",
            isError = input.length >= 2 && kg == null,
        )
        kg?.let { WeightCheck.jump(history.map { w -> w.epochDay to w.kg }, date.toEpochDay(), it) }?.let { diff ->
            Text(
                text = "比最近一次%s %.1f kg，看一下有沒有打錯。".format(if (diff > 0) "多" else "少", abs(diff)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        PrimaryButton(
            text = "記錄",
            enabled = kg != null,
            onClick = {
                kg?.let { onRecord(date.toEpochDay(), it) }
                input = ""
                pickedDay = null
            },
        )
        Text(
            text = "每日熱量目標會跟著最新的體重重新計算。體重每天自然會上下 1～2 kg，看趨勢就好。",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun GoalPanel(
    goal: WeightGoal?,
    heightCm: Double,
    currentKg: Double?,
    dailyGoalType: app.fitbite.core.model.GoalType?,
    onDailyGoalType: (app.fitbite.core.model.GoalType) -> Unit,
    onSet: (Double) -> Unit,
    onClear: () -> Unit,
) {
    var editing by rememberSaveable { mutableStateOf(false) }
    var input by rememberSaveable { mutableStateOf("") }
    val range = Bmi.healthyRange(heightCm)
    Panel {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel("目標體重", modifier = Modifier.weight(1f))
                if (goal != null && !editing) {
                    TextButton(onClick = { editing = true; input = "%.1f".format(goal.goalKg) }) { Text("修改") }
                    TextButton(onClick = onClear) { Text("清除") }
                }
            }
            if (goal != null && !editing && currentKg != null) {
                val p = GoalWeight.progress(goal.startKg, currentKg, goal.goalKg)
                Text("%.1f kg → %.1f kg".format(goal.startKg, goal.goalKg), style = MaterialTheme.typography.titleMedium)
                ThinBar(p.fraction)
                Text(
                    text = if (p.reached) {
                        "達成目標了！接下來維持住就好。"
                    } else {
                        val eta = DayClock.today().plusWeeks(p.weeksLeft.toLong())
                            .format(DateTimeFormatter.ofPattern("M 月", Locale.TRADITIONAL_CHINESE))
                        "還差 %.1f kg。照每週約 0.5 kg 的健康速度，大約 %d 週（%s左右）。不用急，穩穩來比較不會復胖。"
                            .format(p.remainingKg, p.weeksLeft, eta)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val suggested = if (p.reached) app.fitbite.core.model.GoalType.MAINTAIN
                    else GoalWeight.suggestedGoalType(currentKg, goal.goalKg)
                if (dailyGoalType != null && dailyGoalType != suggested) {
                    val label = goalTypeLabel(suggested)
                    Text(
                        text = "你的每日熱量目標現在是「${goalTypeLabel(dailyGoalType)}」，跟這個目標體重方向不一樣。",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    TextButton(onClick = { onDailyGoalType(suggested) }) { Text("每日目標改成「$label」") }
                }
            } else if (goal == null && !editing) {
                Text(
                    "設定一個健康範圍內的目標，看看用健康速度大概要多久。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = { editing = true }) { Text("設定目標") }
            }
            if (editing) {
                val kg = input.toDoubleOrNull()?.takeIf { it in 25.0..300.0 }
                val check = kg?.let { GoalWeight.check(it, heightCm) }
                NumberInputBox(
                    label = "目標體重",
                    value = input,
                    onValueChange = { input = it },
                    unit = "kg",
                    placeholder = "%.0f".format((range.start + range.endInclusive) / 2),
                    isError = check != null && check != GoalWeight.Check.Ok,
                )
                Text(
                    text = when (check) {
                        is GoalWeight.Check.TooLow -> "低於你身高的健康範圍，建議至少 %.0f kg。".format(check.minKg)
                        is GoalWeight.Check.TooHigh -> "高於健康範圍，可以設在 %.0f kg 以下。".format(check.maxKg)
                        else -> "健康範圍約 %.0f～%.0f kg。".format(range.start, range.endInclusive)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { editing = false; input = "" }) { Text("取消") }
                    TextButton(
                        enabled = kg != null && check == GoalWeight.Check.Ok,
                        onClick = {
                            kg?.let(onSet)
                            editing = false
                            input = ""
                        },
                    ) { Text("儲存") }
                }
            }
        }
    }
}

@Composable
internal fun WeightChart(history: List<WeighIn>, label: String = "體重", unit: String = "公斤") {
    val line = LocalBrandPalette.current.heroRing
    val dotFill = LocalBrandPalette.current.surface
    val first = history.first().epochDay
    val span = (history.last().epochDay - first).coerceAtLeast(1)
    val min = history.minOf { it.kg } - 0.5
    val max = history.maxOf { it.kg } + 0.5
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .semantics { contentDescription = "${label}趨勢，從 %.1f 到 %.1f %s".format(history.first().kg, history.last().kg, unit) },
    ) {
        fun point(w: WeighIn) = Offset(
            x = size.width * (w.epochDay - first) / span,
            y = (size.height * (1 - (w.kg - min) / (max - min))).toFloat(),
        )
        val path = Path()
        history.forEachIndexed { i, w ->
            val p = point(w)
            if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
        }
        val area = Path().apply {
            addPath(path)
            lineTo(point(history.last()).x, size.height)
            lineTo(point(history.first()).x, size.height)
            close()
        }
        drawPath(area, brush = Brush.verticalGradient(listOf(line.copy(alpha = 0.28f), line.copy(alpha = 0f))))
        drawPath(path, color = line, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        history.forEach {
            drawCircle(color = dotFill, radius = 4.dp.toPx(), center = point(it))
            drawCircle(color = line, radius = 4.dp.toPx(), center = point(it), style = Stroke(width = 2.dp.toPx()))
        }
    }
}

private fun goalTypeLabel(type: app.fitbite.core.model.GoalType): String = when (type) {
    app.fitbite.core.model.GoalType.LOSE -> "減重"
    app.fitbite.core.model.GoalType.MAINTAIN -> "維持"
    app.fitbite.core.model.GoalType.GAIN -> "增重"
}
