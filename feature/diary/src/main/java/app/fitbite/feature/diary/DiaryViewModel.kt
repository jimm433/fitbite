package app.fitbite.feature.diary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.fitbite.core.data.DiaryRepository
import app.fitbite.core.data.ProfileRepository
import app.fitbite.core.domain.DiaryMath
import app.fitbite.core.domain.NutritionCalculator
import app.fitbite.core.domain.WeeklyReport
import app.fitbite.core.model.DiaryEntry
import app.fitbite.core.model.MealType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.Year

data class DiaryUiState(
    val date: LocalDate,
    val entries: List<DiaryEntry>,
    val totals: DiaryMath.Totals,
    val targetKcal: Int?,
    val week: WeeklyReport.Summary? = null,
) {
    val byMeal: Map<MealType, List<DiaryEntry>> get() = entries.groupBy { it.mealType }
    val isToday: Boolean get() = date == LocalDate.now()
}

@OptIn(ExperimentalCoroutinesApi::class)
class DiaryViewModel(
    private val diary: DiaryRepository,
    profile: ProfileRepository,
) : ViewModel() {

    private val date = MutableStateFlow(LocalDate.now())

    private val target = profile.profile.map { settings ->
        settings?.let { NutritionCalculator.dailyTarget(it.toUserProfile(Year.now().value)).kcal }
    }

    private val weekKcal = date.flatMapLatest { d ->
        val end = d.toEpochDay()
        diary.dailyKcal(end - 6, end).map { end to it }
    }

    val uiState: StateFlow<DiaryUiState?> = combine(
        date.flatMapLatest { d -> diary.entriesFor(d.toEpochDay()).map { d to it } },
        target,
        weekKcal,
    ) { (d, entries), targetKcal, (end, kcalByDay) ->
        DiaryUiState(
            date = d,
            entries = entries,
            totals = DiaryMath.totals(entries),
            targetKcal = targetKcal,
            week = targetKcal?.let { WeeklyReport.summarize(kcalByDay, end, it) },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun previousDay() = date.update { it.minusDays(1) }

    fun nextDay() = date.update { d -> if (d < LocalDate.now()) d.plusDays(1) else d }

    fun delete(entry: DiaryEntry) {
        viewModelScope.launch { diary.delete(entry.id) }
    }

    fun update(entry: DiaryEntry) {
        viewModelScope.launch { diary.update(entry) }
    }

    fun restore(entry: DiaryEntry) {
        viewModelScope.launch { diary.add(entry.copy(id = 0)) }
    }

    fun quickAdd(name: String, kcal: Double, mealType: MealType) {
        viewModelScope.launch {
            diary.add(
                DiaryMath.quickEntry(
                    name = name,
                    kcal = kcal,
                    mealType = mealType,
                    epochDay = date.value.toEpochDay(),
                    nowMillis = System.currentTimeMillis(),
                ),
            )
        }
    }

    private inline fun <T> MutableStateFlow<T>.update(transform: (T) -> T) {
        value = transform(value)
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY]!!
                DiaryViewModel(DiaryRepository.getInstance(app), ProfileRepository.getInstance(app))
            }
        }
    }
}
