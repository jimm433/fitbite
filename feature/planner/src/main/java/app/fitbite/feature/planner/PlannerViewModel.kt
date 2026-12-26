package app.fitbite.feature.planner

import app.fitbite.core.model.DayClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.fitbite.core.data.DiaryRepository
import app.fitbite.core.data.DietRepository
import app.fitbite.core.data.FoodRepository
import app.fitbite.core.data.PantryItem
import app.fitbite.core.data.PlanEntry
import app.fitbite.core.data.PlannerRepository
import app.fitbite.core.data.ProfileRepository
import app.fitbite.core.data.ShoppingItem
import app.fitbite.core.domain.NutritionCalculator
import app.fitbite.core.domain.Recipe
import app.fitbite.core.domain.Recipes
import app.fitbite.core.domain.ShoppingList
import app.fitbite.core.domain.WeekPlanner
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.Year

class PlannerViewModel(
    private val planner: PlannerRepository,
    private val foods: FoodRepository,
    private val diet: DietRepository,
    private val profile: ProfileRepository,
    private val diary: DiaryRepository,
) : ViewModel() {
    val today: Long = DayClock.today().toEpochDay()
    private val lastDay = today + DAYS - 1

    /** 還沒讀到資料前是 null。 */
    val plan: StateFlow<List<PlanEntry>?> = planner.plan(today, lastDay).map<List<PlanEntry>, List<PlanEntry>?> { it }.state(null)
    val shopping: StateFlow<List<ShoppingItem>> = planner.shopping.state(emptyList())
    val pantry: StateFlow<List<PantryItem>> = planner.pantry.state(emptyList())

    /** 冰箱現有的東西能做的菜，以及還缺什麼。 */
    val cookable: StateFlow<List<Pair<Recipe, List<String>>>> =
        combine(planner.pantry, diet.prefs) { items, prefs -> Recipes.fromPantry(items.map { it.name }, prefs) }.state(emptyList())

    val targetKcal: StateFlow<Int?> = profile.profile
        .map { s -> s?.let { NutritionCalculator.dailyTarget(it.toUserProfile(Year.now().value)).kcal } }
        .state(null)

    /** 排計畫；原本就有計畫的話 [then] 會拿到復原的動作。 */
    fun generate(style: WeekPlanner.Style, then: (undo: () -> Unit) -> Unit = {}) {
        viewModelScope.launch {
            val target = target() ?: return@launch
            val slots = WeekPlanner.plan(today, target, style, commons(), diet.prefs.first(), newSeed(), DAYS)
            val old = plan.value.orEmpty().filterNot { it.done }.map { it.slot }
            planner.replacePlan(today, lastDay, slots)
            if (old.isNotEmpty()) then { viewModelScope.launch { planner.replacePlan(today, lastDay, old) } }
        }
    }

    /** 換一道；沒有別的可以換時呼叫 [onNone]。 */
    fun swap(entry: PlanEntry, onNone: () -> Unit) {
        viewModelScope.launch {
            val target = target() ?: return@launch
            // 自己煮的換成另一道自己煮的，外食換外食。
            val style = if (entry.slot.recipe) WeekPlanner.Style.COOK else WeekPlanner.Style.EAT_OUT
            val options = WeekPlanner.options(entry.slot.epochDay, entry.slot.meal, style, commons(), diet.prefs.first())
            val other = WeekPlanner.swap(entry.slot, plan.value.orEmpty().map { it.slot }, options, target, newSeed())
            if (other != null) planner.swap(entry.id, other) else onNone()
        }
    }

    fun remove(entry: PlanEntry) {
        viewModelScope.launch { planner.removePlan(entry.id) }
    }

    fun restore(entry: PlanEntry) {
        viewModelScope.launch { planner.restorePlan(entry) }
    }

    /** 照計畫吃了：記進當天的飲食紀錄；[then] 拿到的動作可以復原。 */
    fun eat(entry: PlanEntry, then: (undo: () -> Unit) -> Unit) {
        if (entry.done) return
        viewModelScope.launch {
            val id = planner.eat(entry, diary, foods)
            then { viewModelScope.launch { planner.uneat(entry, diary, id) } }
        }
    }

    /** 把計畫裡自己煮的菜的食材加進採購清單，扣掉冰箱已有的；回傳加了幾樣。 */
    fun shopForPlan(then: (Int) -> Unit) {
        viewModelScope.launch {
            val recipes = plan.value.orEmpty().filter { it.slot.recipe && !it.done }.mapNotNull { Recipes.byName(it.slot.name) }
            val lines = ShoppingList.forRecipes(recipes, planner.pantry.first().map { it.name })
            planner.addShopping(lines)
            then(lines.size)
        }
    }

    fun shopFor(recipe: Recipe, missing: List<String>) {
        viewModelScope.launch {
            planner.addShopping(recipe.ingredients.filter { it.first in missing }.map { ShoppingList.Line(it.first, it.second) })
        }
    }

    fun addShopping(name: String, amount: String) {
        viewModelScope.launch { planner.addShopping(listOf(ShoppingList.Line(name.trim(), amount.trim()))) }
    }

    fun setChecked(item: ShoppingItem, checked: Boolean) {
        viewModelScope.launch { planner.setChecked(item.id, checked) }
    }

    fun removeShopping(item: ShoppingItem) {
        viewModelScope.launch { planner.removeShopping(item.id) }
    }

    fun restoreShopping(item: ShoppingItem) {
        viewModelScope.launch { planner.restoreShopping(item) }
    }

    fun checkedToPantry() {
        viewModelScope.launch { planner.checkedToPantry() }
    }

    fun savePantry(item: PantryItem) {
        viewModelScope.launch { planner.savePantry(item) }
    }

    fun removePantry(item: PantryItem) {
        viewModelScope.launch { planner.removePantry(item.id) }
    }

    fun restorePantry(item: PantryItem) {
        viewModelScope.launch { planner.restorePantry(item) }
    }

    private suspend fun target(): Int? =
        profile.profile.first()?.let { NutritionCalculator.dailyTarget(it.toUserProfile(Year.now().value)).kcal }

    private suspend fun commons() = runCatching { foods.commonFoods() }.getOrDefault(emptyList())

    private fun newSeed() = (System.currentTimeMillis() / 1000).toInt()

    private fun <T> kotlinx.coroutines.flow.Flow<T>.state(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)

    companion object {
        const val DAYS = 7

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY]!!
                PlannerViewModel(
                    PlannerRepository.getInstance(app),
                    FoodRepository.getInstance(app),
                    DietRepository.getInstance(app),
                    ProfileRepository.getInstance(app),
                    DiaryRepository.getInstance(app),
                )
            }
        }
    }
}
