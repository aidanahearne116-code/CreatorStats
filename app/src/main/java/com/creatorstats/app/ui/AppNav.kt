package com.creatorstats.app.ui

import android.net.Uri
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.creatorstats.app.ui.screens.ChannelScreen
import com.creatorstats.app.ui.screens.FavouritesScreen
import com.creatorstats.app.ui.screens.HomeScreen
import com.creatorstats.app.ui.screens.SearchScreen
import com.creatorstats.app.ui.screens.SettingsScreen
import com.creatorstats.app.ui.theme.CsColors

private object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val FAVOURITES = "favourites"
    const val SETTINGS = "settings"
    const val CHANNEL = "channel/{channelId}"
    fun channel(id: String) = "channel/${Uri.encode(id)}"
}

private data class TopLevel(val route: String, val label: String, val icon: ImageVector)

private val topLevel = listOf(
    TopLevel(Routes.HOME, "Home", Icons.Filled.Home),
    TopLevel(Routes.SEARCH, "Search", Icons.Filled.Search),
    TopLevel(Routes.FAVOURITES, "Favourites", Icons.Filled.Favorite)
)

@Composable
fun CreatorStatsRoot() {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val destination = backStack?.destination
    val showBar = topLevel.any { t -> destination?.hierarchy?.any { it.route == t.route } == true }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBar) {
                NavigationBar(containerColor = CsColors.Surface) {
                    topLevel.forEach { item ->
                        val selected = destination?.hierarchy?.any { it.route == item.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { nav.navigateTopLevel(item.route) },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = CsColors.Red,
                                selectedTextColor = CsColors.TextPrimary,
                                unselectedIconColor = CsColors.TextMuted,
                                unselectedTextColor = CsColors.TextMuted,
                                indicatorColor = CsColors.CardHigh
                            )
                        )
                    }
                }
            }
        }
    ) { inner ->
        NavHost(
            navController = nav,
            startDestination = Routes.HOME,
            modifier = Modifier.fillMaxSize().padding(inner)
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    onOpenChannel = { nav.navigate(Routes.channel(it)) },
                    onOpenSearch = { nav.navigateTopLevel(Routes.SEARCH) },
                    onOpenSettings = { nav.navigate(Routes.SETTINGS) }
                )
            }
            composable(Routes.SEARCH) {
                SearchScreen(onOpenChannel = { nav.navigate(Routes.channel(it)) })
            }
            composable(Routes.FAVOURITES) {
                FavouritesScreen(
                    onOpenChannel = { nav.navigate(Routes.channel(it)) },
                    onFindChannels = { nav.navigateTopLevel(Routes.SEARCH) }
                )
            }
            composable(
                Routes.CHANNEL,
                arguments = listOf(navArgument("channelId") { type = NavType.StringType })
            ) {
                ChannelScreen(onBack = { nav.popBackStack() })
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(onBack = { nav.popBackStack() })
            }
        }
    }
}

private fun NavHostController.navigateTopLevel(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
