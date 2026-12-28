package app.fitbite

import android.app.Application
import android.content.Context
import android.widget.TextView
import android.view.ViewGroup
import android.view.View
import android.content.res.Configuration
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.compose
import app.fitbite.core.data.AppearanceRepository
import app.fitbite.core.data.GoalWeightRepository
import app.fitbite.core.data.OutfitStore
import app.fitbite.core.data.PantryItem
import app.fitbite.core.data.PetEventStore
import app.fitbite.core.data.PlannerRepository
import app.fitbite.core.data.ProfileRepository
import app.fitbite.core.data.WeightRepository
import app.fitbite.core.designsystem.theme.BrandStyle
import app.fitbite.core.designsystem.theme.FitBiteTheme
import app.fitbite.core.domain.DiaryMath
import app.fitbite.core.domain.HabitReport
import app.fitbite.core.domain.NutritionReport
import app.fitbite.core.domain.PetEvent
import app.fitbite.core.domain.ShoppingList
import app.fitbite.core.domain.Spending
import app.fitbite.core.domain.TopFoods
import app.fitbite.core.domain.WeekPlanner
import app.fitbite.core.domain.WeeklyReport
import app.fitbite.core.model.ActivityLevel
import app.fitbite.core.model.Coat
import app.fitbite.core.model.DayClock
import app.fitbite.core.model.DiaryEntry
import app.fitbite.core.model.DietPrefs
import app.fitbite.core.model.GoalType
import app.fitbite.core.model.MealType
import app.fitbite.core.model.NutritionTarget
import app.fitbite.core.model.Outfit
import app.fitbite.core.model.ProfileSettings
import app.fitbite.core.model.Rarity
import app.fitbite.core.model.Sex
import app.fitbite.feature.diary.DiaryScreen
import app.fitbite.feature.diary.DiaryUiState
import app.fitbite.feature.health.HealthState
import app.fitbite.feature.health.HealthStatusCard
import app.fitbite.feature.health.HealthToday
import app.fitbite.feature.onboarding.OnboardingScreen
import app.fitbite.feature.onboarding.OnboardingUiState
import app.fitbite.feature.planner.PlannerRoute
import app.fitbite.core.data.DiaryRepository
import app.fitbite.core.data.RewardStore
import app.fitbite.core.domain.Rewards
import app.fitbite.core.domain.Battle
import app.fitbite.core.model.Mascot
import app.fitbite.feature.profile.BattleRoute
import app.fitbite.feature.profile.EggScreen
import app.fitbite.feature.profile.MailRoute
import app.fitbite.feature.profile.MailScreen
import app.fitbite.feature.profile.Glow
import app.fitbite.feature.profile.RarityTag
import app.fitbite.feature.profile.ShopRoute
import app.fitbite.feature.profile.ShopScreen
import app.fitbite.feature.friends.DailyQuestsCard
import org.junit.Assert.assertEquals
import app.fitbite.feature.profile.BadgesRoute
import app.fitbite.feature.profile.DietRoute
import app.fitbite.feature.profile.NotificationSettingsRoute
import app.fitbite.feature.profile.RoutineRoute
import app.fitbite.feature.profile.WeightRoute
import app.fitbite.feature.widget.BoardWidget
import app.fitbite.feature.widget.BuddyWidget
import app.fitbite.feature.widget.QuickLogWidget
import app.fitbite.feature.widget.TodayWidget
import app.fitbite.feature.widget.WaterWidget
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 次要頁面與桌面小工具：先寫進真的資料，再把畫面打開，確認資料讀得出來、不會當掉。
 * 設了 SCREENS_DIR 時輸出四個主題、淺色和深色的截圖；平常只跑預設主題。
 *
 * 資料庫是整個程式共用的一份，所以全部放在同一個測試裡。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "zh-rTW-w384dp-h1400dp-xhdpi")
class SecondaryScreensTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var dark by mutableStateOf(false)
    private var style by mutableStateOf(BrandStyle.BENTO)
    private var turn by mutableStateOf(0)
    private var page by mutableStateOf<@Composable () -> Unit>({})

    private val dir = System.getProperty("screens.dir")
    private val today = DayClock.today().toEpochDay()
    private val target = NutritionTarget(kcal = 1_850, proteinG = 98, carbG = 210, fatG = 58)

    @Test
    fun secondaryPagesAndWidgets() {
        seed()
        rule.setContent {
            FitBiteTheme(darkTheme = dark, style = style) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { key(turn) { page() } }
            }
        }
        for (s in if (dir == null) listOf(BrandStyle.BENTO) else BrandStyle.entries) {
            for (d in listOf(false, true)) {
                style = s
                dark = d
                val suffix = s.name.lowercase() + if (d) "-dark" else ""
                shoot("report-$suffix", waitFor = "每天", tap = "報表", then = "飲食花費") { Diary() }
                shoot("plan-$suffix", waitFor = "重新排") { PlannerRoute(onBack = {}) }
                shoot("shopping-$suffix", waitFor = "重新排", tap = "採購清單", then = "雞蛋") { PlannerRoute(onBack = {}) }
                shoot("pantry-$suffix", waitFor = "重新排", tap = "冰箱", then = "豆腐") { PlannerRoute(onBack = {}) }
                shoot("weight-$suffix", waitFor = "體重歷史") { WeightRoute(onBack = {}) }
                shoot("badges-$suffix", waitFor = "第一口") { BadgesRoute(onBack = {}) }
                shoot("battle-$suffix", waitFor = "開始對戰") {
                    BattleRoute(listOf(Battle.Rival("小安", Mascot.PANDA, 4)), onBack = {}, onFight = {}, onOpenMap = {}, onOpenTeam = {}, onPractice = {}, onRaid = {}, onOpenShop = {}, onOpenEgg = {})
                }
                shoot("shop-$suffix", waitFor = "辣椒醬") { ShopRoute(onBack = {}) }
                shoot("shop-egg-$suffix", waitFor = "還有 1 顆蛋沒孵") {
                    ShopScreen(Rewards.State(today, pastDays = 9, eggs = setOf(Mascot.MOCHI)), today, pool = setOf(Mascot.CAT, Mascot.BEAR))
                }
                shoot("mail-$suffix", waitFor = "現在孵化") { MailRoute(onBack = {}, onFight = {}, onHatch = {}) }
                shoot("mail-event-$suffix", waitFor = "領取蛋") {
                    val event = PetEvent("test", Mascot.MOCHI, "麻薯週", "這兩週做滿 10 件小任務，就送你一顆寵物蛋。", today - 3, today + 10, 10)
                    val some = Rewards.State(today - 9, earned = mapOf(today to setOf("water", "breakfast")))
                    Column {
                        MailScreen(some.copy(claimed = setOf("mochi_egg")), listOf(event, event.copy(id = "b", title = "上次的麻薯週", tasks = 2), event.copy(id = "c", kind = PetEvent.Kind.BOSS, pet = Mascot.BEAR, hat = Outfit.Hat.HORNS, title = "熊熊大魔王來了", text = "這週熊熊特別有力氣，來挑戰看看。"), event.copy(id = "d", kind = PetEvent.Kind.DOUBLE, pet = Mascot.KAKA, title = "雙倍週末", text = "這個週末，小任務的點數都是兩倍。", end = today + 1)), today)
                    }
                }
                shoot("egg-$suffix", waitFor = "拍拍蛋") { EggScreen(hatched = false) }
                shoot("egg-done-$suffix", waitFor = "是糯糯！") { EggScreen(hatched = true) }
                shoot("glow-$suffix", waitFor = "傳說") { Glows() }
                shoot("quests-$suffix", waitFor = "475 點", tap = "今天的小任務 2 / 3", then = "記錄早餐") {
                    Column(Modifier.padding(20.dp)) { DailyQuestsCard() }
                }
                shoot("diet-$suffix", waitFor = "飲食型態") { DietRoute(onBack = {}) }
                shoot("notify-$suffix", waitFor = "安靜時段") { NotificationSettingsRoute(onBack = {}) }
                shoot("routine-$suffix", waitFor = "旅行模式") { RoutineRoute(onBack = {}) }
                shoot("health-$suffix", waitFor = "已連接") { Health() }
                val widgets = widgets(s, d)
                shoot("widgets-$suffix", waitFor = null) { Widgets(widgets) }
            }
        }
    }

    /** 引導頁有會一直動的夥伴，不能等畫面靜止，直接畫第一格。 */
    @Test
    fun onboarding() {
        for (s in if (dir == null) listOf(BrandStyle.BENTO) else BrandStyle.entries) {
            for (d in listOf(false, true)) {
                val name = "onboarding-${s.name.lowercase()}" + if (d) "-dark" else ""
                captureRoboImage("${dir ?: "build/screens"}/$name.png") {
                    FitBiteTheme(darkTheme = d, style = s) {
                        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                            OnboardingScreen(
                                OnboardingUiState(birthYear = "1997", heightCm = "162", weightKg = "62.4"),
                                onChange = {},
                                onSave = {},
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun onboardingHints() {
        val base = OnboardingUiState(heightCm = "162", weightKg = "45")
        listOf("roc" to base.copy(birthYear = "85"), "light" to base.copy(birthYear = "1996")).forEach { (name, state) ->
            captureRoboImage("${dir ?: "build/screens"}/onboarding-$name.png") {
                FitBiteTheme(darkTheme = false) {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        OnboardingScreen(state, onChange = {}, onSave = {})
                    }
                }
            }
        }
    }

    private fun shoot(
        name: String,
        waitFor: String?,
        tap: String? = null,
        then: String? = null,
        substring: Boolean = false,
        content: @Composable () -> Unit,
    ) {
        page = content
        turn++
        if (waitFor != null) await(waitFor, substring)
        if (tap != null) {
            // 資料是一筆一筆讀進來的，要按的字可能比 waitFor 晚出現。
            await(tap, substring = false)
            rule.onNodeWithText(tap).performClick()
        }
        if (then != null) await(then, substring = false)
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("${dir ?: "build/screens"}/$name.png")
    }

    private fun await(text: String, substring: Boolean) =
        rule.waitUntil("等不到「$text」", 10_000) {
            rule.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()
        }

    /** 在背景做，同時讓主執行緒繼續跑；直接在主執行緒等會互相卡住。 */
    private fun <T> background(what: String, block: suspend () -> T): T {
        val job = CoroutineScope(Dispatchers.Default).async { runCatching { block() } }
        rule.waitUntil("$what 太久", 30_000) { job.isCompleted }
        return runBlocking { job.await() }.getOrThrow()
    }

    private fun seed() {
        val context = rule.activity.applicationContext
        background("寫入範例資料") {
            ProfileRepository.getInstance(context)
                .save(ProfileSettings(Sex.FEMALE, 1997, 162.0, 62.4, ActivityLevel.LIGHT, GoalType.LOSE, false))
            val weights = WeightRepository.getInstance(context)
            listOf(28 to 64.1, 21 to 63.6, 14 to 63.4, 7 to 62.7, 0 to 62.4).forEach { (ago, kg) -> weights.record(today - ago, kg) }
            GoalWeightRepository.getInstance(context).set(goalKg = 58.0, startKg = 64.1)
            val diary = DiaryRepository.getInstance(context)
            listOf(MealType.BREAKFAST to "蛋餅", MealType.LUNCH to "雞腿便當").forEach { (meal, name) ->
                diary.add(
                    DiaryEntry(
                        id = 0, epochDay = today, mealType = meal, foodId = null, name = name, grams = 300.0,
                        kcal = 500.0, proteinG = 20.0, carbG = 60.0, fatG = 15.0, createdAtMillis = 0,
                    ),
                )
            }
            OutfitStore.getInstance(context).wear(Outfit(coats = setOf(Coat.MILKTEA)))
            val rewards = RewardStore.getInstance(context)
            rewards.update {
                Rewards.State(today, pastDays = 20).buy(Battle.Item.ORANGE).buy(Battle.Item.TEA).buy(Battle.Gear.CLIP)
                    .clearStage(1, listOf(true, false, true)).claim(Rewards.Mail.MOCHI_EGG).copy(fighter = Mascot.SHIBA, coats = setOf(Coat.SNOW, Coat.MILKTEA), doubled = setOf(today), hats = setOf(Outfit.Hat.HORNS))
            }
            // 0.1.957 以前存的樣子也讀得出來。
            fun old(hatched: Boolean) = RewardStore.decode("""{"start":1,"past":0,"earned":{},"claimed":["mochi_egg"],"hatched":$hatched}""")
            assertEquals(setOf(Mascot.MOCHI) to emptySet<Mascot>(), old(false).let { it.eggs to it.hatched })
            assertEquals(emptySet<Mascot>() to setOf(Mascot.MOCHI), old(true).let { it.eggs to it.hatched })
            assertEquals(
                listOf("a", "d", "e"),
                PetEventStore.parse(
                    """{"events":[{"id":"a","pet":"MOCHI","title":"t","text":"x","start":"2027-01-04","days":14,"tasks":10},{"id":"b","pet":"NOPE","title":"t","text":"x","start":"2027-01-04","days":14,"tasks":10},{"id":"c"},{"id":"d","kind":"BOSS","pet":"BEAR","title":"t","text":"x","start":"2027-01-04","days":7},{"id":"e","kind":"DOUBLE","pet":"KAKA","title":"t","text":"x","start":"2027-01-09","days":2},{"id":"f","kind":"LATER","pet":"KAKA","title":"t","text":"x","start":"2027-01-09","days":2}]}""",
                )?.map { it.id },
            )
            assertEquals(null, PetEventStore.parse("<html>"))
            assertEquals(rewards.state.value, RewardStore.decode(RewardStore.encode(rewards.state.value)))
            val planner = PlannerRepository.getInstance(context)
            planner.replacePlan(today, today + 6, WeekPlanner.plan(today, 1_850, WeekPlanner.Style.COOK, emptyList(), DietPrefs(), 7, 7))
            planner.addShopping(listOf(ShoppingList.Line("雞蛋", "1 盒"), ShoppingList.Line("菠菜", "1 把"), ShoppingList.Line("鮭魚切片", "2 片")))
            planner.savePantry(PantryItem(0, "豆腐", "1 盒", today + 2))
            planner.savePantry(PantryItem(0, "番茄", "3 顆", null))
            planner.savePantry(PantryItem(0, "雞胸肉", "300 g", today + 6))
        }
    }

    @Composable
    private fun Diary() {
        fun entry(ago: Int, meal: MealType, name: String, kcal: Double, price: Int) = DiaryEntry(
            id = ago * 10L + meal.ordinal, epochDay = today - ago, mealType = meal, foodId = null, name = name, grams = 300.0,
            kcal = kcal, proteinG = kcal / 22, carbG = kcal / 8, fatG = kcal / 32, createdAtMillis = 0, price = price,
        )
        val all = (0..6).filter { it != 4 }.flatMap {
            listOf(
                entry(it, MealType.BREAKFAST, "蛋餅", 380.0, 45),
                entry(it, MealType.LUNCH, "雞腿便當", 620.0 + it * 25, 110),
                entry(it, MealType.DINNER, "番茄蛋湯麵", 560.0 + it * 70, 90),
            )
        }
        val byDay = all.groupBy { it.epochDay }.mapValues { (_, list) -> list.sumOf { it.kcal } }
        val now = all.filter { it.epochDay == today }
        DiaryScreen(
            DiaryUiState(DayClock.today(), now, DiaryMath.totals(now), target.kcal, WeeklyReport.summarize(byDay, today, target.kcal)),
            onPrevious = {}, onNext = {}, onAddFood = {}, onDelete = {},
            topFoods = TopFoods.of(all, today - 6, today),
            nutrition = NutritionReport.of(all, today - 6, today, target),
            habits = HabitReport.of(mapOf(today to 1_250, today - 1 to 1_900), 1_850, mapOf(today to 6_240L, today - 1 to 8_100L)),
            spending = Spending.of(all, today - 6, today, 300),
            dailyBudget = 300,
        )
    }

    @Composable
    private fun Glows() = Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Rarity.entries.forEach {
            RarityTag(it)
            Glow(it, on = true, Modifier.size(180.dp))
        }
    }

    @Composable
    private fun Health() = Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        val data = HealthToday(
            steps = 6_240, activeKcal = 210, latestWeightKg = 62.4, latestWeightDay = today - 1, sleepMinutes = 430,
            exerciseMinutes = 35, distanceKm = 4.2, averageBpm = 72, canGrantMore = true,
        )
        HealthStatusCard(HealthState.Connected(data), lastReadMillis = null, emptyList(), onInstall = {}, onGrant = {}, onSaveWeight = { _, _ -> })
        HealthStatusCard(HealthState.NeedsPermission, lastReadMillis = null, emptyList(), onInstall = {}, onGrant = {}, onSaveWeight = { _, _ -> }, stillMissing = true)
        HealthStatusCard(HealthState.Failed, lastReadMillis = null, emptyList(), onInstall = {}, onGrant = {}, onSaveWeight = { _, _ -> })
    }

    private class Drawn(val size: DpSize, val views: android.widget.RemoteViews)

    /** 真的把小工具畫出來：顏色從存好的主題讀，跟手機上一樣。 */
    private fun widgets(style: BrandStyle, dark: Boolean): Pair<Context, List<Drawn>> {
        val context = rule.activity
        val drawn = background("畫小工具") { drawWidgets(context, style, dark) }
        // Glance 每一層最多放 10 個，多的會悄悄不見；確認總覽小工具最下面的按鈕真的在。
        val board = texts(drawn.second[2].views.apply(drawn.first, FrameLayout(drawn.first)))
        listOf("搜尋食物", "今天紀錄", "+1 杯水").forEach { assertTrue("總覽小工具少了「$it」：$board", it in board) }
        return drawn
    }

    private fun texts(view: View): List<String> = when (view) {
        is TextView -> listOf(view.text.toString())
        is ViewGroup -> (0 until view.childCount).flatMap { texts(view.getChildAt(it)) }
        else -> emptyList()
    }

    private suspend fun drawWidgets(context: Context, style: BrandStyle, dark: Boolean): Pair<Context, List<Drawn>> {
        AppearanceRepository.getInstance(context).setBrandStyle(style.name)
        val list: List<Pair<GlanceAppWidget, DpSize>> = listOf(
            TodayWidget() to DpSize(340.dp, 200.dp),
            QuickLogWidget() to DpSize(340.dp, 72.dp),
            BoardWidget() to DpSize(340.dp, 400.dp),
            WaterWidget() to DpSize(160.dp, 130.dp),
            BuddyWidget() to DpSize(160.dp, 160.dp),
        )
        val config = Configuration(context.resources.configuration)
        config.uiMode = (config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
            if (dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        return context.createConfigurationContext(config) to list.map { (widget, size) -> Drawn(size, widget.compose(context, size = size)) }
    }

    @Composable
    private fun Widgets(drawn: Pair<Context, List<Drawn>>) {
        val (context, list) = drawn
        Surface(color = MaterialTheme.colorScheme.outline, modifier = Modifier.fillMaxSize()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                list.dropLast(2).forEach { One(context, it) }
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { list.takeLast(2).forEach { One(context, it) } }
            }
        }
    }

    @Composable
    private fun One(context: Context, drawn: Drawn) = AndroidView(
        factory = { FrameLayout(context).apply { addView(drawn.views.apply(context, this)) } },
        modifier = Modifier.size(drawn.size),
    )
}
