package app.fitbite.feature.profile

import app.fitbite.core.model.DayClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.fitbite.core.data.GoalWeightRepository
import app.fitbite.core.data.ProfileRepository
import app.fitbite.core.data.WeightGoal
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

data class WeightUiState(
    val history: List<WeighIn>,
    val heightCm: Double? = null,
    val goal: WeightGoal? = null,
    /** 未滿 18 歲、懷孕或哺乳中：不提供目標體重。 */
    val goalRestricted: Boolean = false,
    /** 目前的每日目標（減重／維持／增重）。 */
    val goalType: app.fitbite.core.model.GoalType? = null,
) {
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
    private val goals: GoalWeightRepository,
) : ViewModel() {

    val uiState: StateFlow<WeightUiState> = combine(
        weights.history(DayClock.today().toEpochDay() - 180),
        profile.profile,
        goals.goal,
    ) { history, settings, goal ->
        WeightUiState(history, settings?.heightCm, goal, settings?.weightGoalRestricted == true, settings?.goalType)
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WeightUiState(emptyList()))

    /** 記錄某一天的體重；是最新的一筆時同步更新個人資料，每日目標跟著重算。 */
    fun record(day: Long, kg: Double) {
        viewModelScope.launch {
            weights.record(day, kg)
            syncProfile()
        }
    }

    /** 個人資料的體重跟著最新一筆走；補記過去或刪掉打錯的都要重新對一次。 */
    private suspend fun syncProfile() {
        val latest = weights.history(0).first().lastOrNull() ?: return
        profile.profile.first()?.let { if (it.weightKg != latest.kg) profile.save(it.copy(weightKg = latest.kg)) }
    }

    /** 設定目標體重；起點用目前最新體重。 */
    fun setGoal(goalKg: Double) {
        viewModelScope.launch {
            val current = uiState.value.latest?.kg ?: profile.profile.first()?.weightKg ?: goalKg
            goals.set(goalKg, current)
        }
    }

    /** 把每日目標改成跟目標體重同方向（例如達成後改成「維持」）。 */
    fun setDailyGoalType(type: app.fitbite.core.model.GoalType) {
        viewModelScope.launch {
            profile.profile.first()?.let { profile.save(it.copy(goalType = type)) }
        }
    }

    fun clearGoal() {
        viewModelScope.launch { goals.clear() }
    }

    fun delete(entry: WeighIn) {
        viewModelScope.launch {
            weights.delete(entry.epochDay)
            syncProfile()
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY]!!
                WeightViewModel(
                    WeightRepository.getInstance(app),
                    ProfileRepository.getInstance(app),
                    GoalWeightRepository.getInstance(app),
                )
            }
        }
    }
}
