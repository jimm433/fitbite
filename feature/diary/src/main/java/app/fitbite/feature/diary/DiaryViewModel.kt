package app.fitbite.feature.diary

import app.fitbite.core.model.DayClock
import app.fitbite.core.model.Food
import app.fitbite.core.domain.Portion
import app.fitbite.core.data.FoodRepository
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.fitbite.core.data.BudgetStore
import app.fitbite.core.data.DiaryRepository
import app.fitbite.core.data.DietRepository
import app.fitbite.core.data.MealTemplate
import app.fitbite.core.data.ProfileRepository
import app.fitbite.core.data.TemplateRepository
import app.fitbite.core.data.WaterRepository
import app.fitbite.core.domain.DiaryMath
import app.fitbite.core.domain.HabitReport
import app.fitbite.core.domain.Hydration
import app.fitbite.core.domain.NutritionCalculator
import app.fitbite.core.domain.Nutrients
import app.fitbite.core.domain.NutritionReport
import app.fitbite.core.domain.Spending
import app.fitbite.core.domain.TopFoods
import app.fitbite.core.domain.WeeklyReport
import app.fitbite.core.model.DiaryEntry
import app.fitbite.core.model.DietPrefs
import app.fitbite.core.model.MealType
import app.fitbite.feature.health.HealthRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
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
    /** 前一天的紀錄，用來「照前一天吃的」一鍵帶入。 */
    val previousDay: List<DiaryEntry> = emptyList(),
    /** 有一般份量的食物（key 是食物 id），修改紀錄時可以用份數選。 */
    val servingFoods: Map<String, Food> = emptyMap(),
) {
    /** 紀錄 id → 「1 碗（200 g）」這類份量說明。 */
    val portionLabels: Map<Long, String>
        get() = entries.mapNotNull { e ->
            val food = e.foodId?.let { servingFoods[it] } ?: return@mapNotNull null
            val grams = e.grams ?: return@mapNotNull null
            e.id to Portion.describe(food, grams)
        }.toMap()
    val missingMacros: Int get() = DiaryMath.missingMacros(entries)
    val micros: DiaryMath.Micros get() = DiaryMath.micros(entries)
    val previousByMeal: Map<MealType, List<DiaryEntry>> get() = previousDay.groupBy { it.mealType }
    val byMeal: Map<MealType, List<DiaryEntry>> get() = entries.groupBy { it.mealType }
    val isToday: Boolean get() = date == DayClock.today()
}

@OptIn(ExperimentalCoroutinesApi::class)
class DiaryViewModel(
    private val diary: DiaryRepository,
    profile: ProfileRepository,
    private val templateRepository: TemplateRepository,
    private val foods: FoodRepository,
    water: WaterRepository,
    health: HealthRepository,
    private val budget: BudgetStore,
    dietRepository: DietRepository,
) : ViewModel() {

    /** 外食快選用的品牌品項，第一次打開時才讀。 */
    val brandFoods: StateFlow<List<Food>> = flow { emit(foods.brandFoods()) }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val diet: StateFlow<DietPrefs> = dietRepository.prefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DietPrefs())

    /** 一次記好幾樣食物，每樣各一筆。 */
    fun addFoods(items: List<Pair<Food, Int>>, meal: MealType, day: LocalDate, then: (List<Long>) -> Unit = {}) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            then(items.mapIndexed { i, (food, count) ->
                diary.add(DiaryMath.entryFor(food, Portion.defaultGrams(food) * count, meal, day.toEpochDay(), now + i))
            })
        }
    }

    val templates: StateFlow<List<MealTemplate>> = templateRepository.templates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 把目前這天某一餐存成常用組合。 */
    fun saveTemplate(name: String, meal: MealType) {
        val items = uiState.value?.byMeal?.get(meal).orEmpty()
        if (items.isEmpty() || name.isBlank()) return
        viewModelScope.launch { templateRepository.save(name.trim().take(20), items) }
    }

    fun deleteTemplate(template: MealTemplate) {
        viewModelScope.launch { templateRepository.delete(template.id) }
    }

    fun restoreTemplate(template: MealTemplate) {
        viewModelScope.launch { templateRepository.save(template.name, template.items) }
    }

    /** 復原剛剛加的幾筆。 */
    fun undoAdd(ids: List<Long>) {
        viewModelScope.launch { ids.forEach { diary.delete(it) } }
    }

    /** 把常用組合加到 [date] 的某一餐。 */
    fun useTemplate(template: MealTemplate, meal: MealType, date: LocalDate, then: (List<Long>) -> Unit = {}) {
        val day = date.toEpochDay()
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            then(template.items.mapIndexed { i, e -> diary.add(e.copy(id = 0, epochDay = day, mealType = meal, createdAtMillis = now + i)) })
        }
    }

    private val date = MutableStateFlow(DayClock.today())

    /** 上次看到的「今天」，用來發現換日。 */
    private var knownToday = DayClock.today()

    /** 回到畫面時檢查：原本停在今天、但已經換日了，就跳到新的今天；在看過去的日子則不動。 */
    fun refreshToday() {
        val now = DayClock.today()
        if (now != knownToday && date.value == knownToday) date.value = now
        knownToday = now
    }

    private val target = profile.profile.map { settings ->
        settings?.let { NutritionCalculator.dailyTarget(it.toUserProfile(Year.now().value)).kcal }
    }

    /** 報表天數：7、30 或 90。 */
    val reportLength = MutableStateFlow(7)

    private val weekKcal = combine(date, reportLength) { d, len -> d to len }.flatMapLatest { (d, len) ->
        val end = d.toEpochDay()
        diary.dailyKcal(end - (len - 1), end).map { Triple(end, len, it) }
    }

    val uiState: StateFlow<DiaryUiState?> = combine(
        date.flatMapLatest { d -> diary.entriesFor(d.toEpochDay()).map { d to it } },
        target,
        weekKcal,
        date.flatMapLatest { d -> diary.entriesFor(d.toEpochDay() - 1) },
    ) { (d, entries), targetKcal, (end, len, kcalByDay), previous ->
        DiaryUiState(
            date = d,
            entries = entries,
            totals = DiaryMath.totals(entries),
            targetKcal = targetKcal,
            week = targetKcal?.let { WeeklyReport.summarize(kcalByDay, end, it, len, DayClock.today().toEpochDay()) },
            previousDay = previous,
            servingFoods = servingFoods(entries),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** 報表期間內最常吃的食物（至少吃過 2 次）。 */
    val topFoods: StateFlow<List<TopFoods.Item>> = combine(date, reportLength, diary.changes) { d, len, _ -> d to len }
        .mapLatest { (d, len) ->
            val end = d.toEpochDay()
            TopFoods.of(diary.between(end - (len - 1), end), end - (len - 1), end)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 報表期間的營養素平均與三餐分布。 */
    val nutrition: StateFlow<NutritionReport.Summary?> = combine(date, reportLength, diary.changes, profile.profile) { d, len, _, settings ->
        Triple(d, len, settings)
    }
        .mapLatest { (d, len, settings) ->
            val goal = settings?.let { NutritionCalculator.dailyTarget(it.toUserProfile(Year.now().value)) } ?: return@mapLatest null
            val end = d.toEpochDay()
            NutritionReport.of(diary.between(end - (len - 1), end), end - (len - 1), end, goal, DayClock.today().toEpochDay())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** 報表期間的喝水與步數平均。 */
    val habits: StateFlow<HabitReport.Summary?> = combine(date, reportLength, water.changes, profile.profile) { d, len, _, settings ->
        Triple(d.toEpochDay(), len, settings)
    }
        .mapLatest { (end, len, settings) ->
            val from = end - (len - 1)
            val steps = runCatching { health.dailySteps(from, end) }.getOrDefault(emptyMap())
            HabitReport.of(water.range(from, end).first(), Hydration.goalMl(settings?.weightKg ?: 60.0), steps)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val dailyBudget: StateFlow<Int?> = budget.daily

    fun setDailyBudget(amount: Int?) = budget.setDaily(amount)

    /** 報表期間的飲食花費。 */
    val spending: StateFlow<Spending.Summary?> = combine(date, reportLength, diary.changes, budget.daily) { d, len, _, b ->
        Triple(d.toEpochDay(), len, b)
    }
        .mapLatest { (end, len, b) -> Spending.of(diary.between(end - (len - 1), end), end - (len - 1), end, b) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private suspend fun servingFoods(entries: List<DiaryEntry>): Map<String, Food> {
        val ids = entries.mapNotNull { it.foodId }.distinct()
        if (ids.isEmpty()) return emptyMap()
        return runCatching { foods.getByIds(ids) }.getOrDefault(emptyList())
            .filter { it.servingG != null }
            .associateBy { it.id }
    }

    fun setReportLength(days: Int) {
        reportLength.value = days
    }

    fun goTo(day: LocalDate) {
        date.value = minOf(day, DayClock.today())
    }

    fun previousDay() = date.update { it.minusDays(1) }

    fun nextDay() = date.update { d -> if (d < DayClock.today()) d.plusDays(1) else d }

    fun delete(entry: DiaryEntry) {
        viewModelScope.launch { diary.delete(entry.id) }
    }

    fun update(entry: DiaryEntry) {
        viewModelScope.launch { diary.update(entry) }
    }

    fun restore(entry: DiaryEntry) {
        viewModelScope.launch { diary.add(entry.copy(id = 0)) }
    }

    /** 把前一天同一餐的內容複製到目前這一天。 */
    fun copyFromPreviousDay(meal: MealType, then: (List<Long>) -> Unit = {}) {
        val state = uiState.value ?: return
        val source = state.previousByMeal[meal].orEmpty()
        if (source.isEmpty()) return
        val day = state.date.toEpochDay()
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            then(source.mapIndexed { i, e -> diary.add(e.copy(id = 0, epochDay = day, createdAtMillis = now + i)) })
        }
    }

    fun quickAdd(
        name: String,
        kcal: Double,
        mealType: MealType,
        macros: DiaryMath.Macros? = null,
        price: Int? = null,
        nutrients: Nutrients? = null,
        day: LocalDate = date.value,
        then: (List<Long>) -> Unit = {},
    ) {
        viewModelScope.launch {
            val id = diary.add(
                DiaryMath.quickEntry(
                    name = name,
                    kcal = kcal,
                    mealType = mealType,
                    epochDay = day.toEpochDay(),
                    nowMillis = System.currentTimeMillis(),
                    macros = macros,
                    price = price,
                    nutrients = nutrients,
                ),
            )
            then(listOf(id))
        }
    }

    private inline fun <T> MutableStateFlow<T>.update(transform: (T) -> T) {
        value = transform(value)
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY]!!
                DiaryViewModel(
                    DiaryRepository.getInstance(app),
                    ProfileRepository.getInstance(app),
                    TemplateRepository.getInstance(app),
                    FoodRepository.getInstance(app),
                    WaterRepository.getInstance(app),
                    HealthRepository(app),
                    BudgetStore.getInstance(app),
                    DietRepository.getInstance(app),
                )
            }
        }
    }
}
