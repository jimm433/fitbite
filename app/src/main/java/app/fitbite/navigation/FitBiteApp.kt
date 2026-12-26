package app.fitbite.navigation

import app.fitbite.core.designsystem.component.cardShadow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.fitbite.feature.dashboard.DashboardRoute
import app.fitbite.feature.diary.DiaryRoute
import app.fitbite.feature.friends.DailyQuestsCard
import app.fitbite.feature.friends.FriendVisitBanner
import app.fitbite.feature.friends.HomeQuestionPrompt
import app.fitbite.feature.friends.FriendsRoute
import app.fitbite.feature.onboarding.OnboardingRoute
import app.fitbite.feature.health.HealthSyncRoute
import app.fitbite.feature.planner.PlannerRoute
import app.fitbite.feature.profile.BadgesRoute
import app.fitbite.feature.profile.BodyPhotosRoute
import app.fitbite.feature.profile.RoutineRoute
import app.fitbite.feature.profile.CustomFoodsRoute
import app.fitbite.feature.profile.DietRoute
import app.fitbite.feature.profile.NotificationSettingsRoute
import app.fitbite.feature.profile.ProfileRoute
import app.fitbite.feature.profile.WeightRoute
import app.fitbite.feature.search.SearchRoute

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
private val FULL_SCREEN_ROUTES = setOf(EDIT_BODY_ROUTE, WEIGHT_ROUTE, HEALTH_SYNC_ROUTE, CUSTOM_FOODS_ROUTE, BADGES_ROUTE, DIET_ROUTE, NOTIFY_ROUTE, PLANNER_ROUTE,
    PHOTOS_ROUTE, ROUTINE_ROUTE)

/** 底部導航的主要分頁。 */
enum class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
) {
    TODAY("today", "今天", Icons.Outlined.Home, Icons.Filled.Home),
    DIARY("diary", "記錄", Icons.Outlined.Add, Icons.Filled.Add),
    SEARCH("search", "搜尋", Icons.Outlined.Search, Icons.Filled.Search),
    FRIENDS("friends", "好友", Icons.Outlined.Face, Icons.Filled.Face),
    ME("me", "我的", Icons.Outlined.AccountCircle, Icons.Filled.AccountCircle),
}

@Composable
fun FitBiteApp(requestedTab: String? = null, onTabOpened: () -> Unit = {}) {
    val navController = rememberNavController()
    LaunchedEffect(requestedTab) {
        val target = TopLevelDestination.entries.firstOrNull { it.route == requestedTab } ?: return@LaunchedEffect
        navController.navigate(target.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
        onTabOpened()
    }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            // 編輯子頁全螢幕，避免底部導航擠壓表單。
            if (currentRoute !in FULL_SCREEN_ROUTES) Column {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp,
                modifier = Modifier.cardShadow(androidx.compose.ui.graphics.RectangleShape),
            ) {
                val friendsBadge = app.fitbite.feature.friends.rememberFriendsBadge()
                TopLevelDestination.entries.forEach { destination ->
                    val selected = currentRoute == destination.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            val badge = if (destination == TopLevelDestination.FRIENDS) friendsBadge else null
                            BadgedBox(badge = { if (badge != null) Badge { Text(badge) } }) {
                                Icon(
                                    if (selected) destination.selectedIcon else destination.icon,
                                    contentDescription = null,
                                )
                            }
                        },
                        label = { Text(destination.label, style = MaterialTheme.typography.labelMedium) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelDestination.TODAY.route,
            // 消耗 Scaffold 已處理的系統列內距，子頁的 navigationBarsPadding 才不會重複。
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            composable(TopLevelDestination.TODAY.route) {
                DashboardRoute(
                    onOpenPlanner = { navController.navigate(PLANNER_ROUTE) },
                    topSlot = {
                        val openFriends = {
                            navController.navigate(TopLevelDestination.FRIENDS.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                        FriendVisitBanner(onOpen = openFriends)
                        DailyQuestsCard()
                        HomeQuestionPrompt(onOpen = openFriends)
                    },
                )
            }
            composable(TopLevelDestination.DIARY.route) {
                DiaryRoute(
                    onSearchFood = {
                        navController.navigate(TopLevelDestination.SEARCH.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
            composable(TopLevelDestination.SEARCH.route) { SearchRoute() }
            composable(TopLevelDestination.FRIENDS.route) { FriendsRoute() }
            composable(TopLevelDestination.ME.route) {
                ProfileRoute(
                    onEditBody = { navController.navigate(EDIT_BODY_ROUTE) },
                    onOpenWeight = { navController.navigate(WEIGHT_ROUTE) },
                    onOpenHealthSync = { navController.navigate(HEALTH_SYNC_ROUTE) },
                    onOpenCustomFoods = { navController.navigate(CUSTOM_FOODS_ROUTE) },
                    onOpenBadges = { navController.navigate(BADGES_ROUTE) },
                    onOpenDiet = { navController.navigate(DIET_ROUTE) },
                    onOpenPlanner = { navController.navigate(PLANNER_ROUTE) },
                    onOpenPhotos = { navController.navigate(PHOTOS_ROUTE) },
                    onOpenRoutine = { navController.navigate(ROUTINE_ROUTE) },
                    onOpenNotifications = { navController.navigate(NOTIFY_ROUTE) },
                )
            }
            composable(NOTIFY_ROUTE) {
                NotificationSettingsRoute(onBack = { navController.popBackStack() })
            }
            composable(PHOTOS_ROUTE) {
                BodyPhotosRoute(onBack = { navController.popBackStack() })
            }
            composable(ROUTINE_ROUTE) {
                RoutineRoute(onBack = { navController.popBackStack() })
            }
            composable(PLANNER_ROUTE) {
                PlannerRoute(onBack = { navController.popBackStack() })
            }
            composable(DIET_ROUTE) {
                DietRoute(onBack = { navController.popBackStack() })
            }
            composable(BADGES_ROUTE) {
                BadgesRoute(onBack = { navController.popBackStack() })
            }
            composable(CUSTOM_FOODS_ROUTE) {
                CustomFoodsRoute(onBack = { navController.popBackStack() })
            }
            composable(HEALTH_SYNC_ROUTE) {
                HealthSyncRoute(onBack = { navController.popBackStack() })
            }
            composable(WEIGHT_ROUTE) {
                WeightRoute(onBack = { navController.popBackStack() })
            }
            composable(EDIT_BODY_ROUTE) {
                OnboardingRoute(
                    isEditing = true,
                    onBack = { navController.popBackStack() },
                    onFinished = { navController.popBackStack() },
                )
            }
        }
    }
}
