package app.fitbite.feature.dashboard

import androidx.lifecycle.ViewModel
import app.fitbite.core.domain.NutritionCalculator
import app.fitbite.core.model.ActivityLevel
import app.fitbite.core.model.GoalType
import app.fitbite.core.model.NutritionTarget
import app.fitbite.core.model.Sex
import app.fitbite.core.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DashboardUiState(
    val target: NutritionTarget,
    val consumedKcal: Int,
    val consumedProteinG: Int,
    val consumedCarbG: Int,
    val consumedFatG: Int,
    val isSampleData: Boolean,
)

/**
 * 首頁儀表板。M0 先以示範資料呈現；M1 接上引導流程與 Room 後改讀真實資料。
 */
class DashboardViewModel : ViewModel() {

    private val sampleProfile = UserProfile(
        sex = Sex.FEMALE,
        ageYears = 30,
        heightCm = 160.0,
        weightKg = 60.0,
        activityLevel = ActivityLevel.LIGHT,
        goalType = GoalType.LOSE,
    )

    private val _uiState = MutableStateFlow(
        DashboardUiState(
            target = NutritionCalculator.dailyTarget(sampleProfile),
            consumedKcal = 860,
            consumedProteinG = 42,
            consumedCarbG = 105,
            consumedFatG = 24,
            isSampleData = true,
        ),
    )
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()
}
