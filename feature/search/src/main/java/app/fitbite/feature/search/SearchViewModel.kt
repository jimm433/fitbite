package app.fitbite.feature.search

import app.fitbite.core.model.DayClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.fitbite.core.data.BarcodeLookup
import app.fitbite.core.data.DiaryRepository
import app.fitbite.core.data.DietRepository
import app.fitbite.core.data.FavoriteRepository
import app.fitbite.core.data.FoodRepository
import app.fitbite.core.data.SearchHistoryStore
import app.fitbite.core.domain.BarcodeFood
import app.fitbite.core.domain.DiaryMath
import app.fitbite.core.domain.FoodFilter
import app.fitbite.core.model.DietPrefs
import app.fitbite.core.model.Food
import app.fitbite.core.model.MealType
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn

data class RecentFood(val food: Food, val lastGrams: Double)

@OptIn(FlowPreview::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SearchViewModel(
    private val repository: FoodRepository,
    private val diary: DiaryRepository,
    private val favoriteRepository: FavoriteRepository,
    dietRepository: DietRepository,
    private val historyStore: SearchHistoryStore,
) : ViewModel() {

    /** 過敏原與飲食偏好，搜尋結果有衝突時提醒。 */
    val diet: StateFlow<DietPrefs> = dietRepository.prefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DietPrefs())

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _filters = MutableStateFlow<Set<FoodFilter>>(emptySet())
    val filters: StateFlow<Set<FoodFilter>> = _filters.asStateFlow()

    fun toggleFilter(filter: FoodFilter) {
        _filters.value = _filters.value.let { if (filter in it) it - filter else it + filter }
    }

    /** 最近搜尋過的關鍵字。 */
    val history: StateFlow<List<String>> = historyStore.items

    fun clearHistory() = historyStore.clear()

    /** 點了搜尋結果才記住關鍵字，避免打到一半的字也被存下來。 */
    fun onResultPicked() = historyStore.add(_query.value)

    private data class Found(val foods: List<Food>, val similar: Boolean)

    private val found = combine(_query.debounce(150), _filters) { q, f -> q to f }
        .mapLatest { (q, filters) ->
            // 有篩選時多抓一些，篩完才不會太少。
            val exact = repository.search(q, if (filters.isEmpty()) 50 else 400)
            if (exact.isNotEmpty()) Found(FoodFilter.apply(exact, filters).take(50), false)
            else Found(FoodFilter.apply(repository.similar(q), filters), true)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Found(emptyList(), false))

    /** 目前結果是「打錯字猜的」而不是真的符合。 */
    val isSimilar: StateFlow<Boolean> = found.map { it.similar && it.foods.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val results: StateFlow<List<Food>> = found.map { it.foods }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 最近吃過的食物與上次的份量，搜尋框空白時顯示。 */
    val recent: StateFlow<List<RecentFood>> = diary.recentFoods()
        .mapLatest { entries ->
            val foods = repository.getByIds(entries.mapNotNull { it.foodId }).associateBy { it.id }
            entries.mapNotNull { e -> foods[e.foodId]?.let { RecentFood(it, e.grams ?: 100.0) } }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 收藏的食物與常用份量，搜尋框空白時排在最近吃過前面。 */
    val favorites: StateFlow<List<RecentFood>> = favoriteRepository.favorites
        .mapLatest { favs ->
            val foods = repository.getByIds(favs.keys.toList()).associateBy { it.id }
            favs.mapNotNull { (id, grams) -> foods[id]?.let { RecentFood(it, grams) } }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setFavorite(food: Food, grams: Double, favorite: Boolean) {
        viewModelScope.launch {
            if (favorite) favoriteRepository.set(food.id, grams) else favoriteRepository.remove(food.id)
        }
    }

    fun onQueryChange(value: String) {
        _query.value = value
    }

    /**
     * 掃到條碼：先找手機裡存過的，沒有再上網查；查到就存起來（之後離線也找得到）。
     */
    fun lookupBarcode(code: String, then: (BarcodeLookup.Result) -> Unit) {
        viewModelScope.launch {
            val local = repository.getByIds(listOf(BarcodeFood.idFor(code))).firstOrNull()
            if (local != null) {
                then(BarcodeLookup.Result.Found(local))
                return@launch
            }
            val result = BarcodeLookup.lookup(code)
            if (result is BarcodeLookup.Result.Found) {
                then(BarcodeLookup.Result.Found(repository.saveScanned(result.food)))
            } else {
                then(result)
            }
        }
    }

    /** 存自訂食物，存好後交給 [then]（例如接著打開加入紀錄的面板）。 */
    fun saveCustom(food: Food, servingGrams: Double, then: (RecentFood) -> Unit) {
        viewModelScope.launch {
            val saved = repository.addCustom(food)
            then(RecentFood(saved, servingGrams))
        }
    }

    /** 把食物以指定克數與餐別記到 [day]。 */
    fun addToDiary(food: Food, grams: Double, mealType: MealType, price: Int? = null, day: LocalDate = DayClock.today()) {
        viewModelScope.launch {
            diary.add(
                DiaryMath.entryFor(
                    food = food,
                    grams = grams,
                    mealType = mealType,
                    epochDay = day.toEpochDay(),
                    nowMillis = System.currentTimeMillis(),
                ).copy(price = price),
            )
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY]!!
                SearchViewModel(
                    FoodRepository.getInstance(app),
                    DiaryRepository.getInstance(app),
                    FavoriteRepository.getInstance(app),
                    DietRepository.getInstance(app),
                    SearchHistoryStore.getInstance(app),
                )
            }
        }
    }
}
