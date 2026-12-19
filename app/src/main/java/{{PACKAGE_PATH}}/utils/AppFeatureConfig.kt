package {{PACKAGE_NAME}}.utils

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

enum class GestureSide {
    LEFT,
    RIGHT,
    NONE
}

enum class UiSkin {
    CLEAN_FLAT,
    SOFT_ELEVATED,
    GLASS_MODERN,
    BOLD_CONTRAST
}

enum class HeaderStyle {
    COMPACT_LOGO,
    HERO_GREETING,
    CENTER_MINIMAL
}

enum class FontPersonality {
    MODERN_SANS,
    EDITORIAL_SERIF,
    TECH_MONO
}

/**
 * Centralized, safe-parsed build-time configuration engine for all 20 modes,
 * visual skins, brand headers, typography, legal links, and inline seed data.
 *
 * Every placeholder falls back gracefully to a smart default whenever blank
 * or left unreplaced (containing "{{" / "}}").
 */
object AppFeatureConfig {

    // -------------------------------------------------------------------------
    // 1. Video & Media Gestures / Controls
    // -------------------------------------------------------------------------
    val BRIGHTNESS_GESTURE_SIDE: GestureSide = parseGestureSide(
        raw = "{{BRIGHTNESS_GESTURE_SIDE}}",
        default = GestureSide.LEFT
    )

    val VOLUME_GESTURE_SIDE: GestureSide = run {
        val requested = parseGestureSide(
            raw = "{{VOLUME_GESTURE_SIDE}}",
            default = GestureSide.RIGHT
        )
        // Guard against gesture collision if both resolve to the same active half.
        if (requested != GestureSide.NONE && requested == BRIGHTNESS_GESTURE_SIDE) {
            GestureSide.NONE
        } else {
            requested
        }
    }

    val DOUBLE_TAP_SEEK_SEC: Int = parseIntAllowed(
        raw = "{{DOUBLE_TAP_SEEK_SEC}}",
        allowed = setOf(0, 5, 10, 15),
        default = 10
    )

    val ENABLE_SPEED_CONTROL: Boolean = parseBoolean("{{ENABLE_SPEED_CONTROL}}", default = true)

    // -------------------------------------------------------------------------
    // 2. WebView Controls
    // -------------------------------------------------------------------------
    val ENABLE_AD_BLOCKER: Boolean = parseBoolean("{{ENABLE_AD_BLOCKER}}", default = true)
    val ENABLE_PULL_REFRESH: Boolean = parseBoolean("{{ENABLE_PULL_REFRESH}}", default = true)
    val SHOW_WEB_CONTROLS: Boolean = parseBoolean("{{SHOW_WEB_CONTROLS}}", default = true)

    // -------------------------------------------------------------------------
    // 3. Layout, Interaction & Localization
    // -------------------------------------------------------------------------
    val GRID_COLUMNS: Int = parseIntClamped("{{GRID_COLUMNS}}", min = 1, max = 3, default = 2)
    val CARD_CORNER_DP: Int = parseIntClamped("{{CARD_CORNER_DP}}", min = 4, max = 32, default = 18)
    val SHOW_SEARCH_BAR: Boolean = parseBoolean("{{SHOW_SEARCH_BAR}}", default = true)
    val ALLOW_USER_ADD_ITEMS: Boolean = parseBoolean("{{ALLOW_USER_ADD_ITEMS}}", default = true)
    val QUIZ_TIMER_SECONDS: Int = parseIntAllowed(
        raw = "{{QUIZ_TIMER_SECONDS}}",
        allowed = setOf(0, 15, 30, 60),
        default = 20
    )
    val ENABLE_HAPTICS_SOUND: Boolean = parseBoolean("{{ENABLE_HAPTICS_SOUND}}", default = true)
    val CURRENCY_SYMBOL: String = parseString("{{CURRENCY_SYMBOL}}", default = "Rs")

    // -------------------------------------------------------------------------
    // 4. Custom Bottom Navigation Labels
    // -------------------------------------------------------------------------
    val CUSTOM_HOME_TAB: String = parseString("{{CUSTOM_HOME_TAB}}", default = "Home")
    val CUSTOM_EXTRA_TAB: String? = parseOptionalString("{{CUSTOM_EXTRA_TAB}}")
    val CUSTOM_SETTINGS_TAB: String = parseString("{{CUSTOM_SETTINGS_TAB}}", default = "Settings")

    // -------------------------------------------------------------------------
    // 5. White-Label Brand Identity & Layout Morphing
    // -------------------------------------------------------------------------
    val UI_SKIN: UiSkin = parseUiSkin("{{UI_SKIN}}")
    val HEADER_STYLE: HeaderStyle = parseHeaderStyle("{{HEADER_STYLE}}")
    val FONT_STYLE: FontPersonality = parseFontPersonality("{{FONT_STYLE}}")
    val ICON_BG_COLOR: Color = parseHexColor("{{ICON_BG_HEX}}", Color(0xFF6750A4))

    val BRAND_TAGLINE: String? = parseOptionalString("{{BRAND_TAGLINE}}")
    val DEVELOPER_NAME: String = parseString("{{DEVELOPER_NAME}}", default = "{{APP_NAME}} Team")
        .let { if (it.contains("{{") || it.contains("}}")) "App Studio" else it }
    val SOCIAL_URL: String? = parseOptionalUrl("{{SOCIAL_URL}}")
    val CONTACT_EMAIL: String? = parseOptionalString("{{CONTACT_EMAIL}}")
        ?.takeIf { it.contains('@') }
    val PRIVACY_URL: String? = parseOptionalUrl("{{PRIVACY_URL}}")

    // Raw triple-quoted string safely holds inline JSON without breaking Kotlin string syntax.
    private val RAW_INITIAL_ITEMS_JSON: String = """{{INITIAL_ITEMS_JSON}}"""

    // -------------------------------------------------------------------------
    // Shared Convenience Helpers
    // -------------------------------------------------------------------------
    val cardShape: RoundedCornerShape
        get() = RoundedCornerShape(CARD_CORNER_DP.dp)

    fun formatCurrency(amount: Double, decimals: Int = 2): String {
        val pattern = if (decimals <= 0) "%,.0f" else "%,.${decimals}f"
        val formatted = String.format(Locale.US, pattern, amount)
        val sep = if (CURRENCY_SYMBOL.length > 1) " " else ""
        return "$CURRENCY_SYMBOL$sep$formatted"
    }

    fun resolveExtraTabLabel(defaultLabel: String): String =
        CUSTOM_EXTRA_TAB?.takeIf { it.isNotBlank() } ?: defaultLabel

    fun parseInitialJsonArray(vararg wrapperKeys: String): JSONArray? {
        val trimmed = RAW_INITIAL_ITEMS_JSON.trim()
        if (trimmed.isBlank() || trimmed.contains("{{") || trimmed.contains("}}")) {
            return null
        }
        if (trimmed.startsWith("[")) {
            return runCatching { JSONArray(trimmed) }.getOrNull()
        }
        if (trimmed.startsWith("{")) {
            val obj = runCatching { JSONObject(trimmed) }.getOrNull() ?: return null
            for (key in wrapperKeys) {
                obj.optJSONArray(key)?.let { return it }
            }
        }
        return null
    }

    fun parseHexColor(rawHex: String, fallback: Color): Color {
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

    private fun isUnreplaced(raw: String): Boolean {
        val t = raw.trim()
        return t.isEmpty() || (t.contains("{{") && t.contains("}}"))
    }

    private fun parseString(raw: String, default: String): String {
        val t = raw.trim()
        return if (isUnreplaced(t)) default else t
    }

    private fun parseOptionalString(raw: String): String? {
        val t = raw.trim()
        return if (isUnreplaced(t)) null else t
    }

    private fun parseOptionalUrl(raw: String): String? {
        val t = parseOptionalString(raw) ?: return null
        val candidate = if (t.contains("://")) t else "https://$t"
        return candidate.takeIf {
            it.startsWith("https://", ignoreCase = true) ||
                it.startsWith("http://", ignoreCase = true)
        }
    }

    private fun parseBoolean(raw: String, default: Boolean): Boolean {
        val t = raw.trim()
        if (isUnreplaced(t)) return default
        return when (t.lowercase(Locale.ROOT)) {
            "true", "1", "yes", "on" -> true
            "false", "0", "no", "off" -> false
            else -> default
        }
    }

    private fun parseIntClamped(raw: String, min: Int, max: Int, default: Int): Int {
        val t = raw.trim()
        if (isUnreplaced(t)) return default
        return t.toIntOrNull()?.coerceIn(min, max) ?: default
    }

    private fun parseIntAllowed(raw: String, allowed: Set<Int>, default: Int): Int {
        val t = raw.trim()
        if (isUnreplaced(t)) return default
        val parsed = t.toIntOrNull() ?: return default
        return if (parsed in allowed) parsed else default
    }

    private fun parseGestureSide(raw: String, default: GestureSide): GestureSide {
        val t = raw.trim()
        if (isUnreplaced(t)) return default
        return when (t.uppercase(Locale.ROOT)) {
            "LEFT" -> GestureSide.LEFT
            "RIGHT" -> GestureSide.RIGHT
            "NONE", "OFF", "DISABLED" -> GestureSide.NONE
            else -> default
        }
    }

    private fun parseUiSkin(raw: String): UiSkin {
        val t = raw.trim()
        if (isUnreplaced(t)) return UiSkin.SOFT_ELEVATED
        return when (t.uppercase(Locale.ROOT)) {
            "CLEAN_FLAT" -> UiSkin.CLEAN_FLAT
            "SOFT_ELEVATED" -> UiSkin.SOFT_ELEVATED
            "GLASS_MODERN" -> UiSkin.GLASS_MODERN
            "BOLD_CONTRAST" -> UiSkin.BOLD_CONTRAST
            else -> UiSkin.SOFT_ELEVATED
        }
    }

    private fun parseHeaderStyle(raw: String): HeaderStyle {
        val t = raw.trim()
        if (isUnreplaced(t)) return HeaderStyle.COMPACT_LOGO
        return when (t.uppercase(Locale.ROOT)) {
            "COMPACT_LOGO" -> HeaderStyle.COMPACT_LOGO
            "HERO_GREETING" -> HeaderStyle.HERO_GREETING
            "CENTER_MINIMAL" -> HeaderStyle.CENTER_MINIMAL
            else -> HeaderStyle.COMPACT_LOGO
        }
    }

    private fun parseFontPersonality(raw: String): FontPersonality {
        val t = raw.trim()
        if (isUnreplaced(t)) return FontPersonality.MODERN_SANS
        return when (t.uppercase(Locale.ROOT)) {
            "MODERN_SANS", "SANS" -> FontPersonality.MODERN_SANS
            "EDITORIAL_SERIF", "SERIF" -> FontPersonality.EDITORIAL_SERIF
            "TECH_MONO", "MONO" -> FontPersonality.TECH_MONO
            else -> FontPersonality.MODERN_SANS
        }
    }
}
