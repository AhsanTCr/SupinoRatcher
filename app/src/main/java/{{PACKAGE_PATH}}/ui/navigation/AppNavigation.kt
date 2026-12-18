package {{PACKAGE_NAME}}.ui.navigation

import android.graphics.Bitmap
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
import {{PACKAGE_NAME}}.updater.AppUpdateManager
import {{PACKAGE_NAME}}.updater.AppUpdateStage
import {{PACKAGE_NAME}}.utils.CrashHandler
import {{PACKAGE_NAME}}.utils.ThemeManager
import {{PACKAGE_NAME}}.utils.copyToClipboard
import {{PACKAGE_NAME}}.utils.rememberIsOnline

private const val NAV_STYLE = "{{NAV_STYLE}}"
private val ENABLE_UPDATER: Boolean = "{{ENABLE_UPDATER}}".trim().equals("true", ignoreCase = true)
private val ENABLE_WEBVIEW: Boolean = "{{ENABLE_WEBVIEW}}".trim().equals("true", ignoreCase = true)
private const val APP_URL: String = "{{APP_URL}}"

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
        var showSettings by remember { mutableStateOf(false) }
        BackHandler(enabled = showSettings) { showSettings = false }

        Scaffold(
            topBar = {
                Column {
                    AppTopBar(
                        title = if (showSettings) "Settings" else "{{APP_NAME}}",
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
                            if (!showSettings) {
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
            if (showSettings) {
                SettingsScreen(modifier = Modifier.padding(innerPadding))
            } else {
                HomeScreen(modifier = Modifier.padding(innerPadding))
            }
        }
    }
}

@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    if (ENABLE_WEBVIEW) {
        WebViewHomeContent(
            url = APP_URL,
            modifier = modifier
        )
        return
    }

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
private fun WebViewHomeContent(
    url: String,
    modifier: Modifier = Modifier
) {
    val sanitizedUrl = remember(url) { sanitizeLaunchUrl(url) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var canGoBack by remember { mutableStateOf(false) }

    BackHandler(enabled = canGoBack) {
        webViewRef?.goBack()
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    if (sanitizedUrl == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "App URL is not configured.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            loadProgress = newProgress
                            isLoading = newProgress < 100
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            isLoading = true
                            canGoBack = view?.canGoBack() == true
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            isLoading = false
                            canGoBack = view?.canGoBack() == true
                        }

                        override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                            canGoBack = view?.canGoBack() == true
                        }

                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val targetScheme = request?.url?.scheme?.lowercase()
                            return targetScheme != "http" && targetScheme != "https"
                        }
                    }

                    webViewRef = this
                    loadUrl(sanitizedUrl)
                }
            },
            update = { view ->
                webViewRef = view
                canGoBack = view.canGoBack()
            }
        )

        if (isLoading && loadProgress in 0..99) {
            LinearProgressIndicator(
                progress = { loadProgress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
            )
        }
    }
}

private fun sanitizeLaunchUrl(rawUrl: String): String? {
    val trimmed = rawUrl.trim()
    if (trimmed.isBlank() || trimmed.contains("{{") || trimmed.contains("}}")) {
        return null
    }
    val hasScheme = trimmed.substringBefore('/').contains(':')
    val candidate = if (hasScheme) trimmed else "https://$trimmed"
    return candidate.takeIf {
        it.startsWith("https://", ignoreCase = true) ||
            it.startsWith("http://", ignoreCase = true)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val currentThemeMode by ThemeManager.themeMode.collectAsState()
    val updateState by AppUpdateManager.state.collectAsState()
    var lastCrashLog by remember { mutableStateOf(CrashHandler.getLastCrashLog(context)) }
    var showCrashDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Appearance",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground
        )

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth()
        ) {
            ThemeManager.ALL_MODES.forEachIndexed { index, mode ->
                SegmentedButton(
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = ThemeManager.ALL_MODES.size
                    ),
                    selected = currentThemeMode == mode,
                    onClick = { ThemeManager.setThemeMode(context, mode) },
                    label = { Text(text = ThemeManager.labelForMode(mode)) }
                )
            }
        }

        if (ENABLE_UPDATER) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = "Updates",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { AppUpdateManager.checkForUpdates(context, force = true) },
                    enabled = updateState.stage != AppUpdateStage.CHECKING
                ) {
                    if (updateState.stage == AppUpdateStage.CHECKING) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(18.dp)
                        )
                    }
                    Text(
                        text = if (updateState.stage == AppUpdateStage.CHECKING) {
                            "Checking..."
                        } else {
                            "Check for Updates"
                        }
                    )
                }

                if (updateState.hasNewerRelease) {
                    TextButton(onClick = { AppUpdateManager.openUpdateDialog() }) {
                        Text(text = "View Update")
                    }
                }
            }

            if (updateState.showManualFeedback) {
                val feedbackText = updateState.errorMessage ?: updateState.statusMessage
                if (!feedbackText.isNullOrBlank()) {
                    Text(
                        text = feedbackText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (!updateState.errorMessage.isNullOrBlank()) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        if (!lastCrashLog.isNullOrBlank()) {
            TextButton(
                onClick = { showCrashDialog = true },
                modifier = Modifier.align(Alignment.Start)
            ) {
                Icon(
                    imageVector = Icons.Rounded.BugReport,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(
                    text = "View Last Crash Log",
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "{{APP_NAME}} v${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    if (showCrashDialog && !lastCrashLog.isNullOrBlank()) {
        val logText = lastCrashLog.orEmpty()
        AlertDialog(
            onDismissRequest = { showCrashDialog = false },
            title = { Text(text = "Last Crash Log") },
            text = {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    Text(
                        text = logText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp)
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        CrashHandler.clearLastCrashLog(context)
                        lastCrashLog = null
                        showCrashDialog = false
                    }
                ) {
                    Text(text = "Clear")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        context.copyToClipboard(
                            label = "Crash Log",
                            text = logText,
                            toastMessage = "Crash log copied"
                        )
                    }
                ) {
                    Text(text = "Copy")
                }
            }
        )
    }
}
