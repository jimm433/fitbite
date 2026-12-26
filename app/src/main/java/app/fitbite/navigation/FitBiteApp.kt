package app.fitbite.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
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
import app.fitbite.core.model.MealType
import app.fitbite.feature.dashboard.DashboardRoute
import app.fitbite.feature.dashboard.PetRoute
import app.fitbite.feature.diary.DiaryRoute
import app.fitbite.feature.diary.QuickWays
import app.fitbite.feature.friends.DailyQuestsCard
import app.fitbite.feature.friends.FriendVisitBanner
import app.fitbite.feature.friends.FriendsRoute
import app.fitbite.feature.friends.rememberFriendsBadge
import app.fitbite.feature.health.HealthSyncRoute
import app.fitbite.feature.onboarding.OnboardingRoute
import app.fitbite.feature.planner.PlannerRoute
import app.fitbite.feature.profile.BadgesRoute
import app.fitbite.feature.profile.BodyPhotosRoute
import app.fitbite.feature.profile.CustomFoodsRoute
import app.fitbite.feature.profile.DietRoute
import app.fitbite.feature.profile.NotificationSettingsRoute
import app.fitbite.feature.profile.ProfileRoute
import app.fitbite.feature.profile.ProfileSection
import app.fitbite.feature.profile.RoutineRoute
import app.fitbite.feature.profile.WeightRoute
import app.fitbite.feature.search.SearchRoute
import java.time.LocalDate

/** 「我的」底下編輯身體資料與目標的子頁。 */
private const val EDIT_BODY_ROUTE = "me/edit"
private const val WEIGHT_ROUTE = "me/weight"
private const val HEALTH_SYNC_ROUTE = "me/health"
private const val CUSTOM_FOODS_ROUTE = "me/foods"
private const val BADGES_ROUTE = "me/badges"
private const val DIET_ROUTE = "me/diet"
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
        // 小工具的「搜尋」現在是「記一筆」頁，不是分頁。
        if (requestedTab == "search") {
            openRecord(null, null)
        } else {
            openTab(TopLevelDestination.entries.firstOrNull { it.route == requestedTab } ?: return@LaunchedEffect)
        }
        onTabOpened()
    }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    // 子頁全螢幕，避免底部導航擠壓內容。
    val showBar = currentRoute == null || TopLevelDestination.entries.any { it.route == currentRoute }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBar) FitBiteBar(currentRoute, rememberFriendsBadge(), onSelect = openTab, onRecord = { openRecord(null, null) })
        },
    ) { padding ->
        val back: () -> Unit = { navController.popBackStack() }
        NavHost(
            navController = navController,
            startDestination = TopLevelDestination.TODAY.route,
            // 消耗 Scaffold 已處理的系統列內距，子頁的 navigationBarsPadding 才不會重複。
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            composable(TopLevelDestination.TODAY.route) {
                DashboardRoute(
                    onOpenDiary = { openTab(TopLevelDestination.DIARY) },
                    onAddMeal = { openRecord(it, null) },
                    onRecord = { openRecord(null, null) },
                    onOpenPet = { navController.navigate(PET_ROUTE) },
                    onOpenHealth = { navController.navigate(HEALTH_SYNC_ROUTE) },
                    onOpenPlanner = { navController.navigate(PLANNER_ROUTE) },
                    newsSlot = { FriendVisitBanner(onOpen = { openTab(TopLevelDestination.FRIENDS) }) },
                    bottomSlot = { DailyQuestsCard() },
                )
            }
            composable(TopLevelDestination.DIARY.route) {
                DiaryRoute(onAddFood = { meal, day -> openRecord(meal, day) })
            }
            composable(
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
            composable(PET_ROUTE) { PetRoute(onBack = back) }
            composable(TopLevelDestination.FRIENDS.route) { FriendsRoute() }
            composable(TopLevelDestination.ME.route) {
                ProfileRoute(
                    onOpenSection = { navController.navigate(sectionRoute(it)) },
                    onOpenPet = { navController.navigate(PET_ROUTE) },
                    onOpenPlanner = { navController.navigate(PLANNER_ROUTE) },
                    onOpenBadges = { navController.navigate(BADGES_ROUTE) },
                )
            }
            ProfileSection.entries.filter { it != ProfileSection.HUB }.forEach { section ->
                composable(sectionRoute(section)) {
                    ProfileRoute(
                        section = section,
                        onBack = back,
                        onEditBody = { navController.navigate(EDIT_BODY_ROUTE) },
                        onOpenWeight = { navController.navigate(WEIGHT_ROUTE) },
                        onOpenPhotos = { navController.navigate(PHOTOS_ROUTE) },
                        onOpenHealthSync = { navController.navigate(HEALTH_SYNC_ROUTE) },
                        onOpenDiet = { navController.navigate(DIET_ROUTE) },
                        onOpenCustomFoods = { navController.navigate(CUSTOM_FOODS_ROUTE) },
                        onOpenNotifications = { navController.navigate(NOTIFY_ROUTE) },
                        onOpenRoutine = { navController.navigate(ROUTINE_ROUTE) },
                    )
                }
            }
            composable(NOTIFY_ROUTE) {
                NotificationSettingsRoute(onBack = back)
            }
            composable(PHOTOS_ROUTE) {
                BodyPhotosRoute(onBack = back)
            }
            composable(ROUTINE_ROUTE) {
                RoutineRoute(onBack = back)
            }
            composable(PLANNER_ROUTE) {
                PlannerRoute(onBack = back)
            }
            composable(DIET_ROUTE) {
                DietRoute(onBack = back)
            }
            composable(BADGES_ROUTE) {
                BadgesRoute(onBack = back)
            }
            composable(CUSTOM_FOODS_ROUTE) {
                CustomFoodsRoute(onBack = back)
            }
            composable(HEALTH_SYNC_ROUTE) {
                HealthSyncRoute(onBack = back)
            }
            composable(WEIGHT_ROUTE) {
                WeightRoute(onBack = back)
            }
            composable(EDIT_BODY_ROUTE) {
                OnboardingRoute(
                    isEditing = true,
                    onBack = back,
                    onFinished = back,
                )
            }
        }
    }
}

/** 底部列：四個分頁，中間是「記一筆」。 */
@Composable
internal fun FitBiteBar(
    currentRoute: String?,
    friendsBadge: String?,
    onSelect: (TopLevelDestination) -> Unit,
    onRecord: () -> Unit,
) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
        TopLevelDestination.entries.forEachIndexed { index, destination ->
            if (index == 2) {
                Box(modifier = Modifier.weight(1f).height(80.dp), contentAlignment = Alignment.Center) {
                    FloatingActionButton(
                        onClick = onRecord,
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
                    ) { FitIcon(FitIcons.Plus, modifier = Modifier.size(26.dp), description = "記一筆") }
                }
            }
            val selected = currentRoute == destination.route
            NavigationBarItem(
                selected = selected,
                onClick = { onSelect(destination) },
                icon = {
                    val badge = if (destination == TopLevelDestination.FRIENDS) friendsBadge else null
                    BadgedBox(badge = { if (badge != null) Badge { Text(badge) } }) {
                        FitIcon(if (selected) destination.selectedIcon else destination.icon)
                    }
                },
                label = { Text(destination.label, style = MaterialTheme.typography.labelMedium) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = Color.Transparent,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}
