package com.closetly.app.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.closetly.app.feature.discover.DiscoverScreen
import com.closetly.app.feature.onboarding.OnboardingScreen
import com.closetly.app.feature.outfits.OutfitBuilderScreen
import com.closetly.app.feature.outfits.OutfitsScreen
import com.closetly.app.feature.profile.ProfileScreen
import com.closetly.app.feature.today.TodayScreen
import com.closetly.app.feature.wardrobe.AddItemScreen
import com.closetly.app.feature.wardrobe.ItemDetailScreen
import com.closetly.app.feature.wardrobe.WardrobeScreen

sealed class Screen(val route: String) {
    object Onboarding : Screen("onboarding")
    object Today : Screen("today")
    object Wardrobe : Screen("wardrobe")
    object Outfits : Screen("outfits?tab={tab}") {
        fun createRoute(tab: Int = 0) = "outfits?tab=$tab"
    }
    object Discover : Screen("discover")
    object Profile : Screen("profile")
    object AddItem : Screen("add_item?editId={editId}") {
        fun createRoute(editId: Long? = null) = if (editId != null) "add_item?editId=$editId" else "add_item"
    }
    object ItemDetail : Screen("item_detail/{itemId}") {
        fun createRoute(itemId: Long) = "item_detail/$itemId"
    }
    object OutfitBuilder : Screen("outfit_builder")
}

data class BottomNavItem(
    val route: String,
    val baseRoute: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

val bottomNavItems = listOf(
    BottomNavItem(Screen.Today.route, "today", "Today", Icons.Filled.CalendarToday, Icons.Outlined.CalendarToday),
    BottomNavItem(Screen.Wardrobe.route, "wardrobe", "Wardrobe", Icons.Filled.Checkroom, Icons.Outlined.Checkroom),
    BottomNavItem(Screen.Outfits.createRoute(0), "outfits", "Outfits", Icons.Filled.Style, Icons.Outlined.Style),
    BottomNavItem(Screen.Discover.route, "discover", "Discover", Icons.Filled.Explore, Icons.Outlined.Explore),
    BottomNavItem(Screen.Profile.route, "profile", "Profile", Icons.Filled.Person, Icons.Outlined.Person)
)

@Composable
fun ClosetlyNavHost(
    isOnboarded: Boolean,
    reducedMotion: Boolean = false
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showBottomBar = bottomNavItems.any { item ->
        currentRoute == item.route || currentRoute?.startsWith(item.baseRoute) == true
    }

    val duration = if (reducedMotion) 0 else 220

    LaunchedEffect(isOnboarded) {
        if (!isOnboarded && currentRoute != null && currentRoute != Screen.Onboarding.route) {
            navController.navigate(Screen.Onboarding.route) {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                ClosetlyBottomNav(
                    items = bottomNavItems,
                    currentRoute = currentRoute,
                    onItemClick = { route ->
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = if (isOnboarded) Screen.Today.route else Screen.Onboarding.route,
            modifier = Modifier.padding(innerPadding),
            enterTransition = {
                fadeIn(animationSpec = tween(duration)) + slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(duration),
                    initialOffset = { it / 12 }
                )
            },
            exitTransition = {
                fadeOut(animationSpec = tween(duration))
            },
            popEnterTransition = {
                fadeIn(animationSpec = tween(duration))
            },
            popExitTransition = {
                fadeOut(animationSpec = tween(duration)) + slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(duration),
                    targetOffset = { it / 12 }
                )
            }
        ) {
            composable(Screen.Onboarding.route) {
                OnboardingScreen(
                    onComplete = {
                        navController.navigate(Screen.Today.route) {
                            popUpTo(Screen.Onboarding.route) { inclusive = true }
                        }
                    }
                )
            }
            composable(Screen.Today.route) {
                TodayScreen(
                    onAddItem = { navController.navigate(Screen.AddItem.createRoute()) },
                    onViewWardrobe = { navController.navigate(Screen.Wardrobe.route) },
                    onOpenOutfitBuilder = { navController.navigate(Screen.OutfitBuilder.route) },
                    onOpenOutfits = { navController.navigate(Screen.Outfits.createRoute(0)) },
                    onOpenProfile = { navController.navigate(Screen.Profile.route) },
                    onItemClick = { itemId -> navController.navigate(Screen.ItemDetail.createRoute(itemId)) }
                )
            }
            composable(Screen.Wardrobe.route) {
                WardrobeScreen(
                    onAddItem = { navController.navigate(Screen.AddItem.createRoute()) },
                    onItemClick = { itemId -> navController.navigate(Screen.ItemDetail.createRoute(itemId)) }
                )
            }
            composable(
                route = Screen.Outfits.route,
                arguments = listOf(navArgument("tab") { type = NavType.IntType; defaultValue = 0 })
            ) { backStackEntry ->
                val tab = backStackEntry.arguments?.getInt("tab") ?: 0
                OutfitsScreen(
                    initialTab = tab,
                    onCreateOutfit = { navController.navigate(Screen.OutfitBuilder.route) }
                )
            }
            composable(Screen.Discover.route) {
                DiscoverScreen(
                    onOpenOutfitIdeas = {
                        navController.navigate(Screen.Outfits.createRoute(1))
                    }
                )
            }
            composable(Screen.Profile.route) {
                ProfileScreen()
            }
            composable(
                route = Screen.AddItem.route,
                arguments = listOf(navArgument("editId") { type = NavType.LongType; defaultValue = -1L })
            ) { backStackEntry ->
                val editIdArg = backStackEntry.arguments?.getLong("editId") ?: -1L
                AddItemScreen(
                    editItemId = editIdArg.takeIf { it > 0L },
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() }
                )
            }
            composable(Screen.ItemDetail.route) { backStackEntry ->
                val itemId = backStackEntry.arguments?.getString("itemId")?.toLongOrNull() ?: 0L
                ItemDetailScreen(
                    itemId = itemId,
                    onBack = { navController.popBackStack() },
                    onEdit = { id -> navController.navigate(Screen.AddItem.createRoute(id)) }
                )
            }
            composable(Screen.OutfitBuilder.route) {
                OutfitBuilderScreen(
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() }
                )
            }
        }
    }
}

@Composable
fun ClosetlyBottomNav(
    items: List<BottomNavItem>,
    currentRoute: String?,
    onItemClick: (String) -> Unit
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 0.dp
    ) {
        items.forEach { item ->
            val selected = currentRoute == item.route || currentRoute?.startsWith(item.baseRoute) == true
            NavigationBarItem(
                selected = selected,
                onClick = { onItemClick(item.route) },
                icon = {
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label
                    )
                },
                label = {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    }
}
