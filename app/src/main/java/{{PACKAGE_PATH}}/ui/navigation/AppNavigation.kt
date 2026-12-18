package {{PACKAGE_NAME}}.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import {{PACKAGE_NAME}}.BuildConfig
import {{PACKAGE_NAME}}.ui.components.AppTopBar
import {{PACKAGE_NAME}}.ui.components.OfflineBanner
import {{PACKAGE_NAME}}.utils.rememberIsOnline

private const val NAV_STYLE = "{{NAV_STYLE}}"

private sealed class NavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    data object Home : NavTab("home", "Home", Icons.Rounded.Home)
    data object Explore : NavTab("explore", "Explore", Icons.Rounded.Explore)
    data object Settings : NavTab("settings", "Settings", Icons.Rounded.Settings)
}

@Composable
fun AppNavigation() {
    val isOnline by rememberIsOnline()
    val useBottomBar = NAV_STYLE.trim().equals("BOTTOM_BAR", ignoreCase = true)

    if (useBottomBar) {
        val navController = rememberNavController()
        val tabs = listOf(NavTab.Home, NavTab.Explore, NavTab.Settings)
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = backStackEntry?.destination
        val currentTab = tabs.firstOrNull { tab ->
            currentDestination?.hierarchy?.any { it.route == tab.route } == true
        } ?: NavTab.Home

        Scaffold(
            topBar = {
                Column {
                    AppTopBar(
                        title = if (currentTab == NavTab.Home) "{{APP_NAME}}" else currentTab.label
                    )
                    OfflineBanner(isOnline = isOnline)
                }
            },
            bottomBar = {
                NavigationBar {
                    tabs.forEach { tab ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.route == tab.route
                        } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(text = tab.label) }
                        )
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = NavTab.Home.route,
                modifier = Modifier.padding(innerPadding)
            ) {
                composable(NavTab.Home.route) {
                    HomeScreen()
                }
                composable(NavTab.Explore.route) {
                    ExploreScreen()
                }
                composable(NavTab.Settings.route) {
                    SettingsScreen()
                }
            }
        }
    } else {
        Scaffold(
            topBar = {
                Column {
                    AppTopBar(title = "{{APP_NAME}}")
                    OfflineBanner(isOnline = isOnline)
                }
            }
        ) { innerPadding ->
            HomeScreen(modifier = Modifier.padding(innerPadding))
        }
    }
}

@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "{{APP_NAME}}",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
fun ExploreScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Explore",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "v${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}
