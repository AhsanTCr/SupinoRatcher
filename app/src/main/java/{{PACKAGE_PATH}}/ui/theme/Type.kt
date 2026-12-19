package {{PACKAGE_NAME}}.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontFamily
import {{PACKAGE_NAME}}.utils.AppFeatureConfig
import {{PACKAGE_NAME}}.utils.FontPersonality

private fun resolveFontFamily(personality: FontPersonality): FontFamily = when (personality) {
    FontPersonality.MODERN_SANS -> FontFamily.SansSerif
    FontPersonality.EDITORIAL_SERIF -> FontFamily.Serif
    FontPersonality.TECH_MONO -> FontFamily.Monospace
}

private val BaseTypography = Typography()
private val ActiveFontFamily = resolveFontFamily(AppFeatureConfig.FONT_STYLE)

val AppTypography: Typography = Typography(
    displayLarge = BaseTypography.displayLarge.copy(fontFamily = ActiveFontFamily),
    displayMedium = BaseTypography.displayMedium.copy(fontFamily = ActiveFontFamily),
    displaySmall = BaseTypography.displaySmall.copy(fontFamily = ActiveFontFamily),
    headlineLarge = BaseTypography.headlineLarge.copy(fontFamily = ActiveFontFamily),
    headlineMedium = BaseTypography.headlineMedium.copy(fontFamily = ActiveFontFamily),
    headlineSmall = BaseTypography.headlineSmall.copy(fontFamily = ActiveFontFamily),
    titleLarge = BaseTypography.titleLarge.copy(fontFamily = ActiveFontFamily),
    titleMedium = BaseTypography.titleMedium.copy(fontFamily = ActiveFontFamily),
    titleSmall = BaseTypography.titleSmall.copy(fontFamily = ActiveFontFamily),
    bodyLarge = BaseTypography.bodyLarge.copy(fontFamily = ActiveFontFamily),
    bodyMedium = BaseTypography.bodyMedium.copy(fontFamily = ActiveFontFamily),
    bodySmall = BaseTypography.bodySmall.copy(fontFamily = ActiveFontFamily),
    labelLarge = BaseTypography.labelLarge.copy(fontFamily = ActiveFontFamily),
    labelMedium = BaseTypography.labelMedium.copy(fontFamily = ActiveFontFamily),
    labelSmall = BaseTypography.labelSmall.copy(fontFamily = ActiveFontFamily)
)
