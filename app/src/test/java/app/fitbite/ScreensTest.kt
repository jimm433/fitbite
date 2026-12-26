package app.fitbite

import android.app.Application
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.fitbite.core.data.MascotPreference
import app.fitbite.core.designsystem.theme.BrandStyle
import app.fitbite.core.designsystem.theme.FitBiteTheme
import app.fitbite.core.domain.FriendStatus
import app.fitbite.core.domain.MascotMood
import app.fitbite.core.domain.NextMeal
import app.fitbite.core.domain.PetCare
import app.fitbite.core.domain.PetFriend
import app.fitbite.core.domain.PetGrowth
import app.fitbite.core.domain.DiaryMath
import app.fitbite.core.model.ActivityLevel
import app.fitbite.core.model.DayClock
import app.fitbite.core.model.DiaryEntry
import app.fitbite.core.model.Food
import app.fitbite.core.model.GoalType
import app.fitbite.core.model.Mascot
import app.fitbite.core.model.MealType
import app.fitbite.core.model.NutritionTarget
import app.fitbite.core.model.ProfileSettings
import app.fitbite.core.model.Sex
import app.fitbite.feature.dashboard.DashboardScreen
import app.fitbite.feature.dashboard.DashboardUiState
import app.fitbite.feature.dashboard.PetScreen
import app.fitbite.feature.diary.DiaryScreen
import app.fitbite.feature.diary.DiaryUiState
import app.fitbite.feature.diary.QuickWays
import app.fitbite.feature.friends.FriendsScreen
import app.fitbite.feature.friends.FriendsUiState
import app.fitbite.feature.friends.MyAccount
import app.fitbite.feature.health.HealthState
import app.fitbite.feature.health.HealthToday
import app.fitbite.feature.profile.ProfileScreen
import app.fitbite.feature.profile.ProfileSection
import app.fitbite.feature.profile.ProfileUiState
import app.fitbite.feature.search.RecentFood
import app.fitbite.feature.search.SearchScreen
import app.fitbite.navigation.FitBiteBar
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 主要頁面用範例資料畫一次，確認不會當掉；設了 SCREENS_DIR 時順便輸出截圖，改介面後可以直接看。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "zh-rTW-w384dp-h832dp-xhdpi")
class ScreensTest {

    @Test
    fun today() {
        // 像素夥伴在背景畫，第一次先讓它畫好，第二次才截到完整畫面。
        shoot("today") { DashboardScreen(dashboard, healthState = health) }
        Thread.sleep(3_000)
        shoot("today") { DashboardScreen(dashboard, healthState = health) }
    }

    @Test
    fun todayPlush() = shoot("today-plush") { DashboardScreen(dashboard, healthState = health, pixelPet = false) }

    @Test
    fun todayThemes() = BrandStyle.entries.drop(1).forEach { style ->
        val name = style.name.lowercase()
        shoot("today-$name", style = style) { TodayWithBar() }
        shoot("today-$name-dark", dark = true, style = style) { TodayWithBar() }
        shoot("me-$name", style = style) { Profile(ProfileSection.HUB) }
        shoot("diary-$name", style = style) { DiaryScreen(diary, onPrevious = {}, onNext = {}, onAddFood = {}, onDelete = {}) }
    }

    @Composable
    private fun TodayWithBar() {
        Scaffold(bottomBar = { FitBiteBar("today", friendsBadge = null, onSelect = {}, onRecord = {}) }) { padding ->
            DashboardScreen(dashboard, Modifier.padding(padding), healthState = health, pixelPet = false)
        }
    }

    @Test
    fun meSettings() = shoot("me-settings") { Profile(ProfileSection.SETTINGS) }

    @Test
    fun todayDark() = shoot("today-dark", dark = true) { DashboardScreen(dashboard, healthState = health) }

    @Test
    fun todayEmpty() = shoot("today-empty") {
        Scaffold(bottomBar = { FitBiteBar("today", friendsBadge = "2", onSelect = {}, onRecord = {}) }) { padding ->
            DashboardScreen(DashboardUiState(target, 0, 0, 0, 0, mascotVisible = false, waterGoalMl = 1850), Modifier.padding(padding))
        }
    }

    @Test
    fun diaryDay() = shoot("diary") {
        DiaryScreen(diary, onPrevious = {}, onNext = {}, onAddFood = {}, onDelete = {})
    }

    @Test
    fun diaryDark() = shoot("diary-dark", dark = true) {
        DiaryScreen(diary, onPrevious = {}, onNext = {}, onAddFood = {}, onDelete = {})
    }

    @Test
    fun friends() = shoot("friends") {
        val day = today.toEpochDay()
        Friends(
            FriendsUiState(
                loading = false,
                signedIn = true,
                account = MyAccount("me", "柚子", "ABC123", streak = 12, lastLoggedDay = day),
                friends = listOf(
                    FriendStatus("a", "小安", "CAT", 6, 9, day, day, friendSinceDay = day - 20),
                    FriendStatus("b", "阿哲", "SHIBA", 3, 0, day - 2, null, friendSinceDay = day - 5),
                ),
            ),
        )
    }

    @Test
    fun friendsEmpty() = shoot("friends-empty") {
        Friends(FriendsUiState(loading = false, signedIn = true, account = MyAccount("me", "柚子", "ABC123")))
    }

    @Composable
    private fun Friends(state: FriendsUiState) = FriendsScreen(
        state = state, busy = false, sentVersion = 0, sentToday = { _, _ -> false },
        onAdd = {}, onAccept = {}, onDecline = {}, onCancel = {}, onRemoveFriend = {}, onSend = { _, _ -> },
        onShareCode = {}, onRename = {}, onSignOut = {}, onDeleteCloud = {}, onInboxSeen = {}, onDeleteInbox = {},
        pet = PetFriend.of(Mascot.KAKA, 40, 12, false, setOf(MealType.BREAKFAST), 1_250, 1_850, 17),
    )

    @Test
    fun record() = shoot("record") {
        SearchScreen(query = "", results = emptyList(), onQueryChange = {}, recent = foods.map { RecentFood(it, it.servingG!!) }, meal = MealType.DINNER,
            quickWays = { QuickWays(MealType.DINNER, today, onMessage = {}) })
    }

    @Test
    fun recordResults() = shoot("record-results") {
        SearchScreen(query = "蛋", results = foods, onQueryChange = {}, meal = MealType.DINNER)
    }

    @Test
    fun pet() = shoot("pet") { PetScreen(dashboard, PetCare.needs(setOf(MealType.BREAKFAST, MealType.LUNCH), 1_250, 1_850, 6_240)) }

    @Test
    fun me() = shoot("me") { Profile(ProfileSection.HUB) }

    @Test
    fun meDark() = shoot("me-dark", dark = true) { Profile(ProfileSection.HUB) }

    @Test
    fun meBody() = shoot("me-body") { Profile(ProfileSection.BODY) }

    @Test
    fun meReminders() = shoot("me-reminders") { Profile(ProfileSection.REMINDERS) }

    @Composable
    private fun Profile(section: ProfileSection) = ProfileScreen(
        state = ProfileUiState(settings, target, 29, MascotPreference(), remindersOn = true),
        section = section,
        onBack = {},
        onOpenSection = {},
        onOpenPet = {},
        onEditBody = {},
        onMascotVisibleChange = {},
    )

    private fun shoot(name: String, dark: Boolean = false, style: BrandStyle = BrandStyle.BENTO, content: @Composable () -> Unit) {
        val dir = System.getProperty("screens.dir") ?: "build/screens"
        captureRoboImage("$dir/$name.png") {
            FitBiteTheme(darkTheme = dark, style = style) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, content = content)
            }
        }
    }

    private val today = DayClock.today()
    private val target = NutritionTarget(kcal = 1_850, proteinG = 98, carbG = 210, fatG = 58)
    private val settings = ProfileSettings(Sex.FEMALE, 1997, 162.0, 62.4, ActivityLevel.LIGHT, GoalType.LOSE, false)
    private val health = HealthState.Connected(HealthToday(steps = 6_240, activeKcal = 210, latestWeightKg = 62.4, sleepMinutes = 430))

    private fun entry(id: Long, meal: MealType, name: String, kcal: Double, p: Double, c: Double, f: Double) = DiaryEntry(
        id = id, epochDay = today.toEpochDay(), mealType = meal, foodId = null, name = name, grams = 150.0, kcal = kcal,
        proteinG = p, carbG = c, fatG = f, createdAtMillis = id, sugarG = 3.0, fiberG = 2.0, sodiumMg = 420.0,
    )

    private val entries = listOf(
        entry(1, MealType.BREAKFAST, "蛋餅", 285.0, 11.0, 32.0, 12.0),
        entry(2, MealType.BREAKFAST, "無糖豆漿", 135.0, 13.0, 9.0, 6.0),
        entry(3, MealType.LUNCH, "雞腿便當", 680.0, 34.0, 91.0, 16.0),
    )

    private val dashboard = DashboardUiState(
        target = target,
        consumedKcal = 1_100,
        consumedProteinG = 58,
        consumedCarbG = 132,
        consumedFatG = 34,
        mood = MascotMood.pick(17, 1_100, 1_850),
        streakDays = 12,
        growth = PetGrowth.of(40),
        hour = 17,
        waterMl = 1_250,
        waterGoalMl = 1_850,
        waterStreak = 3,
        entriesByMeal = entries.groupBy { it.mealType },
        nextMeal = NextMeal.Plan(620, 40, emptyList(), light = false, eatOut = listOf(NextMeal.EatOut(foods[0], 520, 24, "碗"))),
    )

    private val diary = DiaryUiState(today, entries, DiaryMath.totals(entries), targetKcal = 1_850)

    private companion object {
        fun food(id: String, name: String, unit: String, g: Double, per100: Double) = Food(
            id, name, "", "", "外食", per100, 8.0, 4.0, 12.0, 1.0, 1.0, 300.0,
            app.fitbite.core.model.FoodSource.COMMON, servingG = g, servingUnit = unit,
        )
        val foods = listOf(
            food("C1", "番茄蛋湯麵", "碗", 550.0, 95.0),
            food("C2", "茶葉蛋", "顆", 55.0, 136.0),
            food("C3", "地瓜", "條", 150.0, 120.0),
            food("C4", "無糖豆漿", "杯", 400.0, 34.0),
        )
    }
}
