package {{PACKAGE_NAME}}.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import {{PACKAGE_NAME}}.utils.ThemeManager

private val PrimaryColor = parseHexColor("{{PRIMARY_COLOR_HEX}}", Color(0xFF6750A4))
private val AccentColor = parseHexColor("{{ACCENT_COLOR_HEX}}", Color(0xFF625B71))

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

@Composable
fun AppTheme(
    darkTheme: Boolean = resolveIsDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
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

private fun parseHexColor(rawHex: String, fallback: Color): Color {
    val cleaned = rawHex.trim()
        .removePrefix("#")
        .removePrefix("0x")
        .removePrefix("0X")
    return runCatching {
        when (cleaned.length) {
            6 -> Color(("FF$cleaned").toLong(16))
            8 -> Color(cleaned.toLong(16))
            else -> fallback
        }
    }.getOrDefault(fallback)
}
