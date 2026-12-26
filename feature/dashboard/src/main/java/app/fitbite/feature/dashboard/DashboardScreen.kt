package app.fitbite.feature.dashboard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.fitbite.core.data.OutfitStore
import app.fitbite.core.designsystem.component.AddButton
import app.fitbite.core.designsystem.component.CalorieRing
import app.fitbite.core.designsystem.component.FitIcons
import app.fitbite.core.designsystem.component.GroupCard
import app.fitbite.core.designsystem.component.IconRow
import app.fitbite.core.designsystem.component.MacroBar
import app.fitbite.core.designsystem.component.PillButton
import app.fitbite.core.designsystem.component.RowDivider
import app.fitbite.core.designsystem.component.cardShadow
import app.fitbite.core.designsystem.component.heroBackground
import app.fitbite.core.designsystem.theme.FitBiteTheme
import app.fitbite.core.designsystem.theme.LocalBrandPalette
import app.fitbite.core.designsystem.theme.LocalMacroColors
import app.fitbite.core.domain.Hydration
import app.fitbite.core.domain.MealStamps
import app.fitbite.core.domain.TargetAdjust
import app.fitbite.core.mascot.MascotAnimation
import app.fitbite.core.model.DayClock
import app.fitbite.core.model.MealType
import app.fitbite.core.model.NutritionTarget
import app.fitbite.feature.health.HealthRepository
import app.fitbite.feature.health.HealthState
import app.fitbite.feature.health.HealthToday
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.util.Locale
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

    state?.let {
        DashboardScreen(
            state = it,
            healthState = healthState,
            onOpenDiary = onOpenDiary,
            onAddMeal = onAddMeal,
            onOpenPet = onOpenPet,
            onOpenHealth = onOpenHealth,
            onAddWater = viewModel::addWater,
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
 * 首頁只回答三件事：今天還能吃多少、哪一餐還沒記、下一餐吃什麼。
 * 提醒一次最多一則；夥伴的互動在夥伴頁，報表在日記頁。
 */
@Composable
fun DashboardScreen(
    state: DashboardUiState,
    modifier: Modifier = Modifier,
    healthState: HealthState? = null,
    onOpenDiary: () -> Unit = {},
    onAddMeal: (MealType) -> Unit = {},
    onOpenPet: () -> Unit = {},
    onOpenHealth: () -> Unit = {},
    onAddWater: (Int) -> Unit = {},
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
            .padding(horizontal = 20.dp)
            .padding(top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        HeroCard(state)

        val low = state.lowIntakeKcal
        val adjust = state.adjust
        when {
            low != null -> LowIntakeCard(low, onDismissLowIntake)
            adjust != null -> AdjustCard(adjust, state.target.kcal, onAnswerAdjust)
            else -> newsSlot()
        }

        if (state.mascotVisible) PetStrip(state, healthState, onOpenPet)

        GroupCard {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                TodayMeals(state, onOpenDiary, onAddMeal)
                RowDivider()
                WaterRow(state.waterMl, state.waterGoalMl, state.waterStreak, onAddWater)
                if (healthState is HealthState.Connected) {
                    RowDivider()
                    ActivityRow(healthState.today, onOpenHealth)
                }
            }
        }

        NextMealCard(state.nextMeal, state.dietSummary, onShuffleMeal, onOpenPlanner)
        bottomSlot()
    }
}

@Composable
private fun HeroCard(state: DashboardUiState) {
    val brand = LocalBrandPalette.current
    val macro = LocalMacroColors.current
    val today = remember {
        DayClock.today().format(DateTimeFormatter.ofPattern("M 月 d 日 EEEE", Locale.TRADITIONAL_CHINESE))
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .cardShadow(MaterialTheme.shapes.extraLarge)
            .heroBackground(MaterialTheme.shapes.extraLarge)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column {
            Text(text = today, style = MaterialTheme.typography.titleMedium, color = brand.onHero)
            state.yesterdayLine?.let {
                Text(text = it, style = MaterialTheme.typography.bodyMedium, color = brand.onHero.copy(alpha = 0.8f))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            CalorieRing(consumedKcal = state.consumedKcal, targetKcal = state.target.kcal, size = 148.dp)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                MacroBar("蛋白質", state.consumedProteinG, state.target.proteinG, macro.protein)
                MacroBar("碳水", state.consumedCarbG, state.target.carbG, macro.carb)
                MacroBar("脂肪", state.consumedFatG, state.target.fatG, macro.fat)
            }
        }
        Text(
            text = "已吃 %,d，目標 %,d 大卡".format(state.consumedKcal, state.target.kcal),
            style = MaterialTheme.typography.bodyMedium,
            color = brand.onHero.copy(alpha = 0.8f),
        )
    }
}

/** 夥伴在首頁只佔一條，點進去才是完整的互動頁。 */
@Composable
private fun PetStrip(state: DashboardUiState, healthState: HealthState?, onOpen: () -> Unit) {
    val context = LocalContext.current
    val outfit by remember { OutfitStore.getInstance(context) }.outfit.collectAsStateWithLifecycle()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "看${state.mascot.nameZh}", onClick = onOpen),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MascotAnimation(
            mascot = state.mascot,
            action = state.mood.action,
            outfit = outfit,
            modifier = Modifier.size(88.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = petMessage(state.mascot, state.mood, petNeeds(state, healthState), state.hour),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = listOfNotNull(
                    "${state.mascot.nameZh} Lv.${state.growth.level}",
                    state.streakDays.takeIf { it > 0 }?.let { "連續記錄 $it 天" },
                ).joinToString("，"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** 三餐固定顯示，點心和宵夜有記才出現。 */
@Composable
private fun TodayMeals(state: DashboardUiState, onOpenDiary: () -> Unit, onAddMeal: (MealType) -> Unit) {
    val meals = MealType.entries.filter { it in MealStamps.MAIN || it in state.mealsLogged }
    meals.forEachIndexed { i, meal ->
        val entries = state.entriesByMeal[meal].orEmpty()
        if (i > 0) RowDivider()
        if (entries.isEmpty()) {
            IconRow(FitIcons.of(meal), meal.labelZh, subtitle = "還沒記", onClick = { onAddMeal(meal) }) {
                AddButton("記錄${meal.labelZh}", onClick = { onAddMeal(meal) })
            }
        } else {
            IconRow(
                icon = FitIcons.of(meal),
                title = meal.labelZh,
                subtitle = entries.joinToString("、") { it.name },
                onClick = onOpenDiary,
                onClickLabel = "看今天的日記",
            ) {
                Text("${entries.sumOf { it.kcal }.roundToInt()}", style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}

@Composable
private fun WaterRow(ml: Int, goalMl: Int, streak: Int, onAdd: (Int) -> Unit) {
    IconRow(
        icon = FitIcons.DropFill,
        title = "喝水 %,d".format(ml),
        subtitle = if (streak >= 2) "目標 %,d ml，連續 %d 天達標".format(goalMl, streak) else "目標 %,d ml".format(goalMl),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onAdd(-Hydration.CUP_ML) }, enabled = ml > 0) {
                Text("−", style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { contentDescription = "少一杯" })
            }
            PillButton("＋1 杯", { onAdd(Hydration.CUP_ML) })
        }
    }
}

@Composable
private fun ActivityRow(today: HealthToday, onOpen: () -> Unit) {
    IconRow(
        icon = FitIcons.SneakerMove,
        title = "%,d 步".format(today.steps),
        subtitle = listOfNotNull(
            "消耗 ${today.activeKcal} 大卡",
            today.exerciseMinutes?.let { "運動 $it 分鐘" },
            today.sleepMinutes?.let { "睡 ${it / 60} 小時 ${it % 60} 分" },
        ).joinToString("、"),
        onClick = onOpen,
        onClickLabel = "看健康資料",
    )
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
