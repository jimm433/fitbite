package app.fitbite.feature.dashboard

import app.fitbite.core.model.DayClock
import app.fitbite.core.data.PetBondStore
import app.fitbite.core.data.PlanEntry
import app.fitbite.core.data.PlannerRepository
import app.fitbite.core.model.MealType
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.fitbite.core.data.AdviceStore
import app.fitbite.core.data.DiaryRepository
import app.fitbite.core.data.DietRepository
import app.fitbite.core.data.FastingStore
import app.fitbite.core.data.FoodRepository
import app.fitbite.core.domain.Fasting
import app.fitbite.core.domain.NextMeal
import app.fitbite.core.data.MascotRepository
import app.fitbite.core.domain.DiaryMath
import app.fitbite.core.data.ProfileRepository
import app.fitbite.core.data.WaterRepository
import app.fitbite.core.data.WeightRepository
import app.fitbite.core.domain.Hydration
import app.fitbite.core.domain.YesterdayRecap
import java.time.LocalDate
import app.fitbite.core.domain.MascotMood
import app.fitbite.core.domain.NutritionCalculator
import app.fitbite.core.domain.PetGrowth
import app.fitbite.core.domain.Streak
import app.fitbite.core.domain.Spending
import app.fitbite.core.domain.TargetAdjust
import app.fitbite.core.data.BudgetStore
import app.fitbite.core.model.DiaryEntry
import app.fitbite.core.model.DietPrefs
import app.fitbite.core.model.Food
import app.fitbite.core.model.Mascot
import app.fitbite.core.model.NutritionTarget
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import java.time.Year

/** 要記下的一樣食物和份量。 */
data class MealPick(val food: Food, val grams: Double)

data class DashboardUiState(
    val target: NutritionTarget,
    val consumedKcal: Int,
    val consumedProteinG: Int,
    val consumedCarbG: Int,
    val consumedFatG: Int,
    /** 有食物沒有這項資料，加總會比實際少。 */
    val partial: DiaryMath.PartialMacros = DiaryMath.PartialMacros(),
    val mascot: Mascot = Mascot.KAKA,
    val mascotVisible: Boolean = true,
    val mood: MascotMood.Mood = MascotMood.pick(12, 0, 0),
    val streakDays: Int = 0,
    val growth: PetGrowth.Level = PetGrowth.of(0),
    val hour: Int = 12,
    val nextMeal: NextMeal.Plan? = null,
    /** 七日計畫裡，下一餐已經排好的那道。 */
    val planned: PlanEntry? = null,
    /** 推薦時避開的飲食偏好摘要，沒設定時是空字串。 */
    val dietSummary: String = "",
    /** 依體重變化建議的目標調整。 */
    val adjust: TargetAdjust.Proposal? = null,
    /** 連續 3 天吃太少時，這 3 天的平均熱量。 */
    val lowIntakeKcal: Int? = null,
    val waterMl: Int = 0,
    val waterGoalMl: Int = 2000,
    /** 早上首頁顯示的昨天回顧一句話。 */
    val yesterdayLine: String? = null,
    /** 喝水連續達標天數。 */
    val waterStreak: Int = 0,
    /** 今天每一餐記了什麼。 */
    val entriesByMeal: Map<MealType, List<DiaryEntry>> = emptyMap(),
    /** 摸摸夥伴的累積天數與今天摸過沒。 */
    val petDays: Int = 0,
    val pettedToday: Boolean = false,
    /** 斷食時間現在走到哪；沒開時是 null。 */
    val fasting: Fasting.Now? = null,
) {
    /** 今天記過的餐別（照顧夥伴的「飽飽」用）。 */
    val mealsLogged: Set<MealType> get() = entriesByMeal.keys
}

/**
 * 首頁儀表板。目標來自個人資料，攝取量來自今天的飲食紀錄。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(
    private val repository: ProfileRepository,
    private val mascotRepository: MascotRepository,
    private val diary: DiaryRepository,
    private val foods: FoodRepository,
    private val water: WaterRepository,
    private val petBond: PetBondStore,
    dietRepository: DietRepository,
    weights: WeightRepository,
    private val advice: AdviceStore,
    budget: BudgetStore,
    private val planner: PlannerRepository,
    private val fastingStore: FastingStore,
) : ViewModel() {

    private val candidates = flow { emit(runCatching { foods.getByIds(NextMeal.candidateIds) }.getOrDefault(emptyList())) }

    /** 常見外食；設了每日預算時，拿掉記過價錢而且太貴的。 */
    private val commons = combine(
        flow { emit(runCatching { foods.commonFoods() }.getOrDefault(emptyList())) },
        diary.changes,
        budget.daily,
    ) { list, _, daily -> list to daily }
        .mapLatest { (list, daily) ->
            if (daily == null) return@mapLatest list
            val expensive = Spending.tooExpensive(diary.all(), daily)
            list.filter { it.id !in expensive }
        }

    /** 使用者按「換一批」的次數。 */
    private val shuffle = MutableStateFlow(0)

    private data class MealInputs(
        val candidates: List<Food>,
        val commons: List<Food>,
        val diet: DietPrefs,
        val recentIds: Set<String>,
        val rotation: NextMeal.Rotation,
    )

    private data class NextInputs(
        val input: MealInputs?,
        val meals: Map<MealType, List<DiaryEntry>>,
        val planned: List<PlanEntry>,
        val window: FastingMeals,
    )

    /** 每分鐘檢查一次日期與小時，讓跨日與角色動作自動更新。 */
    private val clock = flow {
        while (true) {
            val now = LocalDateTime.now()
            emit(DayClock.dayOf(now).toEpochDay() to DayClock.routineHour(now.hour))
            delay(60_000)
        }
    }.distinctUntilChanged()

    /** 今天和前 3 天吃過的食物，推薦時盡量不重複。 */
    private val recentIds = combine(clock.map { it.first }.distinctUntilChanged(), diary.changes) { day, _ -> day }
        .mapLatest { day ->
            diary.between(day - 3, day).mapNotNull { it.foodId }.toSet()
        }

    private val mealInputs = combine(
        candidates,
        commons,
        dietRepository.prefs,
        recentIds,
        combine(clock.map { it.first }.distinctUntilChanged(), shuffle) { day, n -> NextMeal.Rotation(day, n) },
    ) { a, b, diet, recent, rotation -> MealInputs(a, b, diet, recent, rotation) }

    private val todayTotals = clock
        .map { it.first }
        .distinctUntilChanged()
        .flatMapLatest { day -> diary.entriesFor(day) }
        .map { DiaryMath.totals(it) }

    private val todayMeals = clock
        .map { it.first }
        .distinctUntilChanged()
        .flatMapLatest { day -> diary.entriesFor(day) }
        .map { entries -> entries.groupBy { it.mealType } }

    private val todayPlan = clock
        .map { it.first }
        .distinctUntilChanged()
        .flatMapLatest { day -> planner.plan(day, day) }

    /** 斷食時間的倒數，每分鐘更新；沒開時是 null。 */
    private val fasting = combine(fastingStore.state, repository.profile) { s, profile -> s.activePlan(profile) to s.restUntil }
        .distinctUntilChanged()
        .flatMapLatest { (plan, rest) ->
            if (plan == null) flowOf<Fasting.Now?>(null)
            else flow<Fasting.Now?> {
                while (true) {
                    emit(Fasting.now(plan, LocalDateTime.now(), rest))
                    delay(60_000 - System.currentTimeMillis() % 60_000)
                }
            }
        }

    private data class FastingMeals(val meals: List<MealType>?, val twoMeals: Boolean)

    /** 斷食時今天還能吃哪幾餐；每分鐘都算，但有變才重新推薦。 */
    private val fastingMeals = combine(fasting, todayMeals) { now, logged ->
        FastingMeals(
            meals = now?.let { Fasting.mealsAhead(it, LocalDateTime.now(), logged.keys) },
            twoMeals = now != null && now.phase != Fasting.Phase.RESTING && now.plan.skipsBreakfast,
        )
    }.distinctUntilChanged()

    private val bond = combine(clock.map { it.first }.distinctUntilChanged(), petBond.state) { day, s ->
        s.days to (s.lastDay == day)
    }

    private val streak = clock
        .map { it.first }
        .distinctUntilChanged()
        .flatMapLatest { day -> diary.loggedDays(0).map { Streak.current(it, day) to it.size } }

    private val todayWater = clock
        .map { it.first }
        .distinctUntilChanged()
        .flatMapLatest { day -> water.mlFor(day) }

    /** 昨天記了哪些餐、喝水有沒有達標（早上的回顧用）。 */
    private val yesterday = combine(
        clock,
        repository.profile.filterNotNull().map { Hydration.goalMl(it.weightKg) }.distinctUntilChanged(),
    ) { (day, hour), goal -> Triple(day - 1, hour, goal) }
        .distinctUntilChanged()
        .mapLatest { (day, hour, goal) ->
            if (hour !in YesterdayRecap.MORNING_HOURS) return@mapLatest null
            val meals = diary.entriesFor(day).first().map { it.mealType }
            val waterDone = water.mlFor(day).first() >= goal
            YesterdayRecap.line(meals, waterDone, hour)
        }

    /** 最近 60 天裡喝水達標的日子，算連續天數用；喝水有變動或換日時重算。 */
    private val waterStreak = combine(
        clock.map { it.first }.distinctUntilChanged(),
        water.changes,
        repository.profile.filterNotNull().map { Hydration.goalMl(it.weightKg) }.distinctUntilChanged(),
    ) { day, _, goal -> day to goal }
        .mapLatest { (day, goal) ->
            val done = water.range(day - 60, day).first().filterValues { it >= goal }.keys
            Hydration.streak(done, day)
        }

    /** 首頁的健康建議：目標調整與吃太少提醒，處理過的一週內不再出現。 */
    private val healthAdvice = combine(
        clock.map { it.first }.distinctUntilChanged(),
        repository.profile.filterNotNull(),
        diary.changes,
        weights.history(0),
        advice.state,
    ) { day, settings, _, history, handled ->
        val byDay = diary.between(day - 14, day - 1).groupBy { it.epochDay }
        val kcal = byDay.mapValues { (_, entries) -> entries.sumOf { it.kcal } }
        val year = Year.now().value
        val adjust = TargetAdjust.propose(settings, year, history.map { it.epochDay to it.kg }, kcal, day, handled.adjustDay)
        val lowRecentlyHandled = handled.lowIntakeDay?.let { day - it < TargetAdjust.COOLDOWN_DAYS } ?: false
        val low = if (lowRecentlyHandled) null else TargetAdjust.lowIntake(
            minimumKcal = NutritionCalculator.minimumKcal(settings.sex),
            dailyKcal = kcal,
            mealsPerDay = byDay.mapValues { (_, entries) -> entries.map { it.mealType }.distinct().size },
            today = day,
        )
        // 已經吃太少時不再建議少吃。
        adjust.takeUnless { low != null && it != null && it.deltaKcal < 0 } to low
    }

    val uiState: StateFlow<DashboardUiState?> = combine(
        repository.profile.filterNotNull(),
        mascotRepository.preference,
        clock,
        todayTotals,
        streak,
    ) { settings, pref, (_, hour), totals, (streakDays, totalDays) ->
        val target = NutritionCalculator.dailyTarget(settings.toUserProfile(Year.now().value))
        val consumed = totals.kcal
        DashboardUiState(
            target = target,
            consumedKcal = consumed,
            consumedProteinG = totals.proteinG,
            consumedCarbG = totals.carbG,
            consumedFatG = totals.fatG,
            partial = totals.partial,
            mascot = pref.mascot,
            mascotVisible = pref.visible,
            mood = MascotMood.pick(hour, consumed, target.kcal),
            streakDays = streakDays,
            growth = PetGrowth.of(totalDays),
            hour = hour,
            waterGoalMl = Hydration.goalMl(settings.weightKg),
        )
    }.combine(combine(mealInputs.orAfterWait(null), todayMeals, todayPlan, fastingMeals, ::NextInputs)) { state, (input, meals, planned, window) ->
        if (input == null) return@combine state
        val next = NextMeal.plan(
            candidates = input.candidates,
            remainingKcal = state.target.kcal - state.consumedKcal,
            proteinGapG = state.target.proteinG - state.consumedProteinG,
            hour = state.hour,
            commons = input.commons,
            prefs = input.diet,
            recentIds = input.recentIds,
            rotation = input.rotation,
            logged = meals.keys,
            fastingMeals = window.meals,
            twoMeals = window.twoMeals,
        )
        state.copy(
            dietSummary = input.diet.summary,
            // 有食物不知道含多少蛋白質時，不寫「還差多少」。
            nextMeal = if (state.partial.protein) next.copy(proteinGapG = 0) else next,
            planned = planned.firstOrNull { it.slot.meal == next.meal && !it.done },
        )
    }.combine(todayWater) { state, ml -> state.copy(waterMl = ml) }
        .combine(yesterday.orAfterWait(null)) { state, line -> state.copy(yesterdayLine = line) }
        .combine(waterStreak.orAfterWait(0)) { state, days -> state.copy(waterStreak = days) }
        .combine(fasting) { state, now -> state.copy(fasting = now) }
        .combine(todayMeals) { state, meals -> state.copy(entriesByMeal = meals) }
        .combine(bond) { state, (days, petted) -> state.copy(petDays = days, pettedToday = petted) }
        .combine(healthAdvice.orAfterWait(null to null)) { state, (adjust, low) -> state.copy(adjust = adjust, lowIntakeKcal = low) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** 同意或略過目標調整；兩種都一週後才會再問。 */
    fun answerAdjust(proposal: TargetAdjust.Proposal, accept: Boolean) {
        viewModelScope.launch {
            if (accept) {
                repository.profile.first()?.let { repository.save(it.copy(kcalOffset = it.kcalOffset + proposal.deltaKcal)) }
            }
            advice.adjustHandled(DayClock.today().toEpochDay())
        }
    }

    fun dismissLowIntake() {
        advice.lowIntakeHandled(DayClock.today().toEpochDay())
    }

    /** 吃太少的提醒裡按「先關掉斷食」。 */
    fun stopFasting() {
        fastingStore.stop()
        dismissLowIntake()
    }

    fun shuffleNextMeal() {
        shuffle.update { it + 1 }
    }

    /** 把推薦的東西記到這一餐；[then] 拿到的動作可以復原。 */
    fun log(picks: List<MealPick>, meal: MealType, then: (undo: () -> Unit) -> Unit) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val day = DayClock.today().toEpochDay()
            val ids = picks.mapIndexed { i, p -> diary.add(DiaryMath.entryFor(p.food, p.grams, meal, day, now + i)) }
            then { viewModelScope.launch { ids.forEach { diary.delete(it) } } }
        }
    }

    /** 照七日計畫吃了。 */
    fun eatPlanned(entry: PlanEntry, then: (undo: () -> Unit) -> Unit) {
        viewModelScope.launch {
            val id = planner.eat(entry, diary, foods)
            then { viewModelScope.launch { planner.uneat(entry, diary, id) } }
        }
    }

    fun addWater(deltaMl: Int) {
        viewModelScope.launch { water.add(DayClock.today().toEpochDay(), deltaMl) }
    }

    /** 摸摸夥伴：一天算一次親密度。 */
    fun petMascot() {
        petBond.pet(DayClock.today().toEpochDay())
    }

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
                DashboardViewModel(
                    ProfileRepository.getInstance(app),
                    MascotRepository.getInstance(app),
                    DiaryRepository.getInstance(app),
                    FoodRepository.getInstance(app),
                    WaterRepository.getInstance(app),
                    PetBondStore.getInstance(app),
                    DietRepository.getInstance(app),
                    WeightRepository.getInstance(app),
                    AdviceStore.getInstance(app),
                    BudgetStore.getInstance(app),
                    PlannerRepository.getInstance(app),
                    FastingStore.getInstance(app),
                )
            }
        }
    }
}

/**
 * 等超過 [WAIT_MS] 還沒有資料就先給 [fallback]，讓首頁先出現；真的資料到了再補上。
 * 例如剛安裝或更新食物資料時，要先花幾秒匯入。
 */
internal fun <T> Flow<T>.orAfterWait(fallback: T): Flow<T> = channelFlow {
    val waiting = launch {
        delay(WAIT_MS)
        send(fallback)
    }
    collect {
        waiting.cancel()
        send(it)
    }
}

private const val WAIT_MS = 300L
