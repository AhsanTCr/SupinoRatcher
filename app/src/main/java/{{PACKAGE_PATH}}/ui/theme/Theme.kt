package {{PACKAGE_NAME}}.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import {{PACKAGE_NAME}}.utils.AppFeatureConfig
import {{PACKAGE_NAME}}.utils.ThemeManager
import {{PACKAGE_NAME}}.utils.UiSkin

private val PrimaryColor = AppFeatureConfig.parseHexColor("{{PRIMARY_COLOR_HEX}}", Color(0xFF6750A4))
private val AccentColor = AppFeatureConfig.parseHexColor("{{ACCENT_COLOR_HEX}}", Color(0xFF625B71))

private val LightColorScheme = lightColorScheme(
    primary = PrimaryColor,
    secondary = AccentColor,
    tertiary = AccentColor
)

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryColor,
    secondary = AccentColor,
    tertiary = AccentColor
)

val LocalUiSkin = staticCompositionLocalOf<UiSkin> { AppFeatureConfig.UI_SKIN }

@Composable
fun AppTheme(
    darkTheme: Boolean = resolveIsDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalUiSkin provides AppFeatureConfig.UI_SKIN) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content
        )
    }
}

@Composable
private fun resolveIsDarkTheme(): Boolean {
    val context = LocalContext.current
    ThemeManager.init(context)
    val themeMode by ThemeManager.themeMode.collectAsState()
    return ThemeManager.isDarkTheme(
        mode = themeMode,
        systemInDarkTheme = isSystemInDarkTheme()
    )
}
