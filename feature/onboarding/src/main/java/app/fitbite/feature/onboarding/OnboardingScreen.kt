package app.fitbite.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.fitbite.core.model.ActivityLevel
import app.fitbite.core.model.GoalType
import app.fitbite.core.model.Sex

@Composable
fun OnboardingRoute(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    isEditing: Boolean = false,
    viewModel: OnboardingViewModel = viewModel(factory = OnboardingViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    OnboardingScreen(
        state = state,
        onChange = viewModel::update,
        onSave = { viewModel.save(onFinished) },
        modifier = modifier,
        isEditing = isEditing,
    )
}

@Composable
fun OnboardingScreen(
    state: OnboardingUiState,
    onChange: ((OnboardingUiState) -> OnboardingUiState) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    isEditing: Boolean = false,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text(text = if (isEditing) "個人資料" else "先認識你", style = MaterialTheme.typography.headlineMedium)
        Text(
            text = "這些資料只存在你的手機，用來計算每日熱量目標。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Section("生理性別") {
            ChoiceRow(
                options = listOf(Sex.FEMALE to "女", Sex.MALE to "男"),
                selected = state.sex,
                onSelect = { v -> onChange { it.copy(sex = v) } },
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberField("出生年", state.birthYear, "例：1995", Modifier.weight(1f)) { v -> onChange { it.copy(birthYear = v) } }
            NumberField("身高 cm", state.heightCm, "例：160", Modifier.weight(1f)) { v -> onChange { it.copy(heightCm = v) } }
            NumberField("體重 kg", state.weightKg, "例：60", Modifier.weight(1f)) { v -> onChange { it.copy(weightKg = v) } }
        }

        Section("平常的活動量") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ActivityLevel.entries.forEach { level ->
                    FilterChip(
                        selected = state.activityLevel == level,
                        onClick = { onChange { it.copy(activityLevel = level) } },
                        label = { Text(level.label()) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        Section("目標") {
            ChoiceRow(
                options = listOf(GoalType.LOSE to "減重", GoalType.MAINTAIN to "維持", GoalType.GAIN to "增重"),
                selected = state.goalType,
                onSelect = { v -> onChange { it.copy(goalType = v) } },
                enabled = !state.weightGoalRestricted,
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = state.weightGoalRestricted,
                onCheckedChange = { checked -> onChange { it.copy(weightGoalRestricted = checked) } },
            )
            Text(
                text = "我目前懷孕或哺乳中（只記錄，不設定減重或增重目標）",
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        state.preview?.let { target ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(text = "每日目標 ${target.kcal} 大卡", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "蛋白質 ${target.proteinG} g · 碳水 ${target.carbG} g · 脂肪 ${target.fatG} g",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        Button(
            onClick = onSave,
            enabled = state.isValid,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Text(if (isEditing) "儲存" else "開始使用")
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

@Composable
private fun <T> ChoiceRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    enabled: Boolean = true,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (value, label) ->
            FilterChip(
                selected = selected == value,
                onClick = { onSelect(value) },
                label = { Text(label) },
                enabled = enabled,
            )
        }
    }
}

@Composable
private fun NumberField(
    label: String,
    value: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    onValueChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input -> onValueChange(input.filter { it.isDigit() || it == '.' }.take(6)) },
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
    )
}

private fun ActivityLevel.label(): String = when (this) {
    ActivityLevel.SEDENTARY -> "久坐：幾乎不運動"
    ActivityLevel.LIGHT -> "輕度：每週運動 1～3 天"
    ActivityLevel.MODERATE -> "中度：每週運動 3～5 天"
    ActivityLevel.ACTIVE -> "高度：每週運動 6～7 天"
    ActivityLevel.VERY_ACTIVE -> "非常高：體力勞動或一天兩練"
}
