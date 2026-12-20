package app.fitbite.feature.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.fitbite.core.designsystem.component.CalorieRing
import app.fitbite.core.designsystem.component.MacroBar
import app.fitbite.core.designsystem.theme.FitBiteTheme
import app.fitbite.core.designsystem.theme.LocalMacroColors
import app.fitbite.core.model.NutritionTarget

@Composable
fun DashboardRoute(
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    DashboardScreen(state = state, modifier = modifier)
}

@Composable
fun DashboardScreen(state: DashboardUiState, modifier: Modifier = Modifier) {
    val macro = LocalMacroColors.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Text(text = "今天", style = MaterialTheme.typography.headlineMedium)

        CalorieRing(
            consumedKcal = state.consumedKcal,
            targetKcal = state.target.kcal,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )

        Text(
            text = "已攝取 ${state.consumedKcal} ／ 目標 ${state.target.kcal} 大卡",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                MacroBar("蛋白質", state.consumedProteinG, state.target.proteinG, macro.protein)
                MacroBar("碳水化合物", state.consumedCarbG, state.target.carbG, macro.carb)
                MacroBar("脂肪", state.consumedFatG, state.target.fatG, macro.fat)
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = "下一餐建議", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "記錄幾天後，這裡會依剩餘熱量與蛋白質缺口推薦餐點。",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        if (state.isSampleData) {
            Text(
                text = "目前顯示示範資料",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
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
                isSampleData = true,
            ),
        )
    }
}
