package {{PACKAGE_NAME}}.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import {{PACKAGE_NAME}}.ui.components.AppTopBar
import {{PACKAGE_NAME}}.ui.components.OfflineBanner
import {{PACKAGE_NAME}}.ui.components.SmartWebView
import {{PACKAGE_NAME}}.ui.screens.AppScreenConfig
import {{PACKAGE_NAME}}.ui.screens.DashboardScreen
import {{PACKAGE_NAME}}.ui.screens.GalleryCardsScreen
import {{PACKAGE_NAME}}.ui.screens.NotesListScreen
import {{PACKAGE_NAME}}.ui.screens.ScreenType
import {{PACKAGE_NAME}}.ui.screens.SettingsScreen
import {{PACKAGE_NAME}}.utils.rememberIsOnline

private const val NAV_STYLE = "{{NAV_STYLE}}"
private val ENABLE_UPDATER: Boolean = "{{ENABLE_UPDATER}}".trim().equals("true", ignoreCase = true)
private val ENABLE_WEBVIEW: Boolean = "{{ENABLE_WEBVIEW}}".trim().equals("true", ignoreCase = true)
private const val APP_URL: String = "{{APP_URL}}"

private fun defaultAppScreens(): List<AppScreenConfig> {
    val homeType = if (ENABLE_WEBVIEW) ScreenType.WEBVIEW else ScreenType.DASHBOARD
    return listOf(
        AppScreenConfig(
            route = "home",
            title = "Home",
            icon = Icons.Rounded.Home,
            type = homeType,
            url = APP_URL
        ),
        AppScreenConfig(
            route = "explore",
            title = "Explore",
            icon = Icons.Rounded.Explore,
            type = ScreenType.GALLERY_CARDS
        ),
        AppScreenConfig(
            route = "settings",
            title = "Settings",
            icon = Icons.Rounded.Settings,
            type = ScreenType.SETTINGS
        )
    )
}

private fun buildAppScreens(): List<AppScreenConfig> {
    val customScreens: List<AppScreenConfig> = listOfNotNull(
        {{CUSTOM_SCREENS_CODE}}
    )
    return if (customScreens.isNotEmpty()) customScreens else defaultAppScreens()
}

@Composable
fun AppNavigation() {
    val isOnline by rememberIsOnline()
    val useBottomBar = NAV_STYLE.trim().equals("BOTTOM_BAR", ignoreCase = true)
    val screens = remember { buildAppScreens() }
    val settingsConfig = remember(screens) {
        screens.firstOrNull { it.type == ScreenType.SETTINGS }
            ?: AppScreenConfig(
                route = "settings",
                title = "Settings",
                icon = Icons.Rounded.Settings,
                type = ScreenType.SETTINGS
            )
    }

    if (useBottomBar) {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = backStackEntry?.destination
        val currentScreen = screens.firstOrNull { screen ->
            currentDestination?.hierarchy?.any { it.route == screen.route } == true
        } ?: screens.first()

        fun navigateToType(type: ScreenType) {
            val target = screens.firstOrNull { it.type == type } ?: return
            navController.navigate(target.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        Scaffold(
            topBar = {
                Column {
                    AppTopBar(
                        title = if (currentScreen.route == screens.first().route) {
                            "{{APP_NAME}}"
                        } else {
                            currentScreen.title
                        }
                    )
                    OfflineBanner(isOnline = isOnline)
                }
            },
            bottomBar = {
                NavigationBar {
                    screens.forEach { screen ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.route == screen.route
                        } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = screen.icon,
                                    contentDescription = screen.title
                                )
                            },
                            label = {
                                Text(
                                    text = screen.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = screens.first().route,
                modifier = Modifier.padding(innerPadding)
            ) {
                screens.forEach { screen ->
                    composable(screen.route) {
                        RenderScreen(
                            screen = screen,
                            onQuickAction = { targetType -> navigateToType(targetType) }
                        )
                    }
                }
            }
        }
    } else {
        val primaryScreen = screens.first()
        var showSettings by remember { mutableStateOf(false) }
        BackHandler(enabled = showSettings) { showSettings = false }

        val activeScreen = if (showSettings) settingsConfig else primaryScreen
        Scaffold(
            topBar = {
                Column {
                    AppTopBar(
                        title = if (showSettings) settingsConfig.title else "{{APP_NAME}}",
                        navigationIcon = {
                            if (showSettings) {
                                IconButton(onClick = { showSettings = false }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Back"
                                    )
                                }
                            }
                        },
                        actions = {
                            if (!showSettings && primaryScreen.type != ScreenType.SETTINGS) {
                                IconButton(onClick = { showSettings = true }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = "Settings"
                                    )
                                }
                            }
                        }
                    )
                    OfflineBanner(isOnline = isOnline)
                }
            }
        ) { innerPadding ->
            RenderScreen(
                screen = activeScreen,
                onQuickAction = { targetType ->
                    if (targetType == ScreenType.SETTINGS) {
                        showSettings = true
                    }
                },
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}

@Composable
private fun RenderScreen(
    screen: AppScreenConfig,
    onQuickAction: (ScreenType) -> Unit,
    modifier: Modifier = Modifier
) {
    when (screen.type) {
        ScreenType.DASHBOARD -> DashboardScreen(
            title = if (screen.route == "home") "{{APP_NAME}}" else screen.title,
            subtitle = screen.subtitle,
            onQuickAction = onQuickAction,
            modifier = modifier
        )

        ScreenType.WEBVIEW -> SmartWebView(
            url = screen.url.ifBlank { APP_URL },
            modifier = modifier
        )

        ScreenType.NOTES_LIST -> NotesListScreen(
            storageKey = screen.storageKey.ifBlank { "default_notes" },
            modifier = modifier
        )

        ScreenType.GALLERY_CARDS -> GalleryCardsScreen(
            modifier = modifier
        )

        ScreenType.SETTINGS -> SettingsScreen(
            enableUpdater = ENABLE_UPDATER,
            modifier = modifier
        )
    }
}

@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    if (ENABLE_WEBVIEW) {
        SmartWebView(url = APP_URL, modifier = modifier)
    } else {
        DashboardScreen(modifier = modifier)
    }
}
