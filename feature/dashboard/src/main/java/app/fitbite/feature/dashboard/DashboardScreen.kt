package app.fitbite.feature.dashboard

import androidx.compose.runtime.LaunchedEffect
import app.fitbite.core.data.PetEventStore
import app.fitbite.core.domain.DiaryMath
import app.fitbite.core.designsystem.component.NoticeHost
import app.fitbite.core.data.PlanEntry
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.foundation.layout.widthIn
import app.fitbite.core.designsystem.component.isLargeText
import app.fitbite.core.designsystem.component.TwoColumnWidth
import app.fitbite.core.designsystem.component.LocalBarInset
import app.fitbite.core.designsystem.component.LocalWindowShape
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.IconButton
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.offset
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
import app.fitbite.core.designsystem.theme.HomeLayout
import app.fitbite.core.designsystem.theme.LocalBrandPalette
import app.fitbite.core.domain.Hydration
import app.fitbite.core.domain.MealStamps
import app.fitbite.core.domain.TargetAdjust
import app.fitbite.core.model.DayClock
import app.fitbite.core.model.MealType
import app.fitbite.core.model.NutritionTarget
import app.fitbite.feature.health.HealthRepository
import app.fitbite.feature.health.HealthState
import app.fitbite.core.data.RewardStore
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
        scope.launch {
            val next = health.load()
            // 偶爾讀失敗時留著剛剛的數字，不要整格變空白。
            if (next != HealthState.Failed || state !is HealthState.Connected) state = next
        }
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
    onOpenMail: () -> Unit,
    onOpenFasting: () -> Unit,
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
    val rewards by remember { RewardStore.getInstance(context) }.state.collectAsStateWithLifecycle()
    val eventStore = remember { PetEventStore.getInstance(context) }
    val events by eventStore.events.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { eventStore.refresh() }
    val pixelPet by remember { AppearanceRepository.getInstance(context).pixelPet }.collectAsStateWithLifecycle(initialValue = true)

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val notify: (String, () -> Unit) -> Unit = { message, undo ->
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(message, actionLabel = "復原", duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) undo()
        }
    }

    Box(modifier.fillMaxSize()) {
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
                onStopFasting = viewModel::stopFasting,
                onOpenFasting = onOpenFasting,
                onLogMeal = { picks, name ->
                    val meal = it.nextMeal?.meal ?: DiaryMath.defaultMealType(it.hour)
                    viewModel.log(picks, meal) { undo -> notify("已把 $name 記到${meal.labelZh}", undo) }
                },
                onEatPlanned = { p -> viewModel.eatPlanned(p) { undo -> notify("已把 ${p.slot.name} 記到${p.slot.meal.labelZh}", undo) } },
                newMail = rewards.newMail(events, DayClock.today().toEpochDay()),
                onOpenMail = onOpenMail,
                newsSlot = newsSlot,
                bottomSlot = bottomSlot,
            )
        }
        NoticeHost(snackbar)
    }
}

/**
 * 首頁只回答：還能吃多少、夥伴好不好、三餐和喝水記了沒、下一餐吃什麼。版面跟著主題換，內容都一樣。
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
    onStopFasting: () -> Unit = {},
    onOpenFasting: () -> Unit = {},
    onLogMeal: (List<MealPick>, String) -> Unit = { _, _ -> },
    onEatPlanned: (PlanEntry) -> Unit = {},
    /** 信箱裡還有幾份禮物沒領。 */
    newMail: Int = 0,
    onOpenMail: () -> Unit = {},
    newsSlot: @Composable () -> Unit = {},
    bottomSlot: @Composable () -> Unit = {},
) {
    val layout = LocalBrandPalette.current.layout
    val margin = Modifier.padding(horizontal = if (layout == HomeLayout.BENTO) 16.dp else 20.dp)
    // 信箱裡都是夥伴的禮物，藏起夥伴的人看不到。
    val mail: @Composable (Modifier) -> Unit = { if (state.mascotVisible) MailButton(newMail, onOpenMail, it) }
    val notice: @Composable () -> Unit = {
        val low = state.lowIntakeKcal
        val adjust = state.adjust
        when {
            low != null -> LowIntakeCard(low, onDismissLowIntake, onStopFasting.takeIf { state.fasting != null })
            adjust != null -> AdjustCard(adjust, state.target.kcal, onAnswerAdjust)
            else -> newsSlot()
        }
    }
    val list: @Composable () -> Unit = { TodayList(state, healthState, onOpenDiary, onAddMeal, onAddWater, onOpenHealth) }
    val nextMeal: @Composable (Color) -> Unit = {
        NextMealCell(state.nextMeal, state.planned, state.dietSummary, onShuffleMeal, onOpenPlanner, onLogMeal, onEatPlanned, it, state.fasting)
    }

    val wide = LocalWindowShape.current.wide
    val gap = Arrangement.spacedBy(12.dp)
    Column(
        modifier = modifier
            .fillMaxSize()
            .then(if (layout == HomeLayout.ONSEN) Modifier.skyBehindStatusBar() else Modifier)
            .verticalScroll(rememberScrollState())
            .padding(top = if (layout == HomeLayout.ONSEN) 0.dp else 12.dp, bottom = 24.dp + LocalBarInset.current),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = gap,
    ) {
        when (layout) {
            HomeLayout.BENTO -> {
                val pet: @Composable () -> Unit = {
                    PetRow(state, healthState, pixelPet, onOpenPet, onRecord, onAddWater, onPet, onOpenHealth)
                }
                if (wide) TwoColumns(
                    left = {
                        Column(margin, verticalArrangement = gap) {
                            Header(state.yesterdayLine, mail)
                            notice()
                            BentoBox {
                                CaloriesCell(state, onOpenFasting)
                                MealsCell(state, onOpenDiary, onAddMeal)
                                nextMeal(MaterialTheme.colorScheme.surface)
                            }
                        }
                    },
                    right = {
                        Column(margin, verticalArrangement = gap) {
                            BentoBox { pet() }
                            bottomSlot()
                        }
                    },
                ) else Column(margin, verticalArrangement = gap) {
                    Header(state.yesterdayLine, mail)
                    notice()
                    BentoBox {
                        CaloriesCell(state, onOpenFasting)
                        pet()
                        MealsCell(state, onOpenDiary, onAddMeal)
                        nextMeal(MaterialTheme.colorScheme.surface)
                    }
                    bottomSlot()
                }
            }

            else -> {
                val plain = layout == HomeLayout.PLAIN
                if (!plain) OnsenScene(state, onOpenPet, mail)
                val top: @Composable () -> Unit = {
                    Column(margin, verticalArrangement = gap) {
                        if (plain) PlainHero(state, onOpenPet, mail) else MacroRow(state)
                        state.fasting?.let { FastingStrip(it, onOpenFasting) }
                        notice()
                    }
                }
                val next: @Composable () -> Unit = {
                    Column(margin) { nextMeal(MaterialTheme.colorScheme.run { if (plain) surfaceContainer else tertiaryContainer }) }
                }
                if (wide) TwoColumns(
                    left = { top(); next() },
                    right = { list(); Column(margin) { bottomSlot() } },
                ) else {
                    top()
                    list()
                    next()
                    Column(margin) { bottomSlot() }
                }
            }
        }
    }
}

/** 寬螢幕的首頁：左右兩欄各自往下排。 */
@Composable
private fun TwoColumns(left: @Composable () -> Unit, right: @Composable () -> Unit) {
    Row(modifier = Modifier.widthIn(max = TwoColumnWidth).fillMaxWidth()) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) { left() }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) { right() }
    }
}

/** 便當盒的第二排：寵物機在左，喝水和走路在右；隱藏夥伴時只剩右邊兩格。 */
@Composable
private fun PetRow(
    state: DashboardUiState,
    healthState: HealthState?,
    pixelPet: Boolean,
    onOpenPet: () -> Unit,
    onRecord: () -> Unit,
    onAddWater: (Int) -> Unit,
    onPet: () -> Unit,
    onOpenHealth: () -> Unit,
) {
    val water: @Composable (Modifier) -> Unit = { WaterCell(state.waterMl, state.waterGoalMl, state.waterStreak, onAddWater, it) }
    val steps: @Composable (Modifier) -> Unit = { StepsCell(healthState, onOpenHealth, it) }
    if (state.mascotVisible && isLargeText()) {
        // 字體放大時並排會擠在一起：寵物機自己一排，喝水和走路在下面。
        PetDevice(
            state = state,
            needs = petNeeds(state, healthState),
            onOpen = onOpenPet,
            onFeed = onRecord,
            onDrink = { onAddWater(Hydration.CUP_ML) },
            onPet = onPet,
            pixelated = pixelPet,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(BentoGap),
    ) {
        if (state.mascotVisible && !isLargeText()) {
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
}

@Composable
internal fun todayLabel(): String = remember {
    DayClock.today().format(DateTimeFormatter.ofPattern("M 月 d 日 EEEE", Locale.TRADITIONAL_CHINESE))
}

@Composable
private fun Header(yesterdayLine: String?, mail: @Composable (Modifier) -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 6.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text("今天", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.alignByBaseline().weight(1f))
            Text(
                todayLabel(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.alignByBaseline(),
            )
            mail(Modifier.padding(start = 4.dp).offset(x = 8.dp).align(Alignment.CenterVertically))
        }
        yesterdayLine?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** 右上角的信封；有禮物沒領時多一個紅點。 */
@Composable
private fun MailButton(count: Int, onClick: () -> Unit, modifier: Modifier) {
    val rim = MaterialTheme.colorScheme.background
    IconButton(onClick, modifier.size(44.dp)) {
        FitIcon(
            FitIcons.EnvelopeSimple,
            Modifier.size(24.dp).drawWithContent {
                drawContent()
                if (count > 0) {
                    val at = Offset(size.width - 2.dp.toPx(), 4.dp.toPx())
                    drawCircle(rim, 6.5.dp.toPx(), at)
                    drawCircle(Color(0xFFE5342B), 4.5.dp.toPx(), at)
                }
            },
            description = if (count > 0) "信箱，有 $count 份禮物可以領" else "信箱",
        )
    }
}

/** 最大的一格：還可以吃多少。 */
@Composable
private fun CaloriesCell(state: DashboardUiState, onOpenFasting: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val remaining = state.target.kcal - state.consumedKcal
    BentoCell(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            Text(
                if (remaining >= 0) "還可以吃（大卡）" else "已超過（大卡）",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            val macros: @Composable (Modifier) -> Unit = { modifier ->
                Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MacroStat("蛋白質", state.consumedProteinG, state.target.proteinG, Modifier.weight(1f), state.partial.protein)
                    MacroStat("碳水", state.consumedCarbG, state.target.carbG, Modifier.weight(1f), state.partial.carb)
                    MacroStat("脂肪", state.consumedFatG, state.target.fatG, Modifier.weight(1f), state.partial.fat)
                }
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    "%,d".format(abs(remaining)),
                    style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 56.sp, lineHeight = 62.sp),
                    maxLines = 1,
                )
                if (!isLargeText()) macros(Modifier.weight(1f).padding(bottom = 8.dp))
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
            if (isLargeText()) macros(Modifier.padding(top = 12.dp))
            state.fasting?.let { FastingStrip(it, onOpenFasting, Modifier.padding(top = 12.dp, bottom = 2.dp)) }
        }
    }
}

@Composable
internal fun MacroStat(label: String, grams: Int, target: Int, modifier: Modifier = Modifier, partial: Boolean = false) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Meter(fractionOf(grams, target), MaterialTheme.colorScheme.onSurface, 5.dp)
        Text(
            "${DiaryMath.amount(grams, partial)}/$target",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.semantics { contentDescription = "$label ${if (partial) "至少 " else ""}$grams 公克，目標 $target 公克" },
        )
    }
}

internal fun fractionOf(value: Int, target: Int): Float = if (target <= 0) 0f else (value.toFloat() / target).coerceIn(0f, 1f)

@Composable
internal fun Meter(fraction: Float, color: Color, height: Dp, modifier: Modifier = Modifier) {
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
    val brand = LocalBrandPalette.current
    val soft = brand.onSideCell.copy(alpha = 0.72f)
    BentoCell(modifier = modifier, color = brand.sideCell, contentColor = brand.onSideCell) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(
                if (streak >= 2) "喝水連 $streak 天" else "喝水",
                style = MaterialTheme.typography.bodyMedium,
                color = soft,
            )
            Text("%,d".format(ml), style = MaterialTheme.typography.headlineSmall)
            Text("/ %,d ml".format(goalMl), style = MaterialTheme.typography.bodySmall, color = soft)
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
                        LocalBrandPalette.current.onSideCell.copy(alpha = if (i < filled) 1f else 0.15f),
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
        Text(symbol, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.alpha(if (enabled) 1f else 0.35f))
    }
}

@Composable
private fun StepsCell(health: HealthState?, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val brand = LocalBrandPalette.current
    val soft = brand.onSideCell.copy(alpha = 0.72f)
    BentoCell(modifier = modifier, color = brand.sideCell, contentColor = brand.onSideCell, onClick = onOpen) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text("走路", style = MaterialTheme.typography.bodyMedium, color = soft)
            when (health) {
                is HealthState.Connected -> {
                    Text("%,d".format(health.today.steps), style = MaterialTheme.typography.headlineSmall)
                    Text(if (health.today.activeKcal > 0) "步，${health.today.activeKcal} 大卡" else "步", style = MaterialTheme.typography.bodySmall, color = soft)
                }
                null -> Unit
                HealthState.Failed -> Text("暫時讀不到", style = MaterialTheme.typography.titleMedium)
                else -> Text("連接步數", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

/** 三餐固定顯示，點心和宵夜有記才出現。 */
@Composable
private fun MealsCell(state: DashboardUiState, onOpenDiary: () -> Unit, onAddMeal: (MealType) -> Unit) {
    val meals = MealType.entries.filter { it in MealStamps.MAIN || it in state.mealsLogged }
    val brand = LocalBrandPalette.current
    BentoCell(modifier = Modifier.fillMaxWidth(), color = brand.mealsCell, contentColor = brand.onMealsCell) {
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
                        color = brand.onMealsCell.copy(alpha = 0.75f),
                    )
                    Box(modifier = Modifier.heightIn(min = 30.dp), contentAlignment = Alignment.Center) {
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
