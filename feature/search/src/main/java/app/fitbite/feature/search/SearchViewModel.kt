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
import app.fitbite.core.model.DiaryEntry
import app.fitbite.core.model.DietPrefs
import app.fitbite.core.model.Food
import app.fitbite.core.model.MealType
import app.fitbite.core.model.Nutrients
import app.fitbite.core.model.nutrients
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn

data class RecentFood(val food: Food, val lastGrams: Double, val lastPrice: Int? = null, val lastAt: Long = 0, val lastNutrients: Nutrients = Nutrients())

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

    /** 自訂食物改過內容就加一，讓畫面上的食物重新讀取，一鍵再記才不會記到舊的數字。 */
    private val foodsChanged = MutableStateFlow(0)

    private data class Found(val query: String, val filters: Set<FoodFilter>, val foods: List<Food>, val similar: Boolean = false)

    /** 吃過的食物（最近的在前），搜尋時排前面。 */
    private val eatenIds = diary.recentFoods(200).map { list -> list.mapNotNull { it.foodId } }

    private val found = combine(_query.debounce(150), _filters, foodsChanged) { q, f, _ -> q to f }
        .mapLatest { (q, filters) ->
            if (q.isBlank()) return@mapLatest Found(q, filters, emptyList())
            // 有篩選時多抓一些，篩完才不會太少。
            val exact = repository.search(q, if (filters.isEmpty()) 50 else 400, eatenIds.first())
            if (exact.isNotEmpty()) Found(q, filters, FoodFilter.apply(exact, filters).take(50))
            else Found(q, filters, FoodFilter.apply(repository.similar(q), filters), similar = true)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Found("", emptySet(), emptyList()))

    /** 結果還沒跟上輸入框；這時候沒有結果不代表找不到。 */
    val searching: StateFlow<Boolean> = combine(found, _query, _filters) { f, q, filters -> f.query != q || f.filters != filters }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** 目前結果是「打錯字猜的」而不是真的符合。 */
    val isSimilar: StateFlow<Boolean> = found.map { it.similar && it.foods.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val results: StateFlow<List<Food>> = found.map { it.foods }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 最近吃過的食物與上次的份量，搜尋框空白時顯示。 */
    val recent: StateFlow<List<RecentFood>> = combine(diary.recentFoods(), foodsChanged) { entries, _ -> entries }
        .mapLatest { entries ->
            val foods = repository.getByIds(entries.mapNotNull { it.foodId }).associateBy { it.id }
            entries.mapNotNull { e -> foods[e.foodId]?.let { RecentFood(it, e.grams ?: 100.0, e.price, e.createdAtMillis, e.nutrients) } }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 最近手動記過的（外食估算、手搖飲、輸入熱量），可以直接再記一次。 */
    val recentQuick: StateFlow<List<DiaryEntry>> = diary.recentQuick()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 收藏的食物與常用份量，搜尋框空白時排在最近吃過前面。 */
    val favorites: StateFlow<List<RecentFood>> = combine(favoriteRepository.favorites, foodsChanged) { favs, _ -> favs }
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
                then(BarcodeLookup.Result.Found(repository.saveCustom(result.food)))
            } else {
                then(result)
            }
        }
    }

    /** 存自訂食物（新增或修改），存好後交給 [then]（例如接著打開加入紀錄的面板）。 */
    fun saveCustom(food: Food, servingGrams: Double, then: (RecentFood) -> Unit) {
        viewModelScope.launch {
            val saved = repository.saveCustom(food)
            foodsChanged.value++
            then(RecentFood(saved, servingGrams))
        }
    }

    /** 把食物以指定克數與餐別記到 [day]；記好後把紀錄 id 交給 [then]，用來復原。 */
    fun addToDiary(
        food: Food,
        grams: Double,
        mealType: MealType,
        price: Int? = null,
        day: LocalDate = DayClock.today(),
        filled: Nutrients = Nutrients(),
        then: (Long) -> Unit = {},
    ) {
        viewModelScope.launch {
            val id = diary.add(
                DiaryMath.entryFor(
                    food = food,
                    grams = grams,
                    mealType = mealType,
                    epochDay = day.toEpochDay(),
                    nowMillis = System.currentTimeMillis(),
                    filled = filled,
                ).copy(price = price),
            )
            then(id)
        }
    }

    /** 把手動記過的那筆再記一次。 */
    fun repeatQuick(entry: DiaryEntry, mealType: MealType, day: LocalDate, then: (Long) -> Unit) {
        viewModelScope.launch {
            then(
                diary.add(
                    entry.copy(id = 0, epochDay = day.toEpochDay(), mealType = mealType, createdAtMillis = System.currentTimeMillis()),
                ),
            )
        }
    }

    /** 復原剛剛加的那筆。 */
    fun undoAdd(id: Long) {
        viewModelScope.launch { diary.delete(id) }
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
