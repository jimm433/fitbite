package app.fitbite.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.fitbite.core.data.MascotRepository
import app.fitbite.core.data.ProfileRepository
import app.fitbite.core.domain.MascotMood
import app.fitbite.core.domain.NutritionCalculator
import app.fitbite.core.model.Mascot
import app.fitbite.core.model.NutritionTarget
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import java.time.LocalTime
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import java.time.Year

data class DashboardUiState(
    val target: NutritionTarget,
    val consumedKcal: Int,
    val consumedProteinG: Int,
    val consumedCarbG: Int,
    val consumedFatG: Int,
    val mascot: Mascot = Mascot.KAKA,
    val mascotVisible: Boolean = true,
    val mood: MascotMood.Mood = MascotMood.pick(12, 0, 0),
)

/**
 * 首頁儀表板。目標來自個人資料；攝取量在 M2 飲食紀錄完成前為 0。
 */
class DashboardViewModel(
    repository: ProfileRepository,
    private val mascotRepository: MascotRepository,
) : ViewModel() {

    /** 每分鐘檢查一次目前的小時，讓角色跟著時段換動作。 */
    private val hour = flow {
        while (true) {
            emit(LocalTime.now().hour)
            delay(60_000)
        }
    }.distinctUntilChanged()

    val uiState: StateFlow<DashboardUiState?> = combine(
        repository.profile.filterNotNull(),
        mascotRepository.preference,
        hour,
    ) { settings, pref, hour ->
        val target = NutritionCalculator.dailyTarget(settings.toUserProfile(Year.now().value))
        val consumed = 0
        DashboardUiState(
            target = target,
            consumedKcal = consumed,
            consumedProteinG = 0,
            consumedCarbG = 0,
            consumedFatG = 0,
            mascot = pref.mascot,
            mascotVisible = pref.visible,
            mood = MascotMood.pick(hour, consumed, target.kcal),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun chooseMascot(mascot: Mascot) {
        viewModelScope.launch { mascotRepository.setMascot(mascot) }
    }

    fun setMascotVisible(visible: Boolean) {
        viewModelScope.launch { mascotRepository.setVisible(visible) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY]!!
                DashboardViewModel(ProfileRepository.getInstance(app), MascotRepository.getInstance(app))
            }
        }
    }
}
