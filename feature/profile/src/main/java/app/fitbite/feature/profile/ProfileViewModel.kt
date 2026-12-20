package app.fitbite.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.fitbite.core.data.MascotPreference
import app.fitbite.core.data.MascotRepository
import app.fitbite.core.data.ProfileRepository
import app.fitbite.core.data.ReminderRepository
import app.fitbite.core.domain.NutritionCalculator
import app.fitbite.core.model.NutritionTarget
import app.fitbite.core.model.ProfileSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import app.fitbite.core.domain.ReminderSchedule
import app.fitbite.core.model.MealType
import java.time.LocalTime
import java.time.Year

data class ProfileUiState(
    val settings: ProfileSettings,
    val target: NutritionTarget,
    val age: Int,
    val mascot: MascotPreference,
    val remindersOn: Boolean,
    val reminderTimes: Map<MealType, LocalTime> = ReminderSchedule.defaultTimes,
    val waterRemindersOn: Boolean = false,
    val weeklyRecapOn: Boolean = true,
)

class ProfileViewModel(
    profile: ProfileRepository,
    private val mascots: MascotRepository,
    private val reminders: ReminderRepository,
) : ViewModel() {

    val uiState: StateFlow<ProfileUiState?> = combine(
        profile.profile.filterNotNull(),
        mascots.preference,
        reminders.enabled,
        reminders.times,
        combine(reminders.waterEnabled, reminders.weeklyEnabled, ::Pair),
    ) { s, m, r, times, (water, weekly) ->
        val year = Year.now().value
        ProfileUiState(
            settings = s,
            target = NutritionCalculator.dailyTarget(s.toUserProfile(year)),
            age = (year - s.birthYear).coerceAtLeast(0),
            mascot = m,
            remindersOn = r,
            reminderTimes = times,
            waterRemindersOn = water,
            weeklyRecapOn = weekly,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setRemindersOn(on: Boolean) {
        viewModelScope.launch { reminders.setEnabled(on) }
    }

    fun setWaterRemindersOn(on: Boolean) {
        viewModelScope.launch { reminders.setWaterEnabled(on) }
    }

    fun setWeeklyRecapOn(on: Boolean) {
        viewModelScope.launch { reminders.setWeeklyEnabled(on) }
    }

    fun setReminderTime(meal: MealType, time: LocalTime) {
        viewModelScope.launch { reminders.setTime(meal, time) }
    }

    fun setMascotVisible(visible: Boolean) {
        viewModelScope.launch { mascots.setVisible(visible) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY]!!
                ProfileViewModel(
                    ProfileRepository.getInstance(app),
                    MascotRepository.getInstance(app),
                    ReminderRepository.getInstance(app),
                )
            }
        }
    }
}
