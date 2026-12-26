package app.fitbite.feature.onboarding

import app.fitbite.core.designsystem.component.BackHeader
import app.fitbite.core.designsystem.component.cardShadow
import app.fitbite.core.designsystem.component.heroBackground
import app.fitbite.core.mascot.MascotAnimation
import app.fitbite.core.model.Mascot
import app.fitbite.core.model.MascotAction
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Alignment
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.fitbite.core.designsystem.component.ChipGroup
import app.fitbite.core.designsystem.component.NumberInputBox
import app.fitbite.core.designsystem.component.PrimaryButton
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.designsystem.component.SegmentedSelector
import app.fitbite.core.designsystem.component.SelectableCard
import app.fitbite.core.designsystem.component.ToggleRow
import app.fitbite.core.designsystem.theme.FitBiteTheme
import app.fitbite.core.model.ActivityLevel
import app.fitbite.core.model.DietType
import app.fitbite.core.model.FoodTag
import app.fitbite.core.model.GoalType
import app.fitbite.core.model.Sex

@Composable
fun OnboardingRoute(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    isEditing: Boolean = false,
    onBack: (() -> Unit)? = null,
    viewModel: OnboardingViewModel = viewModel(factory = OnboardingViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    OnboardingScreen(
        state = state,
        onChange = viewModel::update,
        onSave = { viewModel.save(onFinished) },
        modifier = modifier,
        isEditing = isEditing,
        onBack = onBack,
    )
}

@Composable
fun OnboardingScreen(
    state: OnboardingUiState,
    onChange: ((OnboardingUiState) -> OnboardingUiState) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    isEditing: Boolean = false,
    onBack: (() -> Unit)? = null,
) {
    Column(modifier = modifier.fillMaxSize()) {
        if (onBack != null) {
            BackHeader("身體資料與目標", onBack)
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            if (!isEditing) {
                Row(
                    modifier = Modifier
                        .padding(top = 24.dp)
                        .fillMaxWidth()
                        .cardShadow()
                        .heroBackground(MaterialTheme.shapes.large)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MascotAnimation(Mascot.KAKA, MascotAction.WAVE, modifier = Modifier.size(88.dp))
                    Text(
                        "嗨，我是卡卡！\n先告訴我一點點關於你的事，我幫你算出剛剛好的每日目標。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = app.fitbite.core.designsystem.theme.LocalBrandPalette.current.onHero,
                        modifier = Modifier.padding(start = 12.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.padding(top = if (onBack != null || !isEditing) 4.dp else 32.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!isEditing) {
                    Text("先認識你", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
                }
                Text(
                    text = "資料只存在你的手機，用來計算每日熱量目標。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("生理性別")
                SegmentedSelector(
                    options = listOf(Sex.FEMALE to "女", Sex.MALE to "男"),
                    selected = state.sex,
                    onSelect = { v -> onChange { it.copy(sex = v) } },
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NumberInputBox(
                    label = "出生年",
                    value = state.birthYear,
                    onValueChange = { v -> onChange { it.copy(birthYear = v) } },
                    unit = "",
                    placeholder = "1995",
                    modifier = Modifier.weight(1.2f),
                    isError = state.birthYear.length == 4 && state.birthYearValue == null,
                )
                NumberInputBox(
                    label = "身高",
                    value = state.heightCm,
                    onValueChange = { v -> onChange { it.copy(heightCm = v) } },
                    unit = "cm",
                    placeholder = "160",
                    modifier = Modifier.weight(1f),
                    isError = state.heightCm.length >= 3 && state.heightValue == null,
                )
                NumberInputBox(
                    label = "體重",
                    value = state.weightKg,
                    onValueChange = { v -> onChange { it.copy(weightKg = v) } },
                    unit = "kg",
                    placeholder = "55",
                    modifier = Modifier.weight(1f),
                    isError = state.weightKg.length >= 2 && state.weightValue == null,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("平常的活動量")
                ActivityLevel.entries.forEach { level ->
                    val (title, description) = level.labels()
                    SelectableCard(
                        title = title,
                        description = description,
                        selected = state.activityLevel == level,
                        onClick = { onChange { it.copy(activityLevel = level) } },
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("目標")
                SegmentedSelector(
                    options = listOf(GoalType.LOSE to "減重", GoalType.MAINTAIN to "維持", GoalType.GAIN to "增重"),
                    selected = if (state.weightGoalRestricted || state.isMinor) GoalType.MAINTAIN else state.goalType,
                    onSelect = { v -> onChange { it.copy(goalType = v) } },
                    enabled = !state.weightGoalRestricted && !state.isMinor,
                )
                val note = when {
                    state.isMinor -> "未滿 18 歲還在長大，先不設定減重或增重。"
                    state.alreadyLight -> "你現在的體重已經偏輕，建議選「維持」或「增重」。"
                    else -> null
                }
                if (note != null) {
                    Text(note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                ToggleRow(
                    title = "我目前懷孕或哺乳中",
                    description = "只記錄飲食，不設定減重或增重目標",
                    checked = state.weightGoalRestricted,
                    onCheckedChange = { checked -> onChange { it.copy(weightGoalRestricted = checked) } },
                )
            }

            // 之後可在「我的 → 飲食偏好」修改，所以只在第一次問。
            if (!isEditing) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel("飲食型態")
                    SegmentedSelector(
                        options = DietType.entries.map { it to it.labelZh },
                        selected = state.diet.type,
                        onSelect = { v -> onChange { it.copy(diet = it.diet.copy(type = v)) } },
                    )
                    SectionLabel("過敏或不吃的（可多選，沒有就跳過）")
                    ChipGroup(
                        options = FoodTag.entries.map { it to it.labelZh },
                        selected = state.diet.avoid,
                        onToggle = { tag ->
                            onChange {
                                val avoid = if (tag in it.diet.avoid) it.diet.avoid - tag else it.diet.avoid + tag
                                it.copy(diet = it.diet.copy(avoid = avoid))
                            }
                        },
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
        }

        // 底部固定區：目標預覽 + 主要按鈕
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 16.dp),
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                AnimatedVisibility(visible = state.preview != null, enter = fadeIn(), exit = fadeOut()) {
                    state.preview?.let { target ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                SectionLabel("每日目標")
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = "%,d".format(target.kcal),
                                        style = MaterialTheme.typography.displaySmall,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Text(
                                        text = " 大卡",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(bottom = 6.dp),
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                MacroLine("蛋白質", target.proteinG)
                                MacroLine("碳水", target.carbG)
                                MacroLine("脂肪", target.fatG)
                            }
                        }
                    }
                }
                if (state.preview == null) Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    text = if (isEditing) "儲存" else "開始使用",
                    onClick = onSave,
                    enabled = state.isValid,
                )
                state.problem?.let { problem ->
                    Text(
                        text = problem,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MacroLine(label: String, grams: Int) {
    Text(
        text = "$label  $grams g",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private fun ActivityLevel.labels(): Pair<String, String> = when (this) {
    ActivityLevel.SEDENTARY -> "久坐" to "幾乎不運動，多數時間坐著"
    ActivityLevel.LIGHT -> "輕度活動" to "每週運動 1～3 天"
    ActivityLevel.MODERATE -> "中度活動" to "每週運動 3～5 天"
    ActivityLevel.ACTIVE -> "高度活動" to "每週運動 6～7 天"
    ActivityLevel.VERY_ACTIVE -> "非常活躍" to "體力勞動，或一天訓練兩次"
}

@Preview(showBackground = true, heightDp = 1100)
@Composable
private fun OnboardingPreview() {
    FitBiteTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            OnboardingScreen(
                state = OnboardingUiState(birthYear = "1996", heightCm = "160", weightKg = "60"),
                onChange = {},
                onSave = {},
            )
        }
    }
}
