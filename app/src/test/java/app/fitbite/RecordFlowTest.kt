package app.fitbite

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.AnnotatedString
import app.fitbite.core.data.DiaryRepository
import app.fitbite.core.data.FoodRepository
import app.fitbite.core.data.WeighIn
import app.fitbite.core.data.WeightRepository
import app.fitbite.core.designsystem.theme.FitBiteTheme
import app.fitbite.core.domain.DiaryMath
import app.fitbite.core.model.DayClock
import app.fitbite.core.model.DiaryEntry
import app.fitbite.core.model.Food
import app.fitbite.core.model.FoodSource
import app.fitbite.core.model.MealType
import app.fitbite.core.model.Nutrients
import app.fitbite.core.model.nutrients
import app.fitbite.feature.diary.EditEntrySheet
import app.fitbite.feature.diary.QuickWays
import app.fitbite.feature.profile.WeightRoute
import app.fitbite.feature.search.SearchRoute
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 用真的食物資料庫和日記走一遍：找食物、記錄、復原、再記一次。 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "zh-rTW-w384dp-h832dp-xhdpi")
class RecordFlowTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    // 不用 rule.activity：在背景執行緒拿會卡住。
    private val app: Application get() = RuntimeEnvironment.getApplication()
    private val today = DayClock.today().toEpochDay()
    private val diary get() = DiaryRepository.getInstance(app)
    private val weights get() = WeightRepository.getInstance(app)

    /** 資料庫是整個程式共用的，走完要清乾淨，才不會影響別的測試。 */
    @After
    fun clean() = background { wipe() }

    @Test
    fun searchAddUndoAndRepeat() {
        background { wipe() }
        show { SearchRoute(onBack = {}, initialMeal = MealType.LUNCH) }

        rule.onNode(hasSetTextAction()).performTextInput("牛奶")
        awaitText("鮮奶")
        rule.onNodeWithText("鮮奶").performClick()
        awaitText("加入午餐")
        rule.onNodeWithText("加入午餐").performClick()
        awaitText("已把 鮮奶 加入午餐")
        assertEquals(listOf("鮮奶" to MealType.LUNCH), logged())

        rule.onNodeWithText("復原").performClick()
        rule.waitUntil("復原後應該沒有紀錄", 10_000) { logged().isEmpty() }
    }

    /** 外食快選照品牌點兩樣，各記一筆，可以一起復原。 */
    @Test
    fun orderFromBrandMenu() {
        background { wipe() }
        show { SearchRoute(onBack = {}, initialMeal = MealType.LUNCH, quickWays = { meal, onMessage -> QuickWays(meal, DayClock.today(), onMessage) }) }
        rule.onNodeWithText("外食快選").performClick()
        awaitText("麥當勞")
        rule.onNodeWithText("麥當勞").performScrollTo().performClick()
        awaitText("大麥克")
        rule.onNodeWithContentDescription("大麥克 多一份").performScrollTo().performClick()
        rule.onNodeWithContentDescription("麥香魚 多一份").performScrollTo().performClick()
        rule.onNodeWithText("加入午餐").performClick()
        awaitText("已把 麥當勞 大麥克 等 2 項 加入午餐")
        assertEquals(setOf("麥當勞 大麥克" to MealType.LUNCH, "麥當勞 麥香魚" to MealType.LUNCH), logged().toSet())
        rule.onNodeWithText("復原").performClick()
        // 兩筆是一筆刪完再刪下一筆，中間要讓畫面執行緒跑。
        rule.waitUntil("復原後應該沒有紀錄", 10_000) {
            rule.waitForIdle()
            logged().isEmpty()
        }
    }

    /** 自己輸入熱量時填的營養素要存起來，沒填的是「不知道」；事後可以補填，也能跟著熱量調整。 */
    @Test
    fun typedNutrientsAreSavedAndEditable() {
        background { wipe() }
        show { SearchRoute(onBack = {}, initialMeal = MealType.LUNCH, quickWays = { meal, onMessage -> QuickWays(meal, DayClock.today(), onMessage) }) }
        rule.onNodeWithText("輸入熱量").performClick()
        awaitText("快速輸入熱量")
        // 依序是搜尋框、名稱、熱量、蛋白質、碳水、脂肪、花費。
        type(2, "600")
        type(3, "30")
        type(5, "20.5")
        rule.onNodeWithText("加入午餐").performClick()
        rule.waitUntil("記下營養素", 10_000) { background { diary.entriesFor(today).first() }.isNotEmpty() }
        val saved = background { diary.entriesFor(today).first() }.single()
        assertEquals(Nutrients(proteinG = 30.0, fatG = 20.5), saved.nutrients)
    }

    @Test
    fun missingNutrientsCanBeFilledLater() {
        var saved: DiaryEntry? = null
        val entry = DiaryMath.quickEntry("便當", 600.0, MealType.LUNCH, today, 1, nutrients = Nutrients(proteinG = 30.0))
        show { EditEntrySheet(entry, onDismiss = {}, onSave = { saved = it }, onDelete = {}) }
        // 依序是熱量、蛋白質、碳水、脂肪、花費。只改熱量，填過的數字不會自己變。
        type(0, "300")
        rule.onNodeWithText("儲存").performClick()
        assertEquals(300.0 to 30.0, saved?.let { it.kcal to it.proteinG })
        rule.onNodeWithText("營養素跟著熱量一起調整").performScrollTo().performClick()
        type(2, "45")
        rule.onNodeWithText("儲存").performClick()
        assertEquals(Nutrients(proteinG = 15.0, carbG = 45.0), saved?.nutrients)
    }

    /** 店家沒公布的可以事後補，改份量時沒動過的跟著換算，公布過的不給改。 */
    @Test
    fun gapsInStoreDataCanBeFilled() {
        var saved: DiaryEntry? = null
        val tea = Food("BPt", "測試奶茶", "", "", "7-ELEVEN・飲料", 400.0, null, null, null, 40.0, null, null, FoodSource.BRAND, servingG = 100.0, servingUnit = "杯")
        val entry = DiaryMath.entryFor(tea, 100.0, MealType.SNACK, today, 1)
        show { EditEntrySheet(entry, onDismiss = {}, onSave = { saved = it }, onDelete = {}, food = tea) }
        // 依序是蛋白質、碳水、脂肪、花費；份量用選的。
        type(0, "5")
        rule.onNodeWithText("儲存").performClick()
        assertEquals(Nutrients(proteinG = 5.0, sugarG = 40.0), saved?.nutrients)
        rule.onNodeWithText("2 杯").performScrollTo().performClick()
        rule.onNodeWithText("儲存").performClick()
        assertEquals(800.0 to 80.0, saved?.let { it.kcal to it.sugarG })
    }

    private fun type(index: Int, text: String) {
        rule.onAllNodes(hasSetTextAction())[index].performSemanticsAction(SemanticsActions.SetText) { it(AnnotatedString(text)) }
        rule.waitForIdle()
    }

    @Test
    fun repeatRecentWithOneTap() {
        background {
            wipe()
            val rice = FoodRepository.getInstance(app).search("滷肉飯").first()
            diary.add(DiaryMath.entryFor(rice, 320.0, MealType.LUNCH, today - 1, 1))
            diary.add(DiaryMath.quickEntry("珍珠奶茶", 450.0, MealType.SNACK, today - 1, 2))
            diary.add(DiaryMath.quickEntry("", 300.0, MealType.SNACK, today - 1, 3))
        }
        show { SearchRoute(onBack = {}, initialMeal = MealType.DINNER) }
        awaitText("珍珠奶茶")
        rule.onNodeWithContentDescription("再記一次 珍珠奶茶").performClick()
        rule.waitUntil("一按就記好", 10_000) { logged() == listOf("珍珠奶茶" to MealType.DINNER) }
        // 沒取名的熱量不知道是什麼，不列在最近吃過。
        assertEquals(0, rule.onAllNodesWithContentDescription("再記一次 ${DiaryMath.UNNAMED}").fetchSemanticsNodes().size)
    }

    @Test
    fun deletedWeightCanComeBack() {
        background {
            wipe()
            weights.record(today - 1, 62.4)
        }
        show { WeightRoute(onBack = {}) }
        awaitText("體重歷史")
        rule.onNodeWithContentDescription("刪除這筆").performClick()
        awaitText("復原")
        assertEquals(emptyList<WeighIn>(), background { weights.history(0).first() })
        rule.onNodeWithText("復原").performClick()
        rule.waitUntil("體重要回來", 10_000) { background { weights.history(0).first() } == listOf(WeighIn(today - 1, 62.4)) }
    }

    /** 自訂食物改了數字，最近吃過的一鍵再記要用新的，舊紀錄不變。 */
    @Test
    fun editedCustomFoodIsUsedNextTime() {
        val foods = FoodRepository.getInstance(app)
        val shake = background {
            wipe()
            foods.saveCustom(
                Food(
                    id = "", nameZh = "測試高蛋白", alias = "", nameEn = "", category = "我的食物",
                    kcalPer100g = 400.0, proteinG = 60.0, fatG = null, carbG = null, sugarG = null, fiberG = null, sodiumMg = null,
                    source = FoodSource.USER, servingG = 30.0, servingUnit = "份",
                ),
            ).also { diary.add(DiaryMath.entryFor(it, 30.0, MealType.BREAKFAST, today - 1, 1)) }
        }
        try {
            show { SearchRoute(onBack = {}, initialMeal = MealType.BREAKFAST) }
            awaitText("測試高蛋白")
            rule.onNodeWithText("測試高蛋白").performClick()
            awaitText("修改")
            rule.onNodeWithText("修改").performScrollTo().performClick()
            awaitText("修改自訂食物")
            // 測試環境裡彈出視窗拿不到焦點，直接改輸入框的內容。
            rule.onNode(hasSetTextAction() and hasText("120")).performSemanticsAction(SemanticsActions.SetText) { it(AnnotatedString("150")) }
            rule.onNodeWithText("儲存").performClick()
            awaitText("加入早餐")
            rule.onNodeWithText("加入早餐").performClick()
            rule.waitUntil("記下新的熱量", 10_000) { background { diary.entriesFor(today).first() }.map { it.kcal.roundToInt() } == listOf(150) }
            assertEquals(listOf(120), background { diary.entriesFor(today - 1).first() }.map { it.kcal.roundToInt() })
        } finally {
            background { foods.deleteCustom(shake.id) }
        }
    }

    private suspend fun wipe() {
        diary.all().forEach { diary.delete(it.id) }
        weights.history(0).first().forEach { weights.delete(it.epochDay) }
    }

    private fun logged(): List<Pair<String, MealType>> =
        background { diary.entriesFor(today).first() }.map { e: DiaryEntry -> e.name to e.mealType }

    private fun show(content: @androidx.compose.runtime.Composable () -> Unit) =
        rule.setContent { FitBiteTheme(darkTheme = false) { Surface(Modifier.fillMaxSize(), content = content) } }

    private fun awaitText(text: String) = rule.waitUntil("等不到「$text」", 15_000) {
        rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    }

    private fun <T> background(block: suspend () -> T): T =
        runBlocking { CoroutineScope(Dispatchers.IO).async { block() }.await() }
}
