package app.fitbite.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.fitbite.core.data.ProfileRepository
import app.fitbite.core.domain.NutritionCalculator
import app.fitbite.core.model.NutritionTarget
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Year

data class DashboardUiState(
    val target: NutritionTarget,
    val consumedKcal: Int,
    val consumedProteinG: Int,
    val consumedCarbG: Int,
    val consumedFatG: Int,
)

/**
 * 首頁儀表板。目標來自個人資料；攝取量在 M2 飲食紀錄完成前為 0。
 */
class DashboardViewModel(repository: ProfileRepository) : ViewModel() {

    val uiState: StateFlow<DashboardUiState?> = repository.profile
        .filterNotNull()
        .map { settings ->
            DashboardUiState(
                target = NutritionCalculator.dailyTarget(settings.toUserProfile(Year.now().value)),
                consumedKcal = 0,
                consumedProteinG = 0,
                consumedCarbG = 0,
                consumedFatG = 0,
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { DashboardViewModel(ProfileRepository.getInstance(this[APPLICATION_KEY]!!)) }
        }
    }
}
