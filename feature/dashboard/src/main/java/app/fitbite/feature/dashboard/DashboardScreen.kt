package app.fitbite.feature.dashboard

import app.fitbite.core.model.DayClock
import app.fitbite.core.data.OutfitStore
import app.fitbite.core.designsystem.component.cardShadow
import app.fitbite.core.designsystem.component.heroBackground
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.fitbite.feature.health.HealthRepository
import app.fitbite.feature.health.HealthState
import app.fitbite.feature.health.HealthToday
import kotlinx.coroutines.launch
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import app.fitbite.core.domain.MascotMood
import app.fitbite.core.domain.NextMeal
import app.fitbite.core.domain.TargetAdjust
import app.fitbite.core.domain.Hydration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import app.fitbite.core.mascot.MascotAnimation
import app.fitbite.core.mascot.mascotPortrait
import app.fitbite.core.model.Mascot
import app.fitbite.core.model.MascotAction
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import app.fitbite.core.domain.PetGrowth
import app.fitbite.core.domain.PetCare
import app.fitbite.core.designsystem.component.PillButton
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.fitbite.core.designsystem.component.CalorieRing
import app.fitbite.core.designsystem.component.MacroBar
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.designsystem.theme.FitBiteTheme
import app.fitbite.core.designsystem.theme.LocalMacroColors
import app.fitbite.core.model.NutritionTarget
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DashboardRoute(
    modifier: Modifier = Modifier,
    /** 標題下方的額外內容（例如好友來訪）。 */
    topSlot: @Composable () -> Unit = {},
    onOpenPlanner: () -> Unit = {},
    viewModel: DashboardViewModel = viewModel(factory = DashboardViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val health = remember { HealthRepository(context.applicationContext) }
    var healthState by remember { mutableStateOf<HealthState?>(null) }
    val scope = rememberCoroutineScope()
    val reload: () -> Unit = { scope.launch { healthState = runCatching { health.load() }.getOrNull() } }
    val permissionLauncher = rememberLauncherForActivityResult(health.permissionContract()) { reload() }
    // 每次回到首頁重新讀取，步數才會跟上。
    LifecycleResumeEffect(Unit) {
        reload()
        onPauseOrDispose { }
    }

    state?.let {
        DashboardScreen(
            state = it,
            healthState = healthState,
            onConnectHealth = { permissionLauncher.launch(health.allPermissions) },
            onChooseMascot = viewModel::chooseMascot,
            onAddWater = viewModel::addWater,
            onMascotVisibleChange = viewModel::setMascotVisible,
            onPet = viewModel::petMascot,
            onOpenPlanner = onOpenPlanner,
            onShuffleMeal = viewModel::shuffleNextMeal,
            onAnswerAdjust = viewModel::answerAdjust,
            onDismissLowIntake = viewModel::dismissLowIntake,
            modifier = modifier,
            topSlot = topSlot,
        )
    }
}

@Composable
fun DashboardScreen(
    state: DashboardUiState,
    modifier: Modifier = Modifier,
    healthState: HealthState? = null,
    onConnectHealth: () -> Unit = {},
    onAddWater: (Int) -> Unit = {},
    onChooseMascot: (Mascot) -> Unit = {},
    onMascotVisibleChange: (Boolean) -> Unit = {},
    topSlot: @Composable () -> Unit = {},
    onPet: () -> Unit = {},
    onShuffleMeal: () -> Unit = {},
    onOpenPlanner: () -> Unit = {},
    onAnswerAdjust: (TargetAdjust.Proposal, Boolean) -> Unit = { _, _ -> },
    onDismissLowIntake: () -> Unit = {},
) {
    val macro = LocalMacroColors.current
    val today = remember {
        DayClock.today().format(DateTimeFormatter.ofPattern("M 月 d 日 EEEE", Locale.TRADITIONAL_CHINESE))
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(top = 24.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        HeroCard(today = today, consumed = state.consumedKcal, target = state.target.kcal, recap = state.yesterdayLine)

        state.lowIntakeKcal?.let { LowIntakeCard(it, onDismissLowIntake) }
        state.adjust?.let { AdjustCard(it, state.target.kcal, onAnswerAdjust) }

        topSlot()

        if (state.mascotVisible) {
            MascotCard(
                mascot = state.mascot,
                mood = state.mood,
                streakDays = state.streakDays,
                growth = state.growth,
                onChooseMascot = onChooseMascot,
                onHide = { onMascotVisibleChange(false) },
                needs = PetCare.needs(
                    mealsLogged = state.mealsLogged,
                    waterMl = state.waterMl,
                    waterGoalMl = state.waterGoalMl,
                    steps = (healthState as? HealthState.Connected)?.today?.steps,
                ),
                hour = state.hour,
                bond = PetCare.bond(state.petDays),
                pettedToday = state.pettedToday,
                onPet = onPet,
            )
        }

        Panel {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                SectionLabel("三大營養素")
                MacroBar("蛋白質", state.consumedProteinG, state.target.proteinG, macro.protein)
                MacroBar("碳水化合物", state.consumedCarbG, state.target.carbG, macro.carb)
                MacroBar("脂肪", state.consumedFatG, state.target.fatG, macro.fat)
            }
        }

        WaterPanel(ml = state.waterMl, goalMl = state.waterGoalMl, onAdd = onAddWater, streak = state.waterStreak)

        when (healthState) {
            is HealthState.Connected -> ActivityPanel(healthState.today)
            HealthState.NeedsPermission -> ConnectHealthPanel(onConnectHealth)
            else -> Unit
        }

        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            NextMealContent(state.nextMeal, state.dietSummary, onShuffleMeal, onOpenPlanner)
        }

        if (!state.mascotVisible) {
            TextButton(
                onClick = { onMascotVisibleChange(true) },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) { Text("讓夥伴回到首頁") }
        }
    }
}

@Composable
private fun GrowthLine(growth: PetGrowth.Level) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "Lv.${growth.level}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.width(8.dp))
        LinearProgressIndicator(
            progress = { growth.fraction },
            modifier = Modifier.weight(1f).height(4.dp).clip(CircleShape),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            drawStopIndicator = {},
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = growth.daysToNext?.let { "再記 $it 天升級" } ?: "最高等級",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MascotCard(
    mascot: Mascot,
    mood: MascotMood.Mood,
    streakDays: Int,
    growth: PetGrowth.Level,
    onChooseMascot: (Mascot) -> Unit,
    onHide: () -> Unit,
    needs: List<PetCare.Need> = emptyList(),
    hour: Int = 12,
    bond: PetCare.Bond = PetCare.bond(0),
    pettedToday: Boolean = false,
    onPet: () -> Unit = {},
) {
    // 點角色可以看其他動作；換角色或時段改變時回到預設動作。
    var tappedAction by remember(mascot, mood.action) { mutableStateOf<MascotAction?>(null) }
    var petLine by remember { mutableStateOf<String?>(null) }
    var picking by rememberSaveable { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val action = tappedAction ?: mood.action
    val context = androidx.compose.ui.platform.LocalContext.current
    val wardrobe = remember { OutfitStore.getInstance(context) }
    val outfit by wardrobe.outfit.collectAsStateWithLifecycle()
    var dressing by rememberSaveable { mutableStateOf(false) }

    if (dressing) {
        WardrobeSheet(mascot, outfit, growth.level, onWear = wardrobe::wear, onDismiss = { dressing = false })
    }

    Panel {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MascotAnimation(
                    mascot = mascot,
                    action = action,
                    outfit = outfit,
                    modifier = Modifier
                        .size(if (outfit.isPlain) 116.dp else 136.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .clickable(onClickLabel = "換個動作") {
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            petLine = null
                            val all = MascotAction.entries
                            tappedAction = all[(all.indexOf(action) + 1) % all.size]
                        },
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = mascot.nameZh, style = MaterialTheme.typography.titleMedium)
                        if (streakDays > 0) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "連續記錄 $streakDays 天",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier
                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .padding(horizontal = 10.dp, vertical = 3.dp),
                            )
                        }
                    }
                    GrowthLine(growth)
                    Text(
                        text = when {
                            petLine != null -> petLine!!
                            tappedAction != null -> "${mascot.nameZh}正在${action.labelZh}。"
                            mood.action == MascotAction.SLEEP || needs.isEmpty() -> mood.message
                            else -> PetCare.line(mascot.nameZh, needs, hour)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        text = "裝扮",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.extraSmall)
                            .clickable { dressing = true }
                            .padding(vertical = 6.dp),
                    )
                    Text(
                        text = if (picking) "完成" else "換夥伴",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.extraSmall)
                            .clickable { picking = !picking }
                            .padding(vertical = 6.dp),
                    )
                    }
                }
            }
            if (needs.isNotEmpty()) {
                PetNeedsRow(needs, modifier = Modifier.padding(top = 14.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "親密度：${bond.stage}",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Text(
                        text = bond.toNext?.let { "摸摸 ${bond.days} 天，再 $it 天升一階" } ?: "摸摸 ${bond.days} 天，已經是最親的了",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                PillButton(
                    text = if (pettedToday) "再摸一下 🤚" else "摸摸${mascot.nameZh} 🤚",
                    filled = !pettedToday,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        tappedAction = MascotAction.CHEER
                        petLine = PetCare.petLine(DayClock.today().toEpochDay())
                        onPet()
                    },
                )
            }
            AnimatedVisibility(visible = picking) {
                Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(Mascot.entries) { option ->
                            val selected = option == mascot
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(MaterialTheme.shapes.medium)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainer,
                                    )
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                        onChooseMascot(option)
                                    }
                                    .padding(6.dp),
                            ) {
                                Image(
                                    painter = painterResource(mascotPortrait(option)),
                                    contentDescription = option.nameZh,
                                    modifier = Modifier.size(56.dp),
                                )
                                Text(text = option.nameZh, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    TextButton(onClick = { picking = false; onHide() }) {
                        Text("先隱藏夥伴", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun WaterPanel(ml: Int, goalMl: Int, onAdd: (Int) -> Unit, streak: Int = 0) {
    val cups = (goalMl + Hydration.CUP_ML - 1) / Hydration.CUP_ML
    val filled = ml / Hydration.CUP_ML
    Panel {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    SectionLabel("喝水")
                    Text(text = "%,d / %,d ml".format(ml, goalMl), style = MaterialTheme.typography.titleLarge)
                    if (streak >= 2) {
                        Text(
                            text = "連續 $streak 天喝水達標 💧",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                TextButton(onClick = { onAdd(-Hydration.CUP_ML) }, enabled = ml > 0) { Text("−") }
                Text(
                    text = "+1 杯",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(onClickLabel = "喝了一杯 250 毫升") { onAdd(Hydration.CUP_ML) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
            // 一格一杯（250 ml）。
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(cups) { i ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(
                                if (i < filled) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.surfaceContainerHigh,
                            ),
                    )
                }
            }
        }
    }
}

/** 連續幾天吃太少的溫和提醒，不責備、不談體重。 */
@Composable
private fun LowIntakeCard(averageKcal: Int, onDismiss: () -> Unit) {
    Panel {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("最近吃得有點少，還好嗎？", style = MaterialTheme.typography.titleMedium)
            Text(
                "這 3 天平均約 $averageKcal 大卡，比身體每天需要的少。今天多加一份主食或豆魚蛋肉吧。" +
                    "如果是沒胃口或身體不舒服，建議找醫師或營養師聊聊。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("知道了") }
        }
    }
}

/** 每週目標調整建議，同意才會改。 */
@Composable
private fun AdjustCard(proposal: TargetAdjust.Proposal, currentKcal: Int, onAnswer: (TargetAdjust.Proposal, Boolean) -> Unit) {
    Panel {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("要調整每日目標嗎？", style = MaterialTheme.typography.titleMedium)
            Text(
                "${proposal.reason}。建議從 $currentKcal 改成 ${proposal.newKcal} 大卡，下週再看看。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(modifier = Modifier.align(Alignment.End)) {
                TextButton(onClick = { onAnswer(proposal, false) }) { Text("先不用") }
                TextButton(onClick = { onAnswer(proposal, true) }) { Text("調整") }
            }
        }
    }
}

@Composable
private fun NextMealContent(plan: NextMeal.Plan?, dietSummary: String, onShuffle: () -> Unit, onOpenPlanner: () -> Unit) {
    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (plan?.light == true) "想吃點東西的話" else "下一餐建議",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            if (plan != null) TextButton(onClick = onShuffle) { Text("換一批") }
        }
        if (dietSummary.isNotEmpty()) {
            Text(text = "已依你的偏好挑選：$dietSummary", style = MaterialTheme.typography.labelMedium)
        }
        if (plan == null || (plan.suggestions.isEmpty() && plan.eatOut.isEmpty())) {
            Text(text = if (dietSummary.isEmpty()) "記錄幾餐之後，這裡會依剩餘熱量推薦吃什麼。" else "符合偏好的選擇不多，可以到搜尋頁找找看。", style = MaterialTheme.typography.bodyMedium)
            return@Column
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
        TextButton(onClick = onOpenPlanner) { Text("排一週的三餐 ›") }
    }
}

@Composable
private fun ActivityPanel(today: HealthToday) {
    Panel {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SectionLabel("今天的活動 · Health Connect")
            Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                Metric(value = "%,d".format(today.steps), label = "步")
                Metric(value = "${today.activeKcal}", label = "活動消耗 大卡")
                today.latestWeightKg?.let { Metric(value = "%.1f".format(it), label = "最近體重 kg") }
            }
            val more = listOfNotNull(
                today.sleepMinutes?.let { "睡 ${it / 60} 小時 ${it % 60} 分" },
                today.exerciseMinutes?.let { "運動 $it 分鐘" },
                today.distanceKm?.let { "走了 %.1f 公里".format(it) },
            )
            if (more.isNotEmpty()) Text(text = more.joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "活動消耗只供參考，不會加進每日熱量目標。",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Metric(value: String, label: String) {
    Column {
        Text(text = value, style = MaterialTheme.typography.titleLarge)
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ConnectHealthPanel(onConnect: () -> Unit) {
    Panel {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = "連接 Health Connect", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "顯示 Samsung Health 記錄的步數、睡眠、運動和體重。資料不會上傳。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onConnect) { Text("連接") }
        }
    }
}

@Composable
private fun HeroCard(today: String, consumed: Int, target: Int, recap: String? = null) {
    val brand = app.fitbite.core.designsystem.theme.LocalBrandPalette.current
    val greeting = remember {
        when (java.time.LocalTime.now().hour) {
            in 5..10 -> "早安 ☀️"
            in 11..13 -> "午安，記得吃午餐"
            in 14..17 -> "下午好"
            else -> "晚安 🌙"
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .cardShadow(MaterialTheme.shapes.extraLarge)
            .heroBackground(MaterialTheme.shapes.extraLarge)
            .padding(horizontal = 22.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = today, style = MaterialTheme.typography.labelLarge, color = brand.onHero.copy(alpha = 0.7f))
            Text(text = greeting, style = MaterialTheme.typography.headlineMedium, color = brand.onHero)
            recap?.let {
                Text(text = it, style = MaterialTheme.typography.bodyMedium, color = brand.onHero.copy(alpha = 0.8f))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Surface(shape = androidx.compose.foundation.shape.CircleShape, color = MaterialTheme.colorScheme.surface, modifier = Modifier.cardShadow(androidx.compose.foundation.shape.CircleShape)) {
                CalorieRing(consumedKcal = consumed, targetKcal = target, size = 156.dp, modifier = Modifier.padding(6.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Stat(label = "已攝取", value = "$consumed")
                Stat(label = "每日目標", value = "$target")
            }
        }
    }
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

@Composable
private fun Stat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.titleLarge)
        Text(
            text = "$label · 大卡",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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

/** 夥伴今天的三個小需求：飽飽、水水、動動（有連健康資料才有）。 */
@Composable
private fun PetNeedsRow(needs: List<PetCare.Need>, modifier: Modifier = Modifier) {
    val fill = app.fitbite.core.designsystem.theme.LocalBrandPalette.current.heroRing
    val track = MaterialTheme.colorScheme.surfaceContainerHigh
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        needs.forEach { need ->
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "${need.emoji} ${need.label}${if (need.done) " ✓" else ""}",
                    style = MaterialTheme.typography.labelLarge,
                )
                Canvas(modifier = Modifier.fillMaxWidth().height(6.dp)) {
                    val r = CornerRadius(size.height / 2)
                    drawRoundRect(color = track, size = size, cornerRadius = r)
                    val w = size.width * need.fraction.coerceIn(0f, 1f)
                    if (w > 0f) drawRoundRect(color = fill, size = Size(w, size.height), cornerRadius = r)
                }
                Text(
                    text = need.detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
