package {{PACKAGE_NAME}}.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingCart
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
import {{PACKAGE_NAME}}.ui.modes.AudioPlayerMode
import {{PACKAGE_NAME}}.ui.modes.CalculatorSuiteMode
import {{PACKAGE_NAME}}.ui.modes.CatalogStoreMode
import {{PACKAGE_NAME}}.ui.modes.DashboardMode
import {{PACKAGE_NAME}}.ui.modes.DocumentScannerMode
import {{PACKAGE_NAME}}.ui.modes.EventCountdownMode
import {{PACKAGE_NAME}}.ui.modes.ExpenseTrackerMode
import {{PACKAGE_NAME}}.ui.modes.FlashcardsMode
import {{PACKAGE_NAME}}.ui.modes.GalleryMode
import {{PACKAGE_NAME}}.ui.modes.HabitFitnessMode
import {{PACKAGE_NAME}}.ui.modes.IslamicToolkitMode
import {{PACKAGE_NAME}}.ui.modes.NewsBlogMode
import {{PACKAGE_NAME}}.ui.modes.PasswordVaultMode
import {{PACKAGE_NAME}}.ui.modes.PdfReaderMode
import {{PACKAGE_NAME}}.ui.modes.QrToolsMode
import {{PACKAGE_NAME}}.ui.modes.QuizMode
import {{PACKAGE_NAME}}.ui.modes.QuotesMode
import {{PACKAGE_NAME}}.ui.modes.RecipeBookMode
import {{PACKAGE_NAME}}.ui.modes.VideoPlayerMode
import {{PACKAGE_NAME}}.ui.modes.WebViewMode
import {{PACKAGE_NAME}}.ui.screens.AppScreenConfig
import {{PACKAGE_NAME}}.ui.screens.DashboardScreen
import {{PACKAGE_NAME}}.ui.screens.GalleryCardsScreen
import {{PACKAGE_NAME}}.ui.screens.NotesListScreen
import {{PACKAGE_NAME}}.ui.screens.ScreenType
import {{PACKAGE_NAME}}.ui.screens.SettingsScreen
import {{PACKAGE_NAME}}.utils.AppFeatureConfig
import {{PACKAGE_NAME}}.utils.rememberIsOnline

private const val NAV_STYLE = "{{NAV_STYLE}}"
private const val RAW_APP_MODE = "{{APP_MODE}}"
private const val APP_DATA_URL = "{{APP_DATA_URL}}"
private const val WHATSAPP_NUMBER = "{{WHATSAPP_NUMBER}}"
private val ENABLE_UPDATER: Boolean = "{{ENABLE_UPDATER}}".trim().equals("true", ignoreCase = true)
private val ENABLE_WEBVIEW: Boolean = "{{ENABLE_WEBVIEW}}".trim().equals("true", ignoreCase = true)
private const val APP_URL: String = "{{APP_URL}}"

private val SUPPORTED_MODES = setOf(
    "WEBVIEW",
    "QUOTES",
    "QUIZ",
    "GALLERY",
    "PDF_READER",
    "VIDEO_PLAYER",
    "AUDIO_PLAYER",
    "DOCUMENT_SCANNER",
    "EXPENSE_TRACKER",
    "QR_SCANNER",
    "CALCULATOR_SUITE",
    "PASSWORD_VAULT",
    "NEWS_BLOG",
    "FLASHCARDS_STUDY",
    "ISLAMIC_TOOLKIT",
    "RECIPE_BOOK",
    "HABIT_FITNESS",
    "EVENT_COUNTDOWN",
    "CATALOG_STORE",
    "DASHBOARD"
)

private fun resolvedAppMode(): String {
    val cleaned = RAW_APP_MODE.trim().uppercase()
    return when {
        cleaned in SUPPORTED_MODES -> cleaned
        ENABLE_WEBVIEW -> "WEBVIEW"
        else -> "DASHBOARD"
    }
}

private fun defaultAppScreens(appMode: String): List<AppScreenConfig> {
    val extraTab = when (appMode) {
        "QUOTES", "GALLERY" -> AppScreenConfig(
            route = "extra",
            title = AppFeatureConfig.resolveExtraTabLabel("Favorites"),
            icon = Icons.Rounded.Favorite,
            type = ScreenType.GALLERY_CARDS
        )
        "QUIZ" -> AppScreenConfig(
            route = "extra",
            title = AppFeatureConfig.resolveExtraTabLabel("Stats"),
            icon = Icons.Rounded.EmojiEvents,
            type = ScreenType.GALLERY_CARDS
        )
        "EXPENSE_TRACKER", "QR_SCANNER" -> AppScreenConfig(
            route = "extra",
            title = AppFeatureConfig.resolveExtraTabLabel("History"),
            icon = Icons.Rounded.History,
            type = ScreenType.NOTES_LIST
        )
        "NEWS_BLOG" -> AppScreenConfig(
            route = "extra",
            title = AppFeatureConfig.resolveExtraTabLabel("Bookmarks"),
            icon = Icons.Rounded.Bookmark,
            type = ScreenType.GALLERY_CARDS
        )
        "CATALOG_STORE" -> AppScreenConfig(
            route = "extra",
            title = AppFeatureConfig.resolveExtraTabLabel("Cart"),
            icon = Icons.Rounded.ShoppingCart,
            type = ScreenType.GALLERY_CARDS
        )
        else -> AppScreenConfig(
            route = "extra",
            title = AppFeatureConfig.resolveExtraTabLabel("Notes"),
            icon = Icons.Rounded.Checklist,
            type = ScreenType.NOTES_LIST
        )
    }

    val homeType = when (appMode) {
        "WEBVIEW" -> ScreenType.WEBVIEW
        "GALLERY" -> ScreenType.GALLERY_CARDS
        else -> ScreenType.DASHBOARD
    }

    return listOf(
        AppScreenConfig(
            route = "home",
            title = AppFeatureConfig.CUSTOM_HOME_TAB,
            icon = Icons.Rounded.Home,
            type = homeType,
            url = APP_URL
        ),
        extraTab,
        AppScreenConfig(
            route = "settings",
            title = AppFeatureConfig.CUSTOM_SETTINGS_TAB,
            icon = Icons.Rounded.Settings,
            type = ScreenType.SETTINGS
        )
    )
}

private data class ResolvedScreens(
    val screens: List<AppScreenConfig>,
    val isCustom: Boolean
)

private fun buildAppScreens(appMode: String): ResolvedScreens {
    val customScreens: List<AppScreenConfig> = listOfNotNull(
        {{CUSTOM_SCREENS_CODE}}
    )
    return if (customScreens.isNotEmpty()) {
        ResolvedScreens(screens = customScreens, isCustom = true)
    } else {
        ResolvedScreens(screens = defaultAppScreens(appMode), isCustom = false)
    }
}

@Composable
fun AppNavigation() {
    val isOnline by rememberIsOnline()
    val appMode = remember { resolvedAppMode() }
    val useBottomBar = NAV_STYLE.trim().equals("BOTTOM_BAR", ignoreCase = true)
    val resolvedScreens = remember(appMode) { buildAppScreens(appMode) }
    val screens = resolvedScreens.screens
    val hasCustomScreens = resolvedScreens.isCustom
    val settingsConfig = remember(screens) {
        screens.firstOrNull { it.type == ScreenType.SETTINGS }
            ?: AppScreenConfig(
                route = "settings",
                title = AppFeatureConfig.CUSTOM_SETTINGS_TAB,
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

        fun navigateToRoute(route: String) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        fun navigateToType(type: ScreenType) {
            val target = screens.firstOrNull { it.type == type } ?: return
            navigateToRoute(target.route)
        }

        Scaffold(
            topBar = {
                Column {
                    val isBrandHome = currentScreen.route == screens.first().route
                    AppTopBar(
                        title = if (isBrandHome) {
                            "{{APP_NAME}}"
                        } else {
                            currentScreen.title
                        },
                        isBrandHome = isBrandHome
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
                            onClick = { navigateToRoute(screen.route) },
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
                        when {
                            !hasCustomScreens && screen.route == "home" -> RenderAppModeHome(
                                appMode = appMode,
                                onQuickAction = { targetType -> navigateToType(targetType) }
                            )
                            !hasCustomScreens && screen.route == "extra" -> RenderAppModeExtra(
                                appMode = appMode
                            )
                            else -> RenderScreen(
                                screen = screen,
                                onQuickAction = { targetType -> navigateToType(targetType) }
                            )
                        }
                    }
                }
            }
        }
    } else {
        val primaryScreen = screens.first()
        var showSettings by remember { mutableStateOf(false) }
        var showNotes by remember { mutableStateOf(false) }
        val inSubScreen = showSettings || showNotes

        BackHandler(enabled = inSubScreen) {
            showSettings = false
            showNotes = false
        }

        val handleQuickAction: (ScreenType) -> Unit = { targetType ->
            when (targetType) {
                ScreenType.SETTINGS -> {
                    showNotes = false
                    showSettings = true
                }
                ScreenType.NOTES_LIST -> {
                    showSettings = false
                    showNotes = true
                }
                else -> Unit
            }
        }

        Scaffold(
            topBar = {
                Column {
                    AppTopBar(
                        title = when {
                            showSettings -> settingsConfig.title
                            showNotes -> AppFeatureConfig.resolveExtraTabLabel("Notes")
                            else -> "{{APP_NAME}}"
                        },
                        isBrandHome = !inSubScreen,
                        navigationIcon = {
                            if (inSubScreen) {
                                IconButton(
                                    onClick = {
                                        showSettings = false
                                        showNotes = false
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Back"
                                    )
                                }
                            }
                        },
                        actions = {
                            if (!inSubScreen && primaryScreen.type != ScreenType.SETTINGS) {
                                IconButton(onClick = { showSettings = true }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = settingsConfig.title
                                    )
                                }
                            }
                        }
                    )
                    OfflineBanner(isOnline = isOnline)
                }
            }
        ) { innerPadding ->
            when {
                showSettings -> SettingsScreen(
                    enableUpdater = ENABLE_UPDATER,
                    modifier = Modifier.padding(innerPadding)
                )
                showNotes -> NotesListScreen(
                    modifier = Modifier.padding(innerPadding)
                )
                !hasCustomScreens && primaryScreen.route == "home" -> RenderAppModeHome(
                    appMode = appMode,
                    onQuickAction = handleQuickAction,
                    modifier = Modifier.padding(innerPadding)
                )
                else -> RenderScreen(
                    screen = primaryScreen,
                    onQuickAction = handleQuickAction,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }
}

@Composable
private fun RenderAppModeHome(
    appMode: String,
    onQuickAction: (ScreenType) -> Unit,
    modifier: Modifier = Modifier
) {
    when (appMode) {
        "WEBVIEW" -> WebViewMode(url = APP_URL, modifier = modifier)
        "QUOTES" -> QuotesMode(dataUrl = APP_DATA_URL, showFavoritesOnly = false, modifier = modifier)
        "QUIZ" -> QuizMode(dataUrl = APP_DATA_URL, showStatsTab = false, modifier = modifier)
        "GALLERY" -> GalleryMode(dataUrl = APP_DATA_URL, showFavoritesOnly = false, modifier = modifier)
        "PDF_READER" -> PdfReaderMode(modifier = modifier)
        "VIDEO_PLAYER" -> VideoPlayerMode(dataUrl = APP_DATA_URL, modifier = modifier)
        "AUDIO_PLAYER" -> AudioPlayerMode(dataUrl = APP_DATA_URL, modifier = modifier)
        "DOCUMENT_SCANNER" -> DocumentScannerMode(modifier = modifier)
        "EXPENSE_TRACKER" -> ExpenseTrackerMode(showHistoryOnly = false, modifier = modifier)
        "QR_SCANNER" -> QrToolsMode(showHistoryOnly = false, modifier = modifier)
        "CALCULATOR_SUITE" -> CalculatorSuiteMode(modifier = modifier)
        "PASSWORD_VAULT" -> PasswordVaultMode(modifier = modifier)
        "NEWS_BLOG" -> NewsBlogMode(dataUrl = APP_DATA_URL, showBookmarksOnly = false, modifier = modifier)
        "FLASHCARDS_STUDY" -> FlashcardsMode(dataUrl = APP_DATA_URL, modifier = modifier)
        "ISLAMIC_TOOLKIT" -> IslamicToolkitMode(modifier = modifier)
        "RECIPE_BOOK" -> RecipeBookMode(modifier = modifier)
        "HABIT_FITNESS" -> HabitFitnessMode(modifier = modifier)
        "EVENT_COUNTDOWN" -> EventCountdownMode(modifier = modifier)
        "CATALOG_STORE" -> CatalogStoreMode(
            dataUrl = APP_DATA_URL,
            whatsappNumber = WHATSAPP_NUMBER,
            showCartOnly = false,
            modifier = modifier
        )
        else -> DashboardMode(onQuickAction = onQuickAction, modifier = modifier)
    }
}

@Composable
private fun RenderAppModeExtra(
    appMode: String,
    modifier: Modifier = Modifier
) {
    when (appMode) {
        "QUOTES" -> QuotesMode(dataUrl = APP_DATA_URL, showFavoritesOnly = true, modifier = modifier)
        "GALLERY" -> GalleryMode(dataUrl = APP_DATA_URL, showFavoritesOnly = true, modifier = modifier)
        "QUIZ" -> QuizMode(dataUrl = APP_DATA_URL, showStatsTab = true, modifier = modifier)
        "EXPENSE_TRACKER" -> ExpenseTrackerMode(showHistoryOnly = true, modifier = modifier)
        "QR_SCANNER" -> QrToolsMode(showHistoryOnly = true, modifier = modifier)
        "NEWS_BLOG" -> NewsBlogMode(dataUrl = APP_DATA_URL, showBookmarksOnly = true, modifier = modifier)
        "CATALOG_STORE" -> CatalogStoreMode(
            dataUrl = APP_DATA_URL,
            whatsappNumber = WHATSAPP_NUMBER,
            showCartOnly = true,
            modifier = modifier
        )
        else -> NotesListScreen(modifier = modifier)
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
            modifier = modifier,
            showControls = AppFeatureConfig.SHOW_WEB_CONTROLS,
            enableAdBlocker = AppFeatureConfig.ENABLE_AD_BLOCKER,
            enablePullRefresh = AppFeatureConfig.ENABLE_PULL_REFRESH
        )
        ScreenType.NOTES_LIST -> NotesListScreen(
            storageKey = screen.storageKey.ifBlank { "default_notes" },
            modifier = modifier
        )
        ScreenType.GALLERY_CARDS -> GalleryCardsScreen(modifier = modifier)
        ScreenType.SETTINGS -> SettingsScreen(
            enableUpdater = ENABLE_UPDATER,
            modifier = modifier
        )
    }
}

@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    RenderAppModeHome(
        appMode = resolvedAppMode(),
        onQuickAction = {},
        modifier = modifier
    )
}
