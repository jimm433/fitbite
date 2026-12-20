package app.fitbite.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.fitbite.core.data.ProfileRepository
import app.fitbite.core.data.WeighIn
import app.fitbite.core.domain.WeightPace
import app.fitbite.core.data.WeightRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class WeightUiState(val history: List<WeighIn>, val heightCm: Double? = null) {
    val latest: WeighIn? get() = history.lastOrNull()

    /** 近 4 週減得太快時的提醒資料。 */
    val tooFast: WeightPace.TooFast? get() = WeightPace.check(history.map { it.epochDay to it.kg })

    /** 與 30 天內最早一筆相比的變化。 */
    val change30: Double?
        get() {
            val last = latest ?: return null
            val first = history.firstOrNull { it.epochDay >= last.epochDay - 30 } ?: return null
            return if (first.epochDay == last.epochDay) null else last.kg - first.kg
        }
}

class WeightViewModel(
    private val weights: WeightRepository,
    private val profile: ProfileRepository,
) : ViewModel() {

    val uiState: StateFlow<WeightUiState> = combine(
        weights.history(LocalDate.now().toEpochDay() - 180),
        profile.profile,
    ) { history, settings -> WeightUiState(history, settings?.heightCm) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WeightUiState(emptyList()))

    /** 記錄今天的體重，並同步更新個人資料（每日目標跟著重算）。 */
    fun recordToday(kg: Double) {
        viewModelScope.launch {
            weights.record(LocalDate.now().toEpochDay(), kg)
            profile.profile.first()?.let { profile.save(it.copy(weightKg = kg)) }
        }
    }

    fun delete(entry: WeighIn) {
        viewModelScope.launch { weights.delete(entry.epochDay) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY]!!
                WeightViewModel(WeightRepository.getInstance(app), ProfileRepository.getInstance(app))
            }
        }
    }
}
