package app.fitbite

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import app.fitbite.core.data.PlanEntry
import app.fitbite.core.designsystem.component.ProvideWindowShape
import app.fitbite.core.designsystem.theme.FitBiteTheme
import app.fitbite.core.domain.BarcodeFood
import app.fitbite.core.domain.NextMeal
import app.fitbite.core.domain.WeekPlanner
import app.fitbite.core.model.DayClock
import app.fitbite.core.model.DiaryEntry
import app.fitbite.core.model.Food
import app.fitbite.core.model.FoodSource
import app.fitbite.core.model.MealType
import app.fitbite.core.model.NutritionTarget
import app.fitbite.core.data.RewardStore
import app.fitbite.core.domain.Rewards
import app.fitbite.feature.profile.RewardsRoute
import app.fitbite.feature.dashboard.DashboardScreen
import app.fitbite.feature.dashboard.DashboardUiState
import app.fitbite.feature.diary.EditEntrySheet
import app.fitbite.feature.diary.QuickAddSheet
import app.fitbite.feature.diary.QuickWays
import app.fitbite.feature.search.AddFoodSheet
import app.fitbite.feature.search.CustomFoodSheet
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 從下面滑出來的填寫頁：螢幕矮、字體放大時，儲存按鈕一定要看得到。 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "zh-rTW-w384dp-h832dp-xhdpi")
class SheetScreensTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val rice = Food(
        "C1", "滷肉飯（大碗）", "魯肉飯", "", "飯類", 220.0, 5.6, 8.8, 28.8, null, null, 340.0,
        FoodSource.COMMON, servingG = 320.0, servingUnit = "碗",
    )
    private val egg = DiaryEntry(
        id = 1, epochDay = DayClock.today().toEpochDay(), mealType = MealType.BREAKFAST, foodId = "C2", name = "茶葉蛋", grams = 27.5,
        kcal = 37.4, proteinG = 3.5, carbG = 0.5, fatG = 2.4, createdAtMillis = 0, price = 13,
    )

    @Test
    fun add() = sheet("sheet-add", "加入晚餐") { AddRice() }

    @Test
    @Config(qualifiers = "zh-rTW-w320dp-h480dp-xhdpi")
    fun addOnSmallScreen() = sheet("sheet-add-small", "加入晚餐", fontScale = 1.5f) { AddRice() }

    @Test
    fun addScanned() = sheet("sheet-add-scanned", "修改") {
        AddFoodSheet(
            food = rice.copy(nameZh = "鮮乳坊鮮乳", category = BarcodeFood.CATEGORY, source = FoodSource.USER, servingG = 200.0, servingUnit = "份"),
            initialGrams = 200.0, initialMeal = MealType.BREAKFAST, onDismiss = {}, onAdd = { _, _, _, _ -> }, onEdit = {},
        )
    }

    @Test
    fun editFood() = sheet("sheet-edit-food", "儲存") {
        CustomFoodSheet("", onDismiss = {}, onSave = { _, _ -> }, editing = rice.copy(source = FoodSource.USER))
    }

    @Test
    fun edit() = sheet("sheet-edit", "儲存", dark = true) {
        EditEntrySheet(egg, onDismiss = {}, onSave = {}, onDelete = {}, food = rice.copy(id = "C2", servingG = 55.0, servingUnit = "顆"))
    }

    @Test
    @Config(qualifiers = "zh-rTW-w320dp-h480dp-xhdpi")
    fun kcalOnSmallScreen() = sheet("sheet-kcal-small", "加入晚餐", fontScale = 1.5f) {
        QuickAddSheet(MealType.DINNER, onDismiss = {}, onAdd = { _, _, _, _, _ -> })
    }

    @Test
    fun kcal() = sheet("sheet-kcal", "加入晚餐", tap = "再填糖、膳食纖維、鈉") {
        QuickAddSheet(MealType.DINNER, onDismiss = {}, onAdd = { _, _, _, _, _ -> })
    }

    @Test
    fun editKcal() = sheet("sheet-edit-kcal", "儲存", dark = true) {
        EditEntrySheet(egg.copy(foodId = null, name = "公司便當", grams = null, kcal = 720.0, carbG = null), onDismiss = {}, onSave = {}, onDelete = {})
    }

    @Test
    fun drink() = sheet("sheet-drink", "加入點心", tap = "手搖飲") { Ways() }

    @Test
    fun eatOut() = sheet("sheet-eatout", "加入點心", tap = "外食快選", awaitText = "雙蔬鮪魚飯糰") { Ways() }

    @Test
    @Config(qualifiers = "zh-rTW-w320dp-h480dp-xhdpi")
    fun eatOutOnSmallScreen() = sheet("sheet-eatout-small", "加入點心", tap = "外食快選", fontScale = 1.5f, awaitText = "雙蔬鮪魚飯糰") { Ways() }

    /** 店家沒公布重量的品項只能選幾份，不顯示公克。 */
    @Test
    fun reward() {
        RewardStore.getInstance(rule.activity).update { Rewards.State(it.startDay) }
        sheet("sheet-reward", "儲存", tap = "自己寫一個") { RewardsRoute(onBack = {}) }
    }

    @Test
    fun addByPortion() = sheet("sheet-add-portion", "加入晚餐") {
        AddFoodSheet(
            food = Food("BP1", "漢堡王 華堡", "", "", "漢堡王・牛肉堡", 630.0, 30.8, 32.4, 54.9, 15.3, null, 986.0, FoodSource.BRAND, servingG = 100.0, servingUnit = "個"),
            initialMeal = MealType.DINNER, onDismiss = {}, onAdd = { _, _, _, _ -> },
        )
    }

    /** 店家只公布熱量和糖的飲料：其他營養素寫「—」，可以自己補。 */
    @Test
    fun addWithUnknownNutrients() = sheet("sheet-add-unknown", "加入點心") {
        AddFoodSheet(
            food = Food("BP2", "7-ELEVEN 珍珠奶茶", "", "", "7-ELEVEN・飲料", 420.0, null, null, null, 45.0, null, null, FoodSource.BRAND, servingG = 100.0, servingUnit = "杯"),
            initialMeal = MealType.SNACK, onDismiss = {}, onAdd = { _, _, _, _ -> },
        )
    }

    @Test
    fun nextMeal() = sheet("next-meal", "收起", tap = "更多選擇") { Next(planned = null) }

    @Test
    @Config(qualifiers = "zh-rTW-w320dp-h700dp-xhdpi")
    fun nextMealLarge() = sheet("next-meal-large", "收起", tap = "更多選擇", dark = true, fontScale = 1.5f) { Next(planned = null) }

    @Test
    fun nextMealPlanned() = sheet("next-meal-planned", "看七日計畫") {
        Next(PlanEntry(1, WeekPlanner.Slot(0, MealType.DINNER, "番茄豆腐燉雞", null, null, 480, 35.0, 40.0, 18.0, true), done = false))
    }

    @Composable
    private fun Next(planned: PlanEntry?) {
        fun item(name: String, g: Double, unit: String) = NextMeal.EatOut(rice.copy(id = name, nameZh = name, servingG = g), 420, 24, unit)
        DashboardScreen(
            DashboardUiState(
                target = NutritionTarget(1_850, 98, 210, 58), consumedKcal = 1_600, consumedProteinG = 58, consumedCarbG = 132, consumedFatG = 34,
                mascotVisible = false, planned = planned,
                nextMeal = NextMeal.Plan(
                    350, 40,
                    suggestions = listOf(NextMeal.Suggestion(rice.copy(id = "I0402402"), 150, 160, 34), NextMeal.Suggestion(rice.copy(id = "D15002"), 250, 95, 2)),
                    light = false,
                    eatOut = listOf(item("雞肉飯", 300.0, "碗"), item("鍋燒意麵", 500.0, "碗")),
                    storeCombos = listOf(NextMeal.StoreCombo(listOf(item("御飯糰（鮪魚）", 110.0, "個"), item("無糖豆漿", 400.0, "瓶")))),
                    meal = MealType.DINNER, gentle = true,
                ),
            ),
        )
    }

    @Composable
    private fun Ways() = QuickWays(MealType.SNACK, DayClock.today(), onMessage = { _, _ -> })

    @Composable
    private fun AddRice() = AddFoodSheet(
        food = rice, initialGrams = 320.0, initialMeal = MealType.DINNER, initialPrice = 45, onDismiss = {}, onAdd = { _, _, _, _ -> },
        dietWarning = "含有豬肉", onFavoriteChange = { _, _ -> },
    )

    private fun sheet(name: String, button: String, tap: String? = null, dark: Boolean = false, fontScale: Float = 1f, awaitText: String? = null, content: @Composable () -> Unit) {
        rule.setContent {
            FitBiteTheme(darkTheme = dark) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                    ProvideWindowShape {
                        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, content = content)
                    }
                }
            }
        }
        if (tap != null) rule.onNodeWithText(tap).run {
            runCatching { performScrollTo() }
            performClick()
        }
        if (awaitText != null) rule.waitUntil(30_000) { rule.onAllNodesWithText(awaitText).fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
        if (name.startsWith("next-meal")) rule.onNodeWithText(button).performScrollTo()
        rule.onNodeWithText(button).assertIsDisplayed()
        captureScreenRoboImage("${System.getProperty("screens.dir") ?: "build/screens"}/$name.png")
    }
}
