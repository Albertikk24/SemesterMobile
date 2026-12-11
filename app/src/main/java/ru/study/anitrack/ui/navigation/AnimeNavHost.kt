package ru.study.anitrack.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import ru.study.anitrack.ui.screen.details.DetailsScreen
import ru.study.anitrack.ui.screen.favorites.FavoritesScreen
import ru.study.anitrack.ui.screen.search.SearchScreen
import ru.study.anitrack.ui.screen.top.TopScreen

private data class BottomItem(
    val route: Any,
    val label: String,
    val icon: ImageVector
)

private val bottomItems = listOf(
    BottomItem(TopRoute, "Главная", Icons.Default.Home),
    BottomItem(SearchRoute, "Поиск", Icons.Default.Search),
    BottomItem(FavoritesRoute, "Избранное", Icons.Default.Favorite)
)

private val topLevelRoutes: List<Any> = listOf(TopRoute, SearchRoute, FavoritesRoute)

/**
 * Единственный NavHost приложения.
 * Нижняя навигация видна только на корневых вкладках, экран деталей
 * открывается поверх и её скрывает.
 *
 * Переходы анимированы лёгким сдвигом: экран не «прыгает», а въезжает.
 */
@Composable
fun AnimeNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val showBottomBar = topLevelRoutes.any { route ->
        currentDestination?.hierarchy?.any { it.hasRoute(route::class) } == true
    }

    Scaffold(
        modifier = modifier,
        // Фон рисует AppBackground, поэтому Scaffold должен быть прозрачным.
        containerColor = Color.Transparent,
        // Отступы системных баров обрабатывают TopAppBar и NavigationBar.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                BottomBar(
                    currentDestination = currentDestination,
                    navController = navController
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopRoute,
            modifier = Modifier.padding(innerPadding),
            enterTransition = {
                fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 14 }
            },
            exitTransition = { fadeOut(tween(160)) },
            popEnterTransition = { fadeIn(tween(200)) },
            popExitTransition = {
                fadeOut(tween(160)) + slideOutHorizontally(tween(220)) { it / 14 }
            }
        ) {
            composable<TopRoute> {
                TopScreen(onAnimeClick = { id -> navController.navigate(DetailsRoute(id)) })
            }
            composable<SearchRoute> {
                SearchScreen(onAnimeClick = { id -> navController.navigate(DetailsRoute(id)) })
            }
            composable<FavoritesRoute> {
                FavoritesScreen(onAnimeClick = { id -> navController.navigate(DetailsRoute(id)) })
            }
            composable<DetailsRoute> {
                DetailsScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}

@Composable
private fun BottomBar(
    currentDestination: NavDestination?,
    navController: NavHostController
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
        tonalElevation = 0.dp
    ) {
        bottomItems.forEach { item ->
            val selected = currentDestination
                ?.hierarchy
                ?.any { it.hasRoute(item.route::class) } == true
            NavigationBarItem(
                selected = selected,
                onClick = {
                    navController.navigate(item.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(item.icon, contentDescription = item.label) },
                label = { Text(item.label) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}
