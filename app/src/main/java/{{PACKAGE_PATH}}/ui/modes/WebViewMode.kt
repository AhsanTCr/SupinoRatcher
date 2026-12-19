package {{PACKAGE_NAME}}.ui.modes

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import {{PACKAGE_NAME}}.ui.components.SmartWebView
import {{PACKAGE_NAME}}.utils.AppFeatureConfig

/**
 * Mode 1: WEBVIEW
 * Honors ENABLE_AD_BLOCKER, ENABLE_PULL_REFRESH, and SHOW_WEB_CONTROLS from AppFeatureConfig.
 */
@Composable
fun WebViewMode(
    url: String,
    modifier: Modifier = Modifier
) {
    SmartWebView(
        url = url,
        modifier = modifier,
        showControls = AppFeatureConfig.SHOW_WEB_CONTROLS,
        enableAdBlocker = AppFeatureConfig.ENABLE_AD_BLOCKER,
        enablePullRefresh = AppFeatureConfig.ENABLE_PULL_REFRESH
    )
}
