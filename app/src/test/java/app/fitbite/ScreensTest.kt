package app.fitbite

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.asImageBitmap
import app.fitbite.core.data.OutfitStore
import app.fitbite.core.designsystem.component.EvenGrid
import app.fitbite.core.mascot.dressFrame
import app.fitbite.core.mascot.mascotFrames
import app.fitbite.core.model.MascotAction
import app.fitbite.core.model.Outfit
import app.fitbite.feature.dashboard.Wardrobe
import org.robolectric.RuntimeEnvironment
import app.fitbite.feature.friends.TogetherActions
import app.fitbite.feature.friends.TogetherAction
import app.fitbite.feature.friends.AddFriendCards
import app.fitbite.feature.friends.ChatMessage
import app.fitbite.feature.friends.FriendGroup
import app.fitbite.feature.friends.GroupDetails
import app.fitbite.feature.friends.GroupTalk
import app.fitbite.feature.friends.NewGroup
import app.fitbite.feature.friends.FriendTalk
import app.fitbite.feature.friends.FriendTalkActions
import app.fitbite.feature.friends.FriendTimeline
import app.fitbite.feature.friends.InboxItem
import app.fitbite.feature.friends.SentItem
import app.fitbite.core.domain.FriendInteraction
import app.fitbite.core.domain.FriendActions
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Box
import app.fitbite.core.designsystem.component.rememberBackdrop
import app.fitbite.core.designsystem.component.backdropSource
import app.fitbite.core.designsystem.component.ProvideWindowShape
import app.fitbite.core.designsystem.component.Notice
import app.fitbite.core.designsystem.component.LocalWindowShape
import app.fitbite.core.designsystem.component.LocalBarInset
import app.fitbite.core.model.DietType
import app.fitbite.core.domain.WeekPlanner
import app.fitbite.core.designsystem.component.PrimaryButton
import app.fitbite.core.designsystem.component.SegmentedSelector
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import android.app.Application
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.fitbite.core.data.MascotPreference
import app.fitbite.core.designsystem.theme.BrandStyle
import app.fitbite.core.designsystem.theme.FitBiteTheme
import app.fitbite.core.domain.FriendStatus
import app.fitbite.core.domain.Spark
import app.fitbite.core.data.SparkDays
import androidx.compose.ui.platform.LocalContext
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
import app.fitbite.feature.friends.FriendProfile
import app.fitbite.feature.friends.FriendProfileActions
import app.fitbite.feature.friends.Friendship
import app.fitbite.feature.friends.FriendsScreen
import app.fitbite.feature.friends.FriendsUiState
import app.fitbite.feature.friends.MyAccount
import app.fitbite.feature.friends.MyFriendSettings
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
        WithBar("today") { DashboardScreen(dashboard, healthState = health, pixelPet = false) }
    }

    /** 跟 App 裡一樣，把懸浮導覽列疊在內容上。 */
    @Composable
    private fun WithBar(route: String, badge: String? = null, content: @Composable () -> Unit) {
        val short = LocalWindowShape.current.short
        val backdrop = rememberBackdrop()
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().backdropSource(backdrop).padding(start = if (short) 88.dp else 0.dp)) {
                CompositionLocalProvider(LocalBarInset provides if (short) 0.dp else 84.dp, content = content)
            }
            FitBiteBar(
                route, badge, onSelect = {}, onRecord = {}, backdrop = backdrop, vertical = short,
                modifier = if (short) Modifier.align(Alignment.CenterStart).padding(start = 12.dp)
                else Modifier.align(Alignment.BottomCenter).padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }

    /** 折疊機外螢幕、展開直向、展開橫向，和一般手機橫向。 */
    @Test
    @Config(qualifiers = "zh-rTW-w344dp-h882dp-xhdpi")
    fun foldOuter() = sizes("outer")

    @Test
    @Config(qualifiers = "zh-rTW-w707dp-h823dp-xhdpi")
    fun foldInner() = sizes("inner")

    @Test
    @Config(qualifiers = "zh-rTW-w882dp-h720dp-xhdpi")
    fun foldInnerLandscape() = sizes("inner-land")

    @Test
    @Config(qualifiers = "zh-rTW-w832dp-h384dp-xhdpi")
    fun phoneLandscape() = sizes("land")

    private fun sizes(size: String) {
        BrandStyle.entries.forEach { style ->
            shoot("$size-today-${style.name.lowercase()}", dark = style == BrandStyle.BENTO, style = style) { TodayWithBar() }
        }
        shoot("$size-diary") { WithBar("diary") { DiaryScreen(diary, onPrevious = {}, onNext = {}, onAddFood = {}, onDelete = {}) } }
        shoot("$size-friends") { WithBar("friends") { Friends(waiting) } }
        shoot("$size-friend-list") { WithBar("friends") { Friends(several) } }
        shoot("$size-talk") { Talk() }
        shoot("$size-talk-panel", dark = true) { Talk(panel = true) }
        shoot("$size-together", dark = true) { Together() }
        shoot("$size-me") { WithBar("me") { Profile(ProfileSection.HUB) } }
        shoot("$size-record") { Record(emptyList()) }
    }

    @Composable
    private fun Record(recent: List<RecentFood>) =
        SearchScreen(query = "", results = emptyList(), onQueryChange = {}, recent = recent, meal = MealType.LATE_NIGHT,
            quickWays = { QuickWays(MealType.DINNER, today, onMessage = { _, _ -> }) })

    @Test
    fun recordFirstTime() {
        shoot("record-first", dark = true) { Record(emptyList()) }
        shoot("record-first-large", fontScale = 1.5f) { Record(emptyList()) }
    }

    @Test
    fun notices() = BrandStyle.entries.forEach { style ->
        listOf(false, true).forEach { dark ->
            shoot("notice-${style.name.lowercase()}" + if (dark) "-dark" else "", dark, style) {
                WithBar("friends", badge = "2") {
                    Box(Modifier.fillMaxSize()) {
                        Friends(waiting)
                        Column(
                            Modifier.align(Alignment.BottomCenter).padding(bottom = LocalBarInset.current).padding(20.dp, 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Notice("資料庫裡還沒有這個商品，照包裝上的營養標示填一次就好")
                            Notice("已刪除 蛋餅", "復原")
                            Notice("已提醒 1 位好友記得記錄")
                        }
                    }
                }
            }
        }
    }

    /** 窄螢幕加上系統字體放大：字不能被切掉。 */
    @Test
    @Config(qualifiers = "zh-rTW-w320dp-h900dp-xhdpi")
    fun largeText() {
        shoot("large-today", fontScale = 1.5f) { TodayWithBar() }
        shoot("large-diary", fontScale = 1.5f) { DiaryScreen(diary, onPrevious = {}, onNext = {}, onAddFood = {}, onDelete = {}) }
        shoot("large-me", fontScale = 1.5f) { Profile(ProfileSection.HUB) }
        shoot("large-settings", fontScale = 1.5f) { Profile(ProfileSection.SETTINGS) }
        shoot("large-friends", fontScale = 1.5f) { Friends(waiting) }
        shoot("large-friend-list", fontScale = 1.5f) { Friends(several) }
        shoot("large-friend", fontScale = 1.5f) { FriendProfile(several.friends.first(), today.toEpochDay(), FriendProfileActions(), Modifier.padding(top = 20.dp)) }
        shoot("large-talk", fontScale = 1.5f) { Talk() }
        shoot("large-talk-panel", fontScale = 1.5f) { Talk(panel = true) }
        shoot("large-group-talk", fontScale = 1.5f) { Group() }
        shoot("large-add-friend", fontScale = 1.5f) { AddFriend() }
        shoot("large-together", fontScale = 1.5f) { Together() }
        shoot("narrow-friend-list") { Friends(several) }
        shoot("large-segments", fontScale = 1.5f) { Segments() }
        shoot("narrow-segments") { Segments() }
    }

    @Composable
    private fun Segments() = Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SegmentedSelector(WeekPlanner.Style.entries.map { it to it.labelZh }, WeekPlanner.Style.MIXED, {})
        SegmentedSelector(listOf("七日計畫", "採購清單", "冰箱").map { it to it }, "採購清單", {})
        SegmentedSelector(DietType.entries.map { it to it.labelZh }, DietType.entries.first(), {})
        SegmentedSelector(listOf(7 to "近 7 天", 30 to "30 天", 90 to "90 天"), 30, {})
        PrimaryButton("平日外食、假日自己煮，幫我排接下來七天", {})
    }

    @Test
    fun meSettings() = shoot("me-settings") { Profile(ProfileSection.SETTINGS) }

    @Test
    fun todayDark() = shoot("today-dark", dark = true) { DashboardScreen(dashboard, healthState = health) }

    @Test
    fun todayEmpty() = shoot("today-empty") {
        WithBar("today", badge = "2") {
            DashboardScreen(DashboardUiState(target, 0, 0, 0, 0, mascotVisible = false, waterGoalMl = 1850))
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

    /** 狀態各不相同的幾位好友：剛達成里程碑、累了、好幾天沒記、暫停分享。 */
    private val several get() = today.toEpochDay().let { day ->
        FriendsUiState(
            loading = false,
            signedIn = true,
            account = MyAccount("me", "柚子", "ABC123", streak = 12, lastLoggedDay = day),
            friends = listOf(
                FriendStatus("a", "林廷叡", "KAKA", 6, 7, day, day, friendSinceDay = day - 20, meals = listOf("蛋餅", "雞腿便當"), mealsDay = day),
                FriendStatus("b", "小安", "CAT", 4, 2, day, null, friendSinceDay = day - 40, mood = "TIRED", moodDay = day),
                FriendStatus("c", "阿哲", "SHIBA", 3, 0, day - 2, null, friendSinceDay = day - 5),
                FriendStatus("d", "陳宥蒝", "PENGUIN", 8, 21, day, day, paused = true, friendSinceDay = day - 90),
            ),
            inbox = inbox,
            sent = sent,
            lastMessages = mapOf("a" to messages.last(), group.id to groupMessages.last()),
            groups = listOf(group),
        )
    }

    @Test
    fun friendList() = BrandStyle.entries.forEach { style ->
        listOf(false, true).forEach { dark ->
            shoot("friend-list-${style.name.lowercase()}" + if (dark) "-dark" else "", dark, style) {
                WithBar("friends") { Friends(several) }
            }
        }
    }

    private val now = System.currentTimeMillis()
    private val inbox = listOf(
        InboxItem("i1", "a", "林廷叡", "KAKA", FriendInteraction.RECOMMEND, now - 26 * HOUR, read = true, food = "雞腿便當", foodId = "C1"),
        InboxItem("i2", "a", "林廷叡", "KAKA", FriendInteraction.CHEER, now - 2 * HOUR, read = false),
        InboxItem("i3", "b", "小安", "CAT", FriendInteraction.WATER, now - 5 * HOUR, read = true),
    )
    private val sent = listOf(
        SentItem("a", FriendInteraction.THANKS, now - 25 * HOUR),
        SentItem("c", FriendInteraction.POKE, now - 3 * HOUR),
    )
    private val messages = listOf(
        ChatMessage("m1", true, "那間便當真的好吃", now - 24 * HOUR),
        ChatMessage("m2", false, "對吧！他們的滷蛋一定要加，下次一起去吃，我請你喝豆漿", now - 23 * HOUR),
        ChatMessage("m3", true, "好啊，禮拜六？", now - HOUR),
        ChatMessage("m4", false, "可以！", now - HOUR / 2),
    )

    @Composable
    private fun Talk(panel: Boolean = false, empty: Boolean = false) {
        val friend = several.friends.first()
        FriendTalk(
            friend = friend,
            today = today.toEpochDay(),
            hour = 14,
            items = if (empty) emptyList() else FriendTimeline.of(friend.uid, messages, inbox, sent, now),
            text = "",
            onText = {},
            actions = FriendTalkActions(),
            suggestions = listOf(FriendInteraction.WATER, FriendInteraction.HIGH_FIVE),
            sentToday = { it == FriendInteraction.HUG },
            startWithPanel = panel,
            readAtMillis = now - HOUR / 2,
            spark = if (empty) null else Spark(5, sentToday = !panel, gotToday = true),
        )
    }

    /** 和好友的對話：四個主題、深淺色，互動面板打開和收起來。 */
    @Test
    fun friendTalk() {
        BrandStyle.entries.forEach { style ->
            listOf(false, true).forEach { dark ->
                val name = style.name.lowercase() + if (dark) "-dark" else ""
                shoot("talk-$name", dark, style) { Talk() }
                shoot("talk-panel-$name", dark, style) { Talk(panel = true) }
            }
        }
        shoot("talk-empty") { Talk(empty = true) }
    }

    private val group = FriendGroup("g:1", "吃貨小隊", listOf("me", "a", "b", "z"), mapOf("me" to "柚子", "a" to "林廷叡", "b" to "小安", "z" to "雅婷"))
    private val groupMessages = listOf(
        ChatMessage("n1", true, "禮拜六要不要一起吃火鍋？", now - 5 * HOUR, "me"),
        ChatMessage("n2", false, "好啊！我知道一家湯頭很清爽的", now - 4 * HOUR, "a"),
        ChatMessage("n3", false, "我也要", now - 3 * HOUR, "z"),
        ChatMessage("n4", true, "那就約六點", now - 2 * HOUR, "me"),
        ChatMessage("n5", false, "收到", now - HOUR, "b"),
    )

    @Composable
    private fun Group() = GroupTalk(
        group, several.friends, "me", groupMessages, mapOf("a" to now, "z" to now - 3 * HOUR),
        text = "", onText = {}, onBack = {}, onDetails = {}, onSay = {}, onUnsend = {},
    )

    /** 群組聊天、建立群組、群組設定。 */
    @Test
    fun friendGroups() {
        BrandStyle.entries.forEach { style ->
            listOf(false, true).forEach { dark -> shoot("group-talk-${style.name.lowercase()}" + if (dark) "-dark" else "", dark, style) { Group() } }
        }
        shoot("group-new") { NewGroup(several.friends, false, { _, _ -> }, Modifier.padding(top = 20.dp)) }
        shoot("group-details-dark", dark = true) { GroupDetails(group, several.friends, "me", false, {}, {}, {}, Modifier.padding(top = 20.dp)) }
    }

    @Composable
    private fun AddFriend() = Column(Modifier.padding(20.dp)) { AddFriendCards("ABC123", false, {}, {}, {}, {}) }

    @Test
    fun addFriend() {
        shoot("add-friend") { AddFriend() }
        shoot("add-friend-dark", dark = true) { AddFriend() }
    }

    @Composable
    private fun Together() = TogetherActions(
        null,
        listOf(
            TogetherAction(FriendActions.Action.GREET, "說晚安", listOf("a", "b", "c")) {},
            TogetherAction(FriendActions.Action.POKE, "提醒記錄", listOf("c")) {},
            TogetherAction(FriendActions.Action.WATER, "提醒喝水", listOf("b", "c")) {},
            TogetherAction(FriendActions.Action.CHEER, "幫忙加油", listOf("a", "b")) {},
            TogetherAction(FriendActions.Action.HUG, "抱抱", emptyList()) {},
            TogetherAction(FriendActions.Action.CHALLENGE, "一起挑戰", listOf("a", "b", "c")) {},
        ),
        Modifier.padding(top = 20.dp),
    )

    @Test
    fun friendsEmpty() = shoot("friends-empty") {
        Friends(FriendsUiState(loading = false, signedIn = true, account = MyAccount("me", "柚子", "ABC123")))
    }

    private val waiting = FriendsUiState(
        loading = false,
        signedIn = true,
        account = MyAccount("me", "柚子", "ABC123"),
        incoming = listOf(Friendship("1", "x", "陳宥蒝", accepted = false, incoming = true)),
        outgoing = listOf(Friendship("2", "y", "林廷叡", accepted = false, incoming = false)),
    )

    @Test
    fun friendsInvites() {
        shoot("friends-invites") { Friends(waiting) }
        shoot("friends-invites-dark", dark = true) { Friends(waiting) }
    }

    @Test
    @Config(qualifiers = "zh-rTW-w384dp-h1100dp-xhdpi")
    fun friendProfile() = BrandStyle.entries.forEach { style ->
        listOf(false, true).forEach { dark ->
            shoot("friend-${style.name.lowercase()}" + if (dark) "-dark" else "", dark, style) {
                FriendProfile(
                    FriendStatus("a", "林廷叡", "KAKA", 6, 9, today.toEpochDay(), null, friendSinceDay = today.toEpochDay() - 20, weekGoal = "WATER", weekGoalDay = today.toEpochDay()),
                    today.toEpochDay(),
                    FriendProfileActions(),
                    Modifier.padding(top = 20.dp),
                    news = listOf("今天吃了：蛋餅、雞腿便當", "這 7 天一起記錄 ●●○●●○● 5/7"),
                    duoStreak = 3,
                    pinned = true,
                    spark = Spark(12, sentToday = true, gotToday = true),
                )
            }
        }
    }

    @Test
    fun myFriendSettings() = shoot("my-friend-settings", dark = true) {
        MyFriendSettings(MyAccount("me", "柚子", "ABC123"), {}, {}, {}, {}, {}, {}, {}, Modifier.padding(top = 20.dp))
    }

    @Composable
    private fun Friends(state: FriendsUiState) {
        // 一位今天續上了、一位今天還沒續。
        val context = LocalContext.current
        val day = today.toEpochDay()
        SparkDays.record(context, "a", sent = (day - 11..day).toSet(), got = (day - 11..day).toSet())
        SparkDays.record(context, "b", sent = (day - 4..<day).toSet(), got = (day - 4..day).toSet())
            FriendsScreen(
            state = state, busy = false, sentVersion = 0, sentToday = { _, _ -> false },
            onAdd = {}, onAccept = {}, onDecline = {}, onCancel = {}, onRemoveFriend = {}, onSend = { _, _ -> },
            onShareCode = {}, onRename = {}, onSignOut = {}, onDeleteCloud = {}, onInboxSeen = {}, onDeleteInbox = {},
            pet = PetFriend.of(Mascot.KAKA, 40, 12, false, setOf(MealType.BREAKFAST), 1_250, 1_850, 17),
        )
    }

    @Test
    fun record() = shoot("record") {
        SearchScreen(query = "", results = emptyList(), onQueryChange = {}, meal = MealType.DINNER,
            recent = foods.mapIndexed { i, f -> RecentFood(f, f.servingG!!, lastAt = 10L - i) },
            recentQuick = listOf(entries[0].copy(name = "大杯珍珠奶茶（半糖少冰）", kcal = 520.0, createdAtMillis = 9)),
            favorites = listOf(RecentFood(foods[1], 110.0)),
            quickWays = { QuickWays(MealType.DINNER, today, onMessage = { _, _ -> }) })
    }

    @Test
    fun recordResults() = shoot("record-results") {
        SearchScreen(query = "蛋", results = foods, onQueryChange = {}, meal = MealType.DINNER)
    }

    @Test
    fun pet() = shoot("pet") { PetScreen(dashboard, PetCare.needs(setOf(MealType.BREAKFAST, MealType.LUNCH), 1_250, 1_850, 6_240)) }

    /** 每隻夥伴輪流穿不同的裝扮，也看動作途中有沒有戴歪。 */
    @Test
    @Config(qualifiers = "zh-rTW-w800dp-h800dp-xhdpi")
    fun outfits() {
        val context = RuntimeEnvironment.getApplication()
        listOf(MascotAction.WAVE, MascotAction.MEAL, MascotAction.WALK, MascotAction.SLEEP).forEachIndexed { round, action ->
            shoot("outfits-${action.name.lowercase()}") {
                EvenGrid(maxColumns = 4) {
                    Mascot.entries.forEachIndexed { i, mascot ->
                        val n = i + round * 3
                        val outfit = Outfit(
                            Outfit.Hat.entries[1 + n % 8],
                            Outfit.Scarf.entries[n % 6],
                            Outfit.Prop.entries[n % 5],
                        )
                        val frame = mascotFrames(mascot, action).let { it[it.size / 2].resId }
                        Image(dressFrame(context, frame, outfit).asImageBitmap(), null, Modifier.size(190.dp))
                    }
                }
            }
        }
    }

    @Test
    fun wardrobe() {
        val outfit = Outfit(Outfit.Hat.STRAW, Outfit.Scarf.CORAL, Outfit.Prop.BASKET)
        val page = @Composable { Wardrobe(Mascot.KAKA, outfit, level = 6, hats = setOf(Outfit.Hat.HORNS), onWear = {}, pixelPet = true) }
        // 和首頁一樣，夥伴在背景畫，第二次才截到完整畫面。
        shoot("wardrobe", content = page)
        Thread.sleep(3_000)
        BrandStyle.entries.forEach { style ->
            shoot("wardrobe-${style.name.lowercase()}", style = style, content = page)
            shoot("wardrobe-${style.name.lowercase()}-dark", dark = true, style = style, content = page)
        }
    }

    @Test
    fun todayDressed() {
        val wardrobe = OutfitStore.getInstance(RuntimeEnvironment.getApplication())
        val before = wardrobe.outfit.value
        wardrobe.wear(Outfit(Outfit.Hat.BEANIE, Outfit.Scarf.BLUE, Outfit.Prop.BALLOON))
        repeat(2) {
            shoot("today-dressed") { DashboardScreen(dashboard, healthState = health) }
            shoot("today-dressed-plush") { DashboardScreen(dashboard, healthState = health, pixelPet = false) }
            Thread.sleep(3_000)
        }
        wardrobe.wear(before)
    }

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

    private fun shoot(name: String, dark: Boolean = false, style: BrandStyle = BrandStyle.BENTO, fontScale: Float = 1f, content: @Composable () -> Unit) {
        val dir = System.getProperty("screens.dir") ?: "build/screens"
        captureRoboImage("$dir/$name.png") {
            FitBiteTheme(darkTheme = dark, style = style) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                    ProvideWindowShape {
                        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, content = content)
                    }
                }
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
        const val HOUR = 3_600_000L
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
