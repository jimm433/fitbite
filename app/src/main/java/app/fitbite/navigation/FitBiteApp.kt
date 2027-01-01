package app.fitbite.navigation

import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NamedNavArgument
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import app.fitbite.core.designsystem.theme.LocalBrandPalette
import app.fitbite.core.designsystem.component.rememberBackdrop
import app.fitbite.core.designsystem.component.frosted
import app.fitbite.core.designsystem.component.backdropSource
import app.fitbite.core.designsystem.component.TwoColumnWidth
import app.fitbite.core.designsystem.component.SingleColumnWidth
import app.fitbite.core.designsystem.component.ProvideWindowShape
import app.fitbite.core.designsystem.component.LocalWindowShape
import app.fitbite.core.designsystem.component.LocalBarInset
import app.fitbite.core.designsystem.component.centered
import app.fitbite.core.designsystem.component.Backdrop
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.fitbite.core.designsystem.component.FitIcon
import app.fitbite.core.designsystem.component.FitIcons
import app.fitbite.core.model.DayClock
import app.fitbite.core.data.PetEventStore
import app.fitbite.core.domain.Battle
import app.fitbite.core.model.Mascot
import app.fitbite.core.model.MealType
import app.fitbite.feature.dashboard.DashboardRoute
import app.fitbite.feature.dashboard.PetRoute
import app.fitbite.feature.diary.DiaryRoute
import app.fitbite.feature.diary.QuickWays
import app.fitbite.feature.friends.DailyQuestsCard
import app.fitbite.feature.friends.FriendVisitBanner
import app.fitbite.feature.friends.FriendsRoute
import app.fitbite.feature.friends.rememberFriendRivals
import app.fitbite.feature.friends.rememberFriendsBadge
import app.fitbite.feature.health.HealthSyncRoute
import app.fitbite.feature.onboarding.OnboardingRoute
import app.fitbite.feature.planner.PlannerRoute
import app.fitbite.feature.profile.ArenaBackground
import app.fitbite.feature.profile.ArenaRoute
import app.fitbite.feature.profile.BadgesRoute
import app.fitbite.feature.profile.BattleRoute
import app.fitbite.feature.profile.BodyPhotosRoute
import app.fitbite.feature.profile.CustomFoodsRoute
import app.fitbite.feature.profile.DietRoute
import app.fitbite.feature.profile.FastingRoute
import app.fitbite.feature.profile.NotificationSettingsRoute
import app.fitbite.feature.profile.ProfileRoute
import app.fitbite.feature.profile.ProfileSection
import app.fitbite.feature.profile.MailRoute
import app.fitbite.feature.profile.ShopRoute
import app.fitbite.feature.profile.StagesRoute
import app.fitbite.feature.profile.TeamRoute
import app.fitbite.feature.profile.EggRoute
import app.fitbite.feature.profile.RoutineRoute
import app.fitbite.feature.profile.WeightRoute
import app.fitbite.feature.search.CustomFoodSheet
import app.fitbite.feature.search.SearchRoute
import java.time.LocalDate

/** 「我的」底下編輯身體資料與目標的子頁。 */
private const val EDIT_BODY_ROUTE = "me/edit"
private const val WEIGHT_ROUTE = "me/weight"
private const val HEALTH_SYNC_ROUTE = "me/health"
private const val CUSTOM_FOODS_ROUTE = "me/foods"
private const val BADGES_ROUTE = "me/badges"
private const val BATTLE_ROUTE = "battle"
private const val SHOP_ROUTE = "battle/shop"
private const val EGG_ROUTE = "battle/egg?pet={pet}"

private fun eggRoute(pet: Mascot? = null) = "battle/egg" + pet?.let { "?pet=${it.name}" }.orEmpty()
private const val MAIL_ROUTE = "mail"

/** 一場對戰：闖第幾關；有 team 時是三對三的第幾隊，有 name 時是和朋友的夥伴練習，有 event 時是活動的大魔王。 */
private const val ARENA_ROUTE = "battle/arena?stage={stage}&team={team}&name={name}&pet={pet}&level={level}&event={event}"
private const val STAGES_ROUTE = "battle/stages?at={at}"
private const val TEAM_ROUTE = "battle/team?at={at}"
private fun arenaRoute(stage: Int): String = "battle/arena?stage=$stage"
private fun teamArenaRoute(team: Int): String = "battle/arena?team=$team"
private fun arenaRoute(rival: Battle.Rival): String =
    "battle/arena?name=${Uri.encode(rival.name)}&pet=${rival.pet.name}&level=${rival.level}"
private fun eventRoute(id: String): String = "battle/arena?event=${Uri.encode(id)}"
private const val DIET_ROUTE = "me/diet"
private const val FASTING_ROUTE = "me/fasting"
private const val NOTIFY_ROUTE = "me/notify"
private const val PLANNER_ROUTE = "me/planner"
private const val PHOTOS_ROUTE = "me/photos"
private const val ROUTINE_ROUTE = "me/routine"
private const val PET_ROUTE = "pet"

/** 「記一筆」：可以指定餐別與日期，沒指定就是現在這一餐、今天。 */
private const val RECORD_ROUTE = "search?meal={meal}&day={day}"
private fun recordRoute(meal: MealType? = null, day: LocalDate? = null): String =
    "search?meal=${meal?.name.orEmpty()}&day=${day?.toEpochDay() ?: -1L}"

private fun sectionRoute(section: ProfileSection) = "me/section/${section.name}"

/** 底部導航的主要分頁；中間的「＋」是動作，不算分頁。 */
enum class TopLevelDestination(val route: String, val label: String, val icon: Int, val selectedIcon: Int) {
    TODAY("today", "今天", FitIcons.House, FitIcons.HouseFill),
    DIARY("diary", "日記", FitIcons.Notebook, FitIcons.NotebookFill),
    FRIENDS("friends", "好友", FitIcons.Users, FitIcons.UsersFill),
    ME("me", "我的", FitIcons.User, FitIcons.UserFill),
}

@Composable
fun FitBiteApp(requestedTab: String? = null, onTabOpened: () -> Unit = {}) {
    val navController = rememberNavController()
    val openTab: (TopLevelDestination) -> Unit = { target ->
        navController.navigate(target.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    val openRecord: (MealType?, LocalDate?) -> Unit = { meal, day ->
        navController.navigate(recordRoute(meal, day)) { launchSingleTop = true }
    }
    LaunchedEffect(requestedTab) {
        // 「記一筆」和體重是子頁，不是分頁；用餐提醒會帶餐別，例如 "search:LUNCH"。
        val request = requestedTab.orEmpty()
        when (val page = request.substringBefore(':')) {
            "search" -> openRecord(MealType.entries.firstOrNull { it.name == request.substringAfter(':', "") }, null)
            "mail" -> navController.navigate(MAIL_ROUTE) { launchSingleTop = true }
            "fasting" -> navController.navigate(FASTING_ROUTE) { launchSingleTop = true }
            "weight" -> navController.navigate(WEIGHT_ROUTE) { launchSingleTop = true }
            else -> openTab(TopLevelDestination.entries.firstOrNull { it.route == page } ?: return@LaunchedEffect)
        }
        onTabOpened()
    }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    // 子頁全螢幕，避免底部導航擠壓內容。
    val showBar = currentRoute == null || TopLevelDestination.entries.any { it.route == currentRoute }

    ProvideWindowShape {
        val short = LocalWindowShape.current.short
        val density = LocalDensity.current
        val backdrop = rememberBackdrop()
        var barHeight by remember { mutableStateOf(72.dp) }
        val systemBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val barBottom = maxOf(systemBottom, 4.dp) + 8.dp
        val back: () -> Unit = { navController.popBackStack() }
        // 對戰畫面是深色的，上下的系統列後面也要一起變深。
        val behind = if (currentRoute == ARENA_ROUTE || currentRoute == STAGES_ROUTE || currentRoute == TEAM_ROUTE) ArenaBackground else MaterialTheme.colorScheme.background
        Box(modifier = Modifier.fillMaxSize().background(behind)) {
            CompositionLocalProvider(
                LocalBarInset provides if (short) systemBottom else barBottom + barHeight,
                LocalSideInset provides if (short) SideBarWidth else 0.dp,
            ) {
                NavHost(
                    navController = navController,
                    startDestination = TopLevelDestination.TODAY.route,
                    // 內容延伸到導覽列後面；上面和左右的系統列在這裡處理，下面由每一頁自己留。
                    modifier = Modifier
                        .fillMaxSize()
                        .backdropSource(backdrop)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
                ) {
                    tabPage(TopLevelDestination.TODAY.route) {
                        DashboardRoute(
                            onOpenDiary = { openTab(TopLevelDestination.DIARY) },
                            onAddMeal = { openRecord(it, null) },
                            onRecord = { openRecord(null, null) },
                            onOpenPet = { navController.navigate(PET_ROUTE) },
                            onOpenHealth = { navController.navigate(HEALTH_SYNC_ROUTE) },
                            onOpenPlanner = { navController.navigate(PLANNER_ROUTE) },
                            onOpenFasting = { navController.navigate(FASTING_ROUTE) },
                            newsSlot = { FriendVisitBanner(onOpen = { openTab(TopLevelDestination.FRIENDS) }) },
                            onOpenMail = { navController.navigate(MAIL_ROUTE) },
                            bottomSlot = { DailyQuestsCard(onOpenShop = { navController.navigate(SHOP_ROUTE) }) },
                        )
                    }
                    tabPage(TopLevelDestination.DIARY.route) {
                        DiaryRoute(onAddFood = { meal, day -> openRecord(meal, day) })
                    }
                    subPage(
                        RECORD_ROUTE,
                        arguments = listOf(
                            navArgument("meal") { defaultValue = "" },
                            navArgument("day") {
                                type = NavType.LongType
                                defaultValue = -1L
                            },
                        ),
                    ) { entry ->
                        val meal = MealType.entries.firstOrNull { it.name == entry.arguments?.getString("meal") }
                        val epochDay = entry.arguments?.getLong("day") ?: -1L
                        val day = if (epochDay >= 0) LocalDate.ofEpochDay(epochDay) else DayClock.today()
                        SearchRoute(
                            onBack = back,
                            initialMeal = meal,
                            day = day,
                            quickWays = { chosen, onMessage -> QuickWays(meal = chosen, day = day, onMessage = onMessage) },
                        )
                    }
                    subPage(PET_ROUTE) {
                        PetRoute(
                            onBack = back,
                            onOpenBattle = { navController.navigate(BATTLE_ROUTE) },
                            onOpenEgg = { navController.navigate(eggRoute()) },
                        )
                    }
                    tabPage(TopLevelDestination.FRIENDS.route) { FriendsRoute(onOpenPet = { navController.navigate(PET_ROUTE) }) }
                    tabPage(TopLevelDestination.ME.route) {
                        ProfileRoute(
                            onOpenSection = { navController.navigate(sectionRoute(it)) },
                            onOpenPet = { navController.navigate(PET_ROUTE) },
                            onOpenPlanner = { navController.navigate(PLANNER_ROUTE) },
                            onOpenBadges = { navController.navigate(BADGES_ROUTE) },
                            onOpenBattle = { navController.navigate(BATTLE_ROUTE) },
                        )
                    }
                    ProfileSection.entries.filter { it != ProfileSection.HUB }.forEach { section ->
                        subPage(sectionRoute(section)) {
                            ProfileRoute(
                                section = section,
                                onBack = back,
                                onEditBody = { navController.navigate(EDIT_BODY_ROUTE) },
                                onOpenWeight = { navController.navigate(WEIGHT_ROUTE) },
                                onOpenPhotos = { navController.navigate(PHOTOS_ROUTE) },
                                onOpenHealthSync = { navController.navigate(HEALTH_SYNC_ROUTE) },
                                onOpenDiet = { navController.navigate(DIET_ROUTE) },
                                onOpenFasting = { navController.navigate(FASTING_ROUTE) },
                                onOpenCustomFoods = { navController.navigate(CUSTOM_FOODS_ROUTE) },
                                onOpenNotifications = { navController.navigate(NOTIFY_ROUTE) },
                                onOpenRoutine = { navController.navigate(ROUTINE_ROUTE) },
                            )
                        }
                    }
                    subPage(NOTIFY_ROUTE) {
                        NotificationSettingsRoute(onBack = back)
                    }
                    subPage(PHOTOS_ROUTE) {
                        BodyPhotosRoute(onBack = back)
                    }
                    subPage(ROUTINE_ROUTE) {
                        RoutineRoute(onBack = back)
                    }
                    subPage(PLANNER_ROUTE) {
                        PlannerRoute(onBack = back)
                    }
                    subPage(DIET_ROUTE) {
                        DietRoute(onBack = back)
                    }
                    subPage(FASTING_ROUTE) {
                        FastingRoute(onBack = back)
                    }
                    subPage(BADGES_ROUTE, maxWidth = TwoColumnWidth) {
                        BadgesRoute(onBack = back)
                    }
                    subPage(BATTLE_ROUTE) {
                        BattleRoute(
                            rivals = rememberFriendRivals(),
                            onBack = back,
                            onFight = { navController.navigate(arenaRoute(it)) { launchSingleTop = true } },
                            onOpenMap = { navController.navigate("battle/stages") { launchSingleTop = true } },
                            onOpenTeam = { navController.navigate("battle/team") { launchSingleTop = true } },
                            onPractice = { navController.navigate(arenaRoute(it)) { launchSingleTop = true } },
                            onRaid = { navController.navigate(eventRoute(it.id)) { launchSingleTop = true } },
                            onOpenShop = { navController.navigate(SHOP_ROUTE) },
                            onOpenEgg = { navController.navigate(eggRoute()) },
                        )
                    }
                    subPage(
                        ARENA_ROUTE,
                        arguments = listOf(
                            navArgument("stage") {
                                type = NavType.IntType
                                defaultValue = 0
                            },
                            navArgument("team") {
                                type = NavType.IntType
                                defaultValue = 0
                            },
                            navArgument("name") { defaultValue = "" },
                            navArgument("pet") { defaultValue = "" },
                            navArgument("level") {
                                type = NavType.IntType
                                defaultValue = 1
                            },
                            navArgument("event") { defaultValue = "" },
                        ),
                        maxWidth = Dp.Infinity,
                    ) { entry ->
                        val args = entry.arguments
                        val stage = args?.getInt("stage") ?: 0
                        val team = args?.getInt("team") ?: 0
                        val rival = Mascot.entries.firstOrNull { it.name == args?.getString("pet") }
                            ?.let { Battle.Rival(args?.getString("name").orEmpty(), it, args?.getInt("level") ?: 1) }
                        val event = args?.getString("event").orEmpty()
                        // 進場時就記住，打到一半活動清單更新也不會變成別的對手；清單裡已經沒有就回上一頁。
                        val events = PetEventStore.getInstance(LocalContext.current).events
                        val raid = remember { events.value.firstOrNull { it.id == event } }
                        if (event.isNotEmpty() && raid == null) {
                            LaunchedEffect(Unit) { back() }
                            return@subPage
                        }
                        ArenaRoute(
                            stage = stage,
                            team = team,
                            rival = rival,
                            event = raid,
                            onLeave = {
                                if (rival != null || event.isNotEmpty()) back() else navController.navigate(if (team > 0) "battle/team?at=$team" else "battle/stages?at=$stage") { popUpTo(BATTLE_ROUTE) }
                            },
                            onNext = { navController.navigate(if (team > 0) teamArenaRoute(team + 1) else arenaRoute(stage + 1)) { popUpTo(ARENA_ROUTE) { inclusive = true } } },
                        )
                    }
                    subPage(
                        STAGES_ROUTE,
                        arguments = listOf(
                            navArgument("at") {
                                type = NavType.IntType
                                defaultValue = 0
                            },
                        ),
                        maxWidth = Dp.Infinity,
                    ) { entry ->
                        StagesRoute(
                            at = entry.arguments?.getInt("at") ?: 0,
                            onBack = back,
                            onFight = { navController.navigate(arenaRoute(it)) { launchSingleTop = true } },
                        )
                    }
                    subPage(
                        TEAM_ROUTE,
                        arguments = listOf(
                            navArgument("at") {
                                type = NavType.IntType
                                defaultValue = 0
                            },
                        ),
                        maxWidth = Dp.Infinity,
                    ) { entry ->
                        TeamRoute(
                            at = entry.arguments?.getInt("at") ?: 0,
                            onBack = back,
                            onFight = { navController.navigate(teamArenaRoute(it)) { launchSingleTop = true } },
                        )
                    }
                    subPage(SHOP_ROUTE) {
                        ShopRoute(onBack = back, onHatch = { pet -> navController.navigate(eggRoute(pet)) })
                    }
                    subPage(MAIL_ROUTE) {
                        MailRoute(
                            onBack = back,
                            onFight = { event -> navController.navigate(eventRoute(event.id)) { launchSingleTop = true } },
                            onHatch = { pet -> navController.navigate(eggRoute(pet)) { popUpTo(MAIL_ROUTE) { inclusive = true } } },
                        )
                    }
                    subPage(EGG_ROUTE, listOf(navArgument("pet") { defaultValue = "" })) { entry ->
                        EggRoute(entry.arguments?.getString("pet").orEmpty(), onBack = back)
                    }
                    subPage(CUSTOM_FOODS_ROUTE) {
                        CustomFoodsRoute(
                            onBack = back,
                            editor = { food, onDismiss, onSave ->
                                CustomFoodSheet(food.nameZh, onDismiss, onSave = { edited, _ -> onSave(edited) }, editing = food)
                            },
                        )
                    }
                    subPage(HEALTH_SYNC_ROUTE) {
                        HealthSyncRoute(onBack = back)
                    }
                    subPage(WEIGHT_ROUTE) {
                        WeightRoute(onBack = back)
                    }
                    subPage(EDIT_BODY_ROUTE) {
                        OnboardingRoute(
                            isEditing = true,
                            onBack = back,
                            onFinished = back,
                        )
                    }
                }
            }
            AnimatedVisibility(
                visible = showBar,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(if (short) Alignment.CenterStart else Alignment.BottomCenter),
            ) {
                FitBiteBar(
                    currentRoute = currentRoute,
                    friendsBadge = rememberFriendsBadge(),
                    onSelect = openTab,
                    onRecord = { openRecord(null, null) },
                    backdrop = backdrop,
                    vertical = short,
                    modifier = if (short) {
                        Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(start = 12.dp)
                    } else {
                        Modifier
                            .padding(start = 16.dp, end = 16.dp, bottom = barBottom)
                            .onSizeChanged { barHeight = with(density) { it.height.toDp() } }
                    },
                )
            }
        }
    }
}

/** 導覽列直立在左邊時佔的寬度；不是直立時是 0。 */
private val LocalSideInset = compositionLocalOf { 0.dp }
private val SideBarWidth = 88.dp

/** 有懸浮導覽列的分頁：內容可以捲到導覽列後面，鍵盤打開時改成讓出鍵盤的高度。 */
private fun NavGraphBuilder.tabPage(route: String, content: @Composable () -> Unit) {
    composable(route) {
        val density = LocalDensity.current
        val ime = WindowInsets.ime
        val typing by remember(density, ime) { derivedStateOf { ime.getBottom(density) > 0 } }
        CompositionLocalProvider(LocalBarInset provides if (typing) 0.dp else LocalBarInset.current) {
            Box(
                Modifier
                    .fillMaxSize()
                    .imePadding()
                    .consumeWindowInsets(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                    .padding(start = LocalSideInset.current),
            ) { content() }
        }
    }
}

/** 子頁：沒有導覽列；畫面很寬時內容置中。 */
private fun NavGraphBuilder.subPage(
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    maxWidth: Dp = SingleColumnWidth,
    content: @Composable (NavBackStackEntry) -> Unit,
) {
    composable(route, arguments) { entry ->
        CompositionLocalProvider(LocalBarInset provides 0.dp) {
            Box(
                Modifier.windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)).centered(maxWidth),
            ) { content(entry) }
        }
    }
}

/**
 * 懸浮的導覽列：圓角膠囊、離螢幕邊緣留空隙，後面的內容像隔著毛玻璃透出來。
 * 四個分頁，中間是「記一筆」。[vertical] 用在手機橫向，直立在左邊，不佔高度。
 */
@Composable
internal fun FitBiteBar(
    currentRoute: String?,
    friendsBadge: String?,
    onSelect: (TopLevelDestination) -> Unit,
    onRecord: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop = rememberBackdrop(),
    vertical: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(36.dp)
    val glass = modifier
        .shadow(14.dp, shape, ambientColor = Color.Black.copy(alpha = 0.5f), spotColor = Color.Black.copy(alpha = 0.5f))
        .frosted(backdrop, shape, color = colors.surface.copy(alpha = 0.78f), background = colors.background)
        .border(1.dp, LocalBrandPalette.current.rim.copy(alpha = 0.7f), shape)
        // 點到按鈕之間的空隙時，不會誤按到後面的內容。
        .pointerInput(Unit) { detectTapGestures { } }
        .padding(6.dp)
    val record: @Composable () -> Unit = {
        FloatingActionButton(
            onClick = onRecord,
            shape = CircleShape,
            containerColor = colors.primary,
            contentColor = colors.onPrimary,
            elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
            modifier = Modifier.size(52.dp),
        ) { FitIcon(FitIcons.Plus, modifier = Modifier.size(24.dp), description = "記一筆") }
    }
    val tab: @Composable (TopLevelDestination, Modifier) -> Unit = { destination, m ->
        BarItem(
            destination = destination,
            selected = currentRoute == destination.route,
            badge = if (destination == TopLevelDestination.FRIENDS) friendsBadge else null,
            onClick = { onSelect(destination) },
            modifier = m,
        )
    }
    if (vertical) {
        Column(
            modifier = glass.width(64.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TopLevelDestination.entries.forEachIndexed { i, destination ->
                if (i == 2) record()
                tab(destination, Modifier.fillMaxWidth())
            }
        }
    } else {
        Row(
            modifier = glass.widthIn(max = 440.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TopLevelDestination.entries.forEachIndexed { i, destination ->
                if (i == 2) Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { record() }
                tab(destination, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BarItem(destination: TopLevelDestination, selected: Boolean, badge: String?, onClick: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val color = if (selected) colors.primary else colors.onSurfaceVariant
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(if (selected) colors.onSurface.copy(alpha = 0.08f) else Color.Transparent)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        BadgedBox(badge = { if (badge != null) Badge { Text(badge) } }) {
            FitIcon(if (selected) destination.selectedIcon else destination.icon, tint = color)
        }
        Text(destination.label, style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1, softWrap = false)
    }
}
