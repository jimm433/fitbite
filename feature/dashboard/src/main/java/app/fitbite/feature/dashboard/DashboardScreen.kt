package app.fitbite.feature.dashboard

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.fitbite.core.data.AppearanceRepository
import app.fitbite.core.designsystem.component.BentoBox
import app.fitbite.core.designsystem.component.BentoCell
import app.fitbite.core.designsystem.component.BentoGap
import app.fitbite.core.designsystem.component.FitIcon
import app.fitbite.core.designsystem.component.FitIcons
import app.fitbite.core.designsystem.theme.FitBiteTheme
import app.fitbite.core.designsystem.theme.LocalBrandPalette
import app.fitbite.core.domain.Hydration
import app.fitbite.core.domain.MealStamps
import app.fitbite.core.domain.TargetAdjust
import app.fitbite.core.model.DayClock
import app.fitbite.core.model.MealType
import app.fitbite.core.model.NutritionTarget
import app.fitbite.feature.health.HealthRepository
import app.fitbite.feature.health.HealthState
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** 讀取健康資料；每次回到畫面重新讀，步數才會跟上。 */
@Composable
internal fun rememberHealthState(): HealthState? {
    val context = LocalContext.current
    val health = remember { HealthRepository(context.applicationContext) }
    var state by remember { mutableStateOf<HealthState?>(null) }
    val scope = rememberCoroutineScope()
    LifecycleResumeEffect(Unit) {
        scope.launch { state = runCatching { health.load() }.getOrNull() }
        onPauseOrDispose { }
    }
    return state
}

@Composable
fun DashboardRoute(
    onOpenDiary: () -> Unit,
    onAddMeal: (MealType) -> Unit,
    onRecord: () -> Unit,
    onOpenPet: () -> Unit,
    onOpenHealth: () -> Unit,
    onOpenPlanner: () -> Unit,
    modifier: Modifier = Modifier,
    /** 沒有更重要的提醒時顯示的一則消息（例如好友來訪）。 */
    newsSlot: @Composable () -> Unit = {},
    /** 清單最後的額外內容（例如每日小任務）。 */
    bottomSlot: @Composable () -> Unit = {},
    viewModel: DashboardViewModel = viewModel(factory = DashboardViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val healthState = rememberHealthState()
    val context = LocalContext.current
    val pixelPet by remember { AppearanceRepository.getInstance(context).pixelPet }.collectAsStateWithLifecycle(initialValue = true)

    state?.let {
        DashboardScreen(
            state = it,
            healthState = healthState,
            onOpenDiary = onOpenDiary,
            onAddMeal = onAddMeal,
            onRecord = onRecord,
            onOpenPet = onOpenPet,
            onOpenHealth = onOpenHealth,
            onAddWater = viewModel::addWater,
            onPet = viewModel::petMascot,
            pixelPet = pixelPet,
            onOpenPlanner = onOpenPlanner,
            onShuffleMeal = viewModel::shuffleNextMeal,
            onAnswerAdjust = viewModel::answerAdjust,
            onDismissLowIntake = viewModel::dismissLowIntake,
            modifier = modifier,
            newsSlot = newsSlot,
            bottomSlot = bottomSlot,
        )
    }
}

/**
 * 首頁是一個便當盒，一格只講一件事：還能吃多少、夥伴與喝水走路、三餐、下一餐。
 * 提醒一次最多一則；報表在日記頁。
 */
@Composable
fun DashboardScreen(
    state: DashboardUiState,
    modifier: Modifier = Modifier,
    healthState: HealthState? = null,
    onOpenDiary: () -> Unit = {},
    onAddMeal: (MealType) -> Unit = {},
    onRecord: () -> Unit = {},
    onOpenPet: () -> Unit = {},
    onOpenHealth: () -> Unit = {},
    onAddWater: (Int) -> Unit = {},
    onPet: () -> Unit = {},
    pixelPet: Boolean = true,
    onShuffleMeal: () -> Unit = {},
    onOpenPlanner: () -> Unit = {},
    onAnswerAdjust: (TargetAdjust.Proposal, Boolean) -> Unit = { _, _ -> },
    onDismissLowIntake: () -> Unit = {},
    newsSlot: @Composable () -> Unit = {},
    bottomSlot: @Composable () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Header(state.yesterdayLine)

        val low = state.lowIntakeKcal
        val adjust = state.adjust
        when {
            low != null -> LowIntakeCard(low, onDismissLowIntake)
            adjust != null -> AdjustCard(adjust, state.target.kcal, onAnswerAdjust)
            else -> newsSlot()
        }

        BentoBox {
            CaloriesCell(state)
            val water: @Composable (Modifier) -> Unit = { WaterCell(state.waterMl, state.waterGoalMl, state.waterStreak, onAddWater, it) }
            val steps: @Composable (Modifier) -> Unit = { StepsCell(healthState, onOpenHealth, it) }
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(BentoGap),
            ) {
                if (state.mascotVisible) {
                    PetDevice(
                        state = state,
                        needs = petNeeds(state, healthState),
                        onOpen = onOpenPet,
                        onFeed = onRecord,
                        onDrink = { onAddWater(Hydration.CUP_ML) },
                        onPet = onPet,
                        pixelated = pixelPet,
                        modifier = Modifier.weight(1.72f).fillMaxHeight(),
                    )
                    Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(BentoGap)) {
                        water(Modifier.fillMaxWidth())
                        steps(Modifier.fillMaxWidth().weight(1f))
                    }
                } else {
                    water(Modifier.weight(1f).fillMaxHeight())
                    steps(Modifier.weight(1f).fillMaxHeight())
                }
            }
            MealsCell(state, onOpenDiary, onAddMeal)
            NextMealCell(state.nextMeal, state.dietSummary, onShuffleMeal, onOpenPlanner)
        }
        bottomSlot()
    }
}

@Composable
private fun Header(yesterdayLine: String?) {
    val today = remember {
        DayClock.today().format(DateTimeFormatter.ofPattern("M 月 d 日 EEEE", Locale.TRADITIONAL_CHINESE))
    }
    Column(modifier = Modifier.padding(horizontal = 6.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text("今天", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.alignByBaseline().weight(1f))
            Text(
                today,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.alignByBaseline(),
            )
        }
        yesterdayLine?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** 最大的一格：還可以吃多少。 */
@Composable
private fun CaloriesCell(state: DashboardUiState) {
    val colors = MaterialTheme.colorScheme
    val remaining = state.target.kcal - state.consumedKcal
    BentoCell(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            Text(
                if (remaining >= 0) "還可以吃（大卡）" else "已超過（大卡）",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    "%,d".format(abs(remaining)),
                    style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 56.sp, lineHeight = 62.sp),
                    maxLines = 1,
                )
                Row(
                    modifier = Modifier.weight(1f).padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MacroStat("蛋白質", state.consumedProteinG, state.target.proteinG, Modifier.weight(1f))
                    MacroStat("碳水", state.consumedCarbG, state.target.carbG, Modifier.weight(1f))
                    MacroStat("脂肪", state.consumedFatG, state.target.fatG, Modifier.weight(1f))
                }
            }
            Meter(
                fraction = fractionOf(state.consumedKcal, state.target.kcal),
                color = if (remaining >= 0) LocalBrandPalette.current.highlight else colors.error,
                height = 12.dp,
                modifier = Modifier.padding(top = 6.dp),
            )
            Text(
                "已吃 %,d，目標 %,d".format(state.consumedKcal, state.target.kcal),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
private fun MacroStat(label: String, grams: Int, target: Int, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Meter(fractionOf(grams, target), MaterialTheme.colorScheme.onSurface, 5.dp)
        Text(
            "$grams/$target",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.semantics { contentDescription = "$label $grams 公克，目標 $target 公克" },
        )
    }
}

private fun fractionOf(value: Int, target: Int): Float = if (target <= 0) 0f else (value.toFloat() / target).coerceIn(0f, 1f)

@Composable
private fun Meter(fraction: Float, color: Color, height: Dp, modifier: Modifier = Modifier) {
    val track = MaterialTheme.colorScheme.surfaceContainerHigh
    val shown by animateFloatAsState(fraction, tween(600), label = "meter")
    Canvas(modifier.fillMaxWidth().height(height)) {
        val r = CornerRadius(size.height / 2)
        drawRoundRect(track, cornerRadius = r)
        if (shown > 0f) drawRoundRect(color, size = Size((size.width * shown).coerceAtLeast(size.height), size.height), cornerRadius = r)
    }
}

@Composable
private fun WaterCell(ml: Int, goalMl: Int, streak: Int, onAdd: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    BentoCell(modifier = modifier, color = colors.surfaceContainer) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(
                if (streak >= 2) "喝水連 $streak 天" else "喝水",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
            Text("%,d".format(ml), style = MaterialTheme.typography.headlineSmall)
            Text("/ %,d ml".format(goalMl), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            Cups(ml, goalMl)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                CupButton("−", "少一杯水", enabled = ml > 0) { onAdd(-Hydration.CUP_ML) }
                CupButton("＋", "多一杯水") { onAdd(Hydration.CUP_ML) }
            }
        }
    }
}

/** 一格一杯，最多畫 10 格。 */
@Composable
private fun Cups(ml: Int, goalMl: Int) {
    val total = ((goalMl + Hydration.CUP_ML - 1) / Hydration.CUP_ML).coerceIn(1, 10)
    val filled = if (ml >= goalMl) total else (ml * total / goalMl.coerceAtLeast(1))
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        repeat(total) { i ->
            Box(
                Modifier
                    .weight(1f)
                    .height(12.dp)
                    .background(
                        if (i < filled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(2.dp),
                    ),
            )
        }
    }
}

@Composable
private fun CupButton(symbol: String, description: String, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(enabled = enabled, onClickLabel = description, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, style = MaterialTheme.typography.titleMedium, modifier = Modifier.alpha(if (enabled) 1f else 0.35f))
    }
}

@Composable
private fun StepsCell(health: HealthState?, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    BentoCell(modifier = modifier, color = colors.surfaceContainer, onClick = onOpen) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text("走路", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            when (health) {
                is HealthState.Connected -> {
                    Text("%,d".format(health.today.steps), style = MaterialTheme.typography.headlineSmall)
                    Text("步，${health.today.activeKcal} 大卡", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
                null -> Unit
                else -> Text("連接步數", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

/** 三餐固定顯示，點心和宵夜有記才出現。 */
@Composable
private fun MealsCell(state: DashboardUiState, onOpenDiary: () -> Unit, onAddMeal: (MealType) -> Unit) {
    val meals = MealType.entries.filter { it in MealStamps.MAIN || it in state.mealsLogged }
    BentoCell(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            meals.forEach { meal ->
                val entries = state.entriesByMeal[meal].orEmpty()
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.medium)
                        .clickable(onClickLabel = if (entries.isEmpty()) "記錄${meal.labelZh}" else "看今天的日記") {
                            if (entries.isEmpty()) onAddMeal(meal) else onOpenDiary()
                        }
                        .padding(vertical = 8.dp),
                ) {
                    FitIcon(FitIcons.of(meal), Modifier.size(26.dp))
                    Text(
                        meal.labelZh,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Box(modifier = Modifier.height(30.dp), contentAlignment = Alignment.Center) {
                        if (entries.isEmpty()) {
                            Box(
                                Modifier.size(28.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) { FitIcon(FitIcons.Plus, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onPrimary) }
                        } else {
                            Text("%,d".format(entries.sumOf { it.kcal }.roundToInt()), style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DashboardPreview() {
    FitBiteTheme {
        DashboardScreen(
            DashboardUiState(
                target = NutritionTarget(kcal = 1_268, proteinG = 96, carbG = 112, fatG = 35),
                consumedKcal = 860,
                consumedProteinG = 42,
                consumedCarbG = 105,
                consumedFatG = 24,
            ),
        )
    }
}
