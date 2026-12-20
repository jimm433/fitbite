package app.fitbite.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.fitbite.core.data.DiaryRepository
import app.fitbite.core.data.FoodRepository
import app.fitbite.core.domain.DiaryMath
import app.fitbite.core.model.Food
import app.fitbite.core.model.MealType
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn

data class RecentFood(val food: Food, val lastGrams: Double)

@OptIn(FlowPreview::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SearchViewModel(
    private val repository: FoodRepository,
    private val diary: DiaryRepository,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    val results: StateFlow<List<Food>> = _query
        .debounce(150)
        .mapLatest { repository.search(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 最近吃過的食物與上次的份量，搜尋框空白時顯示。 */
    val recent: StateFlow<List<RecentFood>> = diary.recentFoods()
        .mapLatest { entries ->
            val foods = repository.getByIds(entries.mapNotNull { it.foodId }).associateBy { it.id }
            entries.mapNotNull { e -> foods[e.foodId]?.let { RecentFood(it, e.grams ?: 100.0) } }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onQueryChange(value: String) {
        _query.value = value
    }

    /** 存自訂食物，存好後交給 [then]（例如接著打開加入紀錄的面板）。 */
    fun saveCustom(food: Food, servingGrams: Double, then: (RecentFood) -> Unit) {
        viewModelScope.launch {
            val saved = repository.addCustom(food)
            then(RecentFood(saved, servingGrams))
        }
    }

    /** 把食物以指定克數與餐別記到今天。 */
    fun addToDiary(food: Food, grams: Double, mealType: MealType) {
        viewModelScope.launch {
            diary.add(
                DiaryMath.entryFor(
                    food = food,
                    grams = grams,
                    mealType = mealType,
                    epochDay = LocalDate.now().toEpochDay(),
                    nowMillis = System.currentTimeMillis(),
                ),
            )
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY]!!
                SearchViewModel(FoodRepository.getInstance(app), DiaryRepository.getInstance(app))
            }
        }
    }
}
