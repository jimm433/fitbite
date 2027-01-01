package app.fitbite

import android.Manifest
import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import app.fitbite.core.data.FastingStore
import app.fitbite.core.data.NotificationRules
import app.fitbite.core.data.ProfileRepository
import app.fitbite.core.designsystem.component.BackHeader
import app.fitbite.core.designsystem.component.ProvideWindowShape
import app.fitbite.core.designsystem.theme.BrandStyle
import app.fitbite.core.designsystem.theme.FitBiteTheme
import app.fitbite.core.domain.Fasting
import app.fitbite.core.domain.Fasting.Answers
import app.fitbite.core.domain.Fasting.Event
import app.fitbite.core.domain.NextMeal
import app.fitbite.core.model.ActivityLevel
import app.fitbite.core.model.Food
import app.fitbite.core.model.FoodSource
import app.fitbite.core.model.GoalType
import app.fitbite.core.model.MealType
import app.fitbite.core.model.NutritionTarget
import app.fitbite.core.model.ProfileSettings
import app.fitbite.core.model.Sex
import app.fitbite.feature.dashboard.DashboardScreen
import app.fitbite.feature.dashboard.DashboardUiState
import app.fitbite.feature.profile.FastingHome
import app.fitbite.feature.profile.FastingQuestions
import app.fitbite.feature.profile.FastingResult
import app.fitbite.feature.profile.FastingRoute
import app.fitbite.feature.profile.RegularMeals
import app.fitbite.feature.reminder.FastingReminders
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDateTime

/** 斷食時間的每一種畫面。設了 SCREENS_DIR 時順便輸出截圖。 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "zh-rTW-w384dp-h1100dp-xhdpi")
class FastingScreensTest {
    private val body = Fasting.Body(30, 23.0, restricted = false, gaining = false)
    private val skipper = Answers(breakfast = Fasting.Breakfast.NEVER, experience = Fasting.Experience.USED)
    private val plan = Fasting.Plan(16, 12 * 60)
    private val evening = LocalDateTime.of(2027, 1, 4, 16, 40)
    private val morning = LocalDateTime.of(2027, 1, 4, 9, 15)

    @Test
    fun themes() = BrandStyle.entries.forEach { style ->
        listOf(false, true).forEach { dark ->
            val name = style.name.lowercase() + if (dark) "-dark" else ""
            shoot("fasting-eating-$name", dark, style) { Home(evening) }
            shoot("fasting-result-$name", dark, style) { Result(skipper) }
            shoot("fasting-today-$name", dark, style) { Today(evening) }
        }
    }

    @Test
    fun states() {
        shoot("fasting-waiting", dark = true) { Home(morning) }
        shoot("fasting-resting") { Home(morning, rest = morning.withHour(12).withMinute(0)) }
        shoot("fasting-doctor") { Result(skipper.copy(conditions = setOf(Fasting.Condition.DIABETES))) }
        shoot("fasting-night", dark = true) { Result(Answers(wake = 960, sleep = 480, shift = Fasting.Shift.NIGHT, lateNight = Fasting.LateNight.OFTEN)) }
        shoot("fasting-blocked") { Result(skipper, body.copy(ageYears = 16)) }
        shoot("fasting-regular") { Page { RegularMeals(Answers(), Fasting.Block.UNDERWEIGHT, {}, {}) } }
        shoot("fasting-off", dark = true) { Page { RegularMeals(Answers(), null, {}, {}) } }
        shoot("fasting-today-waiting", dark = true) { Today(morning) }
        repeat(5) { step -> shoot("fasting-ask-${step + 1}", dark = step % 2 == 1) { Page { FastingQuestions(step, 5, skipper, {}, {}, answered = step == 2) } } }
    }

    @Test
    @Config(qualifiers = "zh-rTW-w320dp-h1400dp-xhdpi")
    fun largeText() {
        shoot("fasting-large-home", fontScale = 1.5f) { Home(evening) }
        shoot("fasting-large-result", fontScale = 1.5f) { Result(skipper) }
        shoot("fasting-large-today", fontScale = 1.5f) { Today(evening) }
        shoot("fasting-large-ask", fontScale = 1.5f) { Page { FastingQuestions(0, 5, skipper, {}, {}) } }
        shoot("fasting-narrow-home") { Home(morning) }
    }

    @Composable
    private fun Page(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) = Column(Modifier.fillMaxSize()) {
        BackHeader("斷食時間", {})
        content()
    }

    @Composable
    private fun Home(at: LocalDateTime, rest: LocalDateTime? = null) =
        Page { FastingHome(Fasting.now(plan, at, rest), at, skipper, remind = true, {}, {}, {}, {}, {}, {}) }

    @Composable
    private fun Result(answers: Answers, body: Fasting.Body = this.body) = Page { FastingResult(answers, body, null) {} }

    @Composable
    private fun Today(at: LocalDateTime) {
        val food = Food("C1", "番茄蛋湯麵", "", "", "外食", 95.0, 8.0, 4.0, 12.0, 1.0, 1.0, 300.0, FoodSource.COMMON, servingG = 550.0, servingUnit = "碗")
        DashboardScreen(
            DashboardUiState(
                NutritionTarget(1_850, 98, 210, 58), 620, 30, 70, 20, mascotVisible = false, waterMl = 750,
                fasting = Fasting.now(plan, at),
                nextMeal = NextMeal.Plan(620, 40, emptyList(), light = false, eatOut = listOf(NextMeal.EatOut(food, 520, 24, "碗")), meal = MealType.LUNCH),
            ),
        )
    }

    private fun shoot(name: String, dark: Boolean = false, style: BrandStyle = BrandStyle.BENTO, fontScale: Float = 1f, content: @Composable () -> Unit) =
        captureRoboImage("${System.getProperty("screens.dir") ?: "build/screens"}/$name.png") {
            FitBiteTheme(darkTheme = dark, style = style) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                    ProvideWindowShape { Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, content = content) }
                }
            }
        }
}

/** 從第一題走到開始、先吃、關掉；和提醒該不該送。 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "zh-rTW-w384dp-h1400dp-xhdpi")
class FastingFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val settings = ProfileSettings(Sex.FEMALE, 1997, 162.0, 62.4, ActivityLevel.LIGHT, GoalType.LOSE, false)

    private fun save(s: ProfileSettings) {
        // rule.activity 只能在主執行緒拿。
        val profiles = ProfileRepository.getInstance(rule.activity.applicationContext)
        val job = CoroutineScope(Dispatchers.Default).async { runCatching { profiles.save(s) } }
        rule.waitUntil(30_000) { job.isCompleted }
        runBlocking { job.await() }.getOrThrow()
    }

    private fun tap(text: String) {
        rule.waitUntil("等不到「$text」", 10_000) { rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText(text).run {
            runCatching { performScrollTo() }
            performClick()
        }
        rule.waitForIdle()
    }

    @Test
    fun answerStartEatEarlyAndStop() {
        val context = rule.activity.applicationContext
        val store = FastingStore.getInstance(context)
        store.stop()
        save(settings)
        rule.setContent { FitBiteTheme { FastingRoute(onBack = {}) } }
        listOf("下一題", "幾乎不吃", "很少", "試過，覺得還可以", "都沒有", "看適合我的時間", "就用這個時間").forEach(::tap)
        assertEquals(Fasting.Plan(16, 12 * 60), store.state.value.plan)

        // 測試跑的時候可能在吃東西的時間，也可能不在。
        val eating = Fasting.now(store.state.value.plan!!, LocalDateTime.now()).phase == Fasting.Phase.EATING
        tap(if (eating) "這次先不斷食" else "餓了，現在就吃")
        assertTrue(store.state.value.restUntil!!.isAfter(LocalDateTime.now()))
        tap("繼續斷食")
        assertNull(store.state.value.restUntil)

        // 後來懷孕了：不用自己關，馬上改成三餐規律。
        assertEquals(store.state.value.plan, store.state.value.activePlan(settings))
        assertNull(store.state.value.activePlan(settings.copy(weightGoalRestricted = true)))

        tap("關掉斷食")
        assertNull(store.state.value.plan)
        tap("打開斷食")
        rule.onNodeWithText("下一題").assertExists()
    }

    @Test
    fun remindsOnlyWhenItIsTimeToEat() {
        val context = rule.activity.application
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        save(settings)
        val store = FastingStore.getInstance(context)
        val rules = NotificationRules.getInstance(context)
        val before = rules.state.value
        rules.update { it.copy(dailyCap = null) }
        val noon = LocalDateTime.of(2027, 1, 4, 12, 5)
        fun tell(event: Event, at: LocalDateTime) = runBlocking { FastingReminders.tell(context, event, at) }
        try {
            store.start(Answers(), Fasting.Plan(16, 12 * 60))
            store.setRemind(false)
            assertFalse(tell(Event.OPEN, noon))
            store.setRemind(true)
            assertTrue(tell(Event.OPEN, noon))
            assertTrue(tell(Event.CLOSING, noon.withHour(19)))
            assertFalse(tell(Event.CLOSING, noon.withHour(20)))
            store.rest(noon.plusDays(1).withMinute(0))
            assertFalse(tell(Event.CLOSING, noon.withHour(19)))
            save(settings.copy(weightGoalRestricted = true))
            assertFalse(tell(Event.OPEN, noon.plusDays(1)))
        } finally {
            store.stop()
            store.setRemind(false)
            rules.update { before }
        }
    }
}
