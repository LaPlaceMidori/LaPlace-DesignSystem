package com.laplace.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Shared appearance theme mode across the LaPlace Android suite.
 */
enum class LaPlaceThemeMode(
    val rawValue: String,
    val labelZh: String
) {
    SYSTEM("system", "跟随系统"),
    LIGHT("light", "浅色"),
    DARK("dark", "深色");

    companion object {
        fun fromRaw(raw: String?): LaPlaceThemeMode = when (raw?.trim()?.lowercase(Locale.US)) {
            "light" -> LIGHT
            "dark" -> DARK
            else -> SYSTEM
        }
    }
}

/**
 * Spacing scale (4dp / 8dp grid) shared across all LaPlace Design System 3.0 Android screens.
 */
object LaPlaceSpacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val huge = 48.dp
}

/**
 * Corner radius tokens aligned with LDS 3.0 across Apple and Android clients.
 */
object LaPlaceRadius {
    val Xs = 6.dp
    val Cover = 8.dp
    val Chip = 8.dp
    val Control = 12.dp
    val Card = 16.dp
    val Hero = 20.dp
    val Sheet = 28.dp
}

/**
 * Curated accent color preset selectable in Appearance settings across all LaPlace apps.
 */
@Immutable
data class AccentPreset(
    val name: String,
    val hex: String,
    val color: Color,
    val key: String = hex.lowercase(Locale.US)
)

/**
 * Curated highlight color preset for annotations, excerpts, and notes.
 */
@Immutable
data class HighlightPreset(
    val name: String,
    val hex: String,
    val color: Color
)

/**
 * Shared palettes across the entire LaPlace suite (Reader, List, and future apps).
 */
object LaPlacePalettes {
    const val READER_DEFAULT_ACCENT_HEX = "5B5BD6"
    const val LIST_DEFAULT_ACCENT_HEX = "2E9E83"
    const val DEFAULT_ACCENT_HEX = READER_DEFAULT_ACCENT_HEX

    /**
     * Unified 8-color accent palette shared by all LaPlace apps.
     */
    val accentPresets: List<AccentPreset> = listOf(
        AccentPreset("墨韵靛", "5B5BD6", Color(0xFF5B5BD6), key = "indigo"),
        AccentPreset("翡翠绿", "2E9E83", Color(0xFF2E9E83), key = "emerald"),
        AccentPreset("海蓝色", "2563EB", Color(0xFF2563EB), key = "blue"),
        AccentPreset("琥珀金", "D97706", Color(0xFFD97706), key = "amber"),
        AccentPreset("曜石紫", "8B5CF6", Color(0xFF8B5CF6), key = "violet"),
        AccentPreset("绯红色", "E5484D", Color(0xFFE5484D), key = "crimson"),
        AccentPreset("青碧色", "0D9488", Color(0xFF0D9488), key = "teal"),
        AccentPreset("石墨灰", "475569", Color(0xFF475569), key = "graphite")
    )

    private val legacyAccentKeyMap: Map<String, String> = mapOf(
        "indigo" to "5B5BD6",
        "emerald" to "2E9E83",
        "blue" to "2563EB",
        "ocean" to "2563EB",
        "amber" to "D97706",
        "violet" to "8B5CF6",
        "crimson" to "E5484D",
        "teal" to "0D9488",
        "graphite" to "475569"
    )

    /**
     * Resolves either a legacy semantic accent key (e.g. `"emerald"`, `"blue"`, `"amber"`)
     * or a hex color string (`"#RRGGBB"`, `"RRGGBB"`) into a normalized 6-char uppercase hex string.
     * Legacy `"007AFF"` or blank values resolve cleanly to [defaultHex].
     */
    fun resolveAccentKeyOrHex(
        raw: String?,
        defaultHex: String = DEFAULT_ACCENT_HEX
    ): String {
        val fallback = normalizeHexColor(defaultHex, fallbackHex = DEFAULT_ACCENT_HEX)
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return fallback

        val mapped = legacyAccentKeyMap[trimmed.lowercase(Locale.US)]
        if (mapped != null) return mapped

        val normalized = normalizeHexColor(trimmed, fallbackHex = fallback)
        return if (normalized == "007AFF") fallback else normalized
    }

    /**
     * Unified 5-color annotation highlight presets aligned with Apple LDS 3.0.
     */
    val highlightPresets: List<HighlightPreset> = listOf(
        HighlightPreset("琥珀黄", "F5D547", Color(0xFFF5D547)),
        HighlightPreset("柔和绿", "6FCF97", Color(0xFF6FCF97)),
        HighlightPreset("天空蓝", "6AA9F5", Color(0xFF6AA9F5)),
        HighlightPreset("珊瑚粉", "F28DB2", Color(0xFFF28DB2)),
        HighlightPreset("薰衣草紫", "B794F4", Color(0xFFB794F4))
    )

    /**
     * Unified 6-color categorical palette for charts and distributions.
     */
    val chartCategoricalColors: List<Color> = listOf(
        Color(0xFF5B5BD6),
        Color(0xFF2E9E83),
        Color(0xFF2563EB),
        Color(0xFFD97706),
        Color(0xFFE5484D),
        Color(0xFF8B5CF6)
    )

    /**
     * Curated 24-bit RGB tag color presets.
     */
    val tagRgbPresets: List<Int> = listOf(
        0x5B5BD6,
        0x2E9E83,
        0x2563EB,
        0xD97706,
        0xE5484D,
        0x8B5CF6,
        0xEC4899,
        0x0D9488,
        0x475569
    )
}

/**
 * Dynamic design tokens provided through [LocalLaPlaceTokens].
 * Every UI screen should consume these tokens (or [MaterialTheme.colorScheme]) instead of hardcoding colors.
 */
@Immutable
data class LaPlaceDesignTokens(
    val accent: Color,
    val onAccent: Color,
    val accentSecondary: Color,
    val accentSoftFill: Color,
    val accentContainer: Color,
    val onAccentContainer: Color,
    val surfaceCanvas: Color,
    val surfaceCard: Color,
    val surfaceInset: Color,
    val surfaceElevated: Color,
    val hairline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val info: Color,
    val isDark: Boolean,
    val isEInk: Boolean,
    val isOled: Boolean,
    val reduceMotion: Boolean,
    val accentPresets: List<AccentPreset> = LaPlacePalettes.accentPresets
) {
    /**
     * Hue-faithful primary gradient brush in standard Light/Dark mode; flat solid ink in E-Ink mode.
     */
    val accentBrush: Brush
        get() = if (isEInk) {
            SolidColor(accent)
        } else {
            Brush.linearGradient(listOf(accent, accentSecondary))
        }

    /**
     * Subtle ambient hero wash derived from the user's dynamic accent (completely flat in E-Ink).
     */
    val accentWashBrush: Brush
        get() = if (isEInk) {
            SolidColor(Color.Transparent)
        } else {
            Brush.linearGradient(
                listOf(
                    accent.copy(alpha = if (isDark) 0.18f else 0.11f),
                    accentSecondary.copy(alpha = if (isDark) 0.06f else 0.04f),
                    Color.Transparent
                )
            )
        }

    /**
     * Resolves a semantic tint color while guaranteeing monochrome purity in E-Ink mode.
     */
    fun resolveTint(color: Color): Color = if (isEInk) textPrimary else color
}

val LocalLaPlaceTokens = staticCompositionLocalOf {
    buildLaPlaceTokens(
        accentColorHex = LaPlacePalettes.DEFAULT_ACCENT_HEX,
        isDark = false,
        eInkMode = false,
        oledTrueDark = false
    )
}

/**
 * Convenience accessor mirroring [MaterialTheme].
 */
object LaPlaceThemeTokens {
    val current: LaPlaceDesignTokens
        @Composable
        get() = LocalLaPlaceTokens.current
}

/**
 * Applies LaPlace Design System 3.0 Material 3 theme + dynamic [LocalLaPlaceTokens].
 * Supports both hex strings (`"#5B5BD6"`, `"2E9E83"`) and legacy semantic keys (`"emerald"`, `"blue"`).
 * Automatically syncs Edge-to-Edge status bar and navigation bar icon contrast via [WindowCompat].
 */
@Composable
fun LaPlaceTheme(
    accentColorHex: String? = LaPlacePalettes.DEFAULT_ACCENT_HEX,
    themeMode: LaPlaceThemeMode = LaPlaceThemeMode.SYSTEM,
    eInkMode: Boolean = false,
    oledTrueDark: Boolean = false,
    defaultAccentHex: String = LaPlacePalettes.DEFAULT_ACCENT_HEX,
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val effectiveDark = if (eInkMode) {
        false
    } else {
        when (themeMode) {
            LaPlaceThemeMode.SYSTEM -> systemDark
            LaPlaceThemeMode.LIGHT -> false
            LaPlaceThemeMode.DARK -> true
        }
    }

    val tokens = remember(accentColorHex, defaultAccentHex, effectiveDark, eInkMode, oledTrueDark, reduceMotion) {
        buildLaPlaceTokens(
            accentColorHex = accentColorHex,
            defaultAccentHex = defaultAccentHex,
            isDark = effectiveDark,
            eInkMode = eInkMode,
            oledTrueDark = oledTrueDark && effectiveDark && !eInkMode,
            reduceMotion = reduceMotion
        )
    }

    val colorScheme = remember(tokens) {
        buildLaPlaceColorScheme(tokens)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context.findActivity()
            val window = activity?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !tokens.isDark
                controller.isAppearanceLightNavigationBars = !tokens.isDark
            }
        }
    }

    CompositionLocalProvider(LocalLaPlaceTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LaPlaceTypography,
            shapes = LaPlaceShapes,
            content = content
        )
    }
}

/**
 * Unified LDS 3.0 Material 3 [Shapes] aligned with [LaPlaceRadius].
 */
val LaPlaceShapes = Shapes(
    extraSmall = RoundedCornerShape(LaPlaceRadius.Xs),
    small = RoundedCornerShape(LaPlaceRadius.Chip),
    medium = RoundedCornerShape(LaPlaceRadius.Control),
    large = RoundedCornerShape(LaPlaceRadius.Card),
    extraLarge = RoundedCornerShape(LaPlaceRadius.Sheet)
)

/**
 * Authentic Android 15 Material 3 typography scale tuned for Simplified Chinese hierarchy
 * and tabular numerals.
 */
val LaPlaceTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 34.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.1.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    )
)

/**
 * Applies tabular numerals (`tnum`) to any numeric [TextStyle].
 */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

/**
 * Builds LDS 3.0 [LaPlaceDesignTokens] for Light Porcelain, Dark, OLED True Dark, or E-Ink Monochrome.
 */
fun buildLaPlaceTokens(
    accentColorHex: String?,
    isDark: Boolean,
    eInkMode: Boolean,
    oledTrueDark: Boolean,
    defaultAccentHex: String = LaPlacePalettes.DEFAULT_ACCENT_HEX,
    reduceMotion: Boolean = false
): LaPlaceDesignTokens {
    if (eInkMode) {
        val pureWhite = Color(0xFFFFFFFF)
        val pureInk = Color(0xFF111111)
        return LaPlaceDesignTokens(
            accent = pureInk,
            onAccent = pureWhite,
            accentSecondary = pureInk,
            accentSoftFill = Color(0xFFF0F0F0),
            accentContainer = Color(0xFFEDEDED),
            onAccentContainer = pureInk,
            surfaceCanvas = pureWhite,
            surfaceCard = pureWhite,
            surfaceInset = Color(0xFFF5F5F5),
            surfaceElevated = pureWhite,
            hairline = pureInk,
            textPrimary = pureInk,
            textSecondary = Color(0xFF333333),
            textTertiary = Color(0xFF555555),
            success = pureInk,
            warning = pureInk,
            danger = pureInk,
            info = pureInk,
            isDark = false,
            isEInk = true,
            isOled = false,
            reduceMotion = true
        )
    }

    val resolvedHex = LaPlacePalettes.resolveAccentKeyOrHex(accentColorHex, defaultHex = defaultAccentHex)
    val fallbackColor = parseHexColor(defaultAccentHex, fallback = Color(0xFF5B5BD6))
    val baseAccent = parseHexColor(resolvedHex, fallback = fallbackColor)
    val adaptedAccent = adaptAccentForContrast(baseAccent, isDark = isDark)
    val pairedSecondary = deriveSecondaryHueColor(adaptedAccent, isDark = isDark)
    val onAccent = if (adaptedAccent.luminance() > 0.54f) Color(0xFF101114) else Color(0xFFFFFFFF)

    return if (isDark) {
        val canvas = if (oledTrueDark) Color(0xFF000000) else Color(0xFF111318)
        val card = if (oledTrueDark) Color(0xFF101216) else Color(0xFF181B22)
        val inset = if (oledTrueDark) Color(0xFF181B22) else Color(0xFF21252F)
        val elevated = if (oledTrueDark) Color(0xFF1D212B) else Color(0xFF252A36)
        val hairline = if (oledTrueDark) Color(0xFF252934) else Color(0xFF2B303C)
        val container = lerp(card, adaptedAccent, 0.24f)
        val onContainer = lerp(adaptedAccent, Color(0xFFFFFFFF), 0.78f)

        LaPlaceDesignTokens(
            accent = adaptedAccent,
            onAccent = onAccent,
            accentSecondary = pairedSecondary,
            accentSoftFill = adaptedAccent.copy(alpha = 0.18f),
            accentContainer = container,
            onAccentContainer = onContainer,
            surfaceCanvas = canvas,
            surfaceCard = card,
            surfaceInset = inset,
            surfaceElevated = elevated,
            hairline = hairline,
            textPrimary = if (oledTrueDark) Color(0xFFF5F6FA) else Color(0xFFEEF0F6),
            textSecondary = Color(0xFF9CA3B2),
            textTertiary = Color(0xFF697080),
            success = Color(0xFF4CD090),
            warning = Color(0xFFF5B841),
            danger = Color(0xFFF26D72),
            info = Color(0xFF6CA8FF),
            isDark = true,
            isEInk = false,
            isOled = oledTrueDark,
            reduceMotion = reduceMotion
        )
    } else {
        // Unified LDS 3.0 Light Porcelain neutral surface hierarchy
        val canvas = Color(0xFFF6F7F9)
        val card = Color(0xFFFFFFFF)
        val inset = Color(0xFFEEF0F4)
        val elevated = Color(0xFFE5E8EF)
        val hairline = Color(0xFFDCE0E8)
        val container = lerp(card, adaptedAccent, 0.14f)
        val onContainer = lerp(adaptedAccent, Color(0xFF14171F), 0.34f)

        LaPlaceDesignTokens(
            accent = adaptedAccent,
            onAccent = onAccent,
            accentSecondary = pairedSecondary,
            accentSoftFill = adaptedAccent.copy(alpha = 0.11f),
            accentContainer = container,
            onAccentContainer = onContainer,
            surfaceCanvas = canvas,
            surfaceCard = card,
            surfaceInset = inset,
            surfaceElevated = elevated,
            hairline = hairline,
            textPrimary = Color(0xFF14171F),
            textSecondary = Color(0xFF5B6270),
            textTertiary = Color(0xFF8E95A4),
            success = Color(0xFF257952),
            warning = Color(0xFFD97706),
            danger = Color(0xFFE5484D),
            info = Color(0xFF2563EB),
            isDark = false,
            isEInk = false,
            isOled = false,
            reduceMotion = reduceMotion
        )
    }
}

/**
 * Builds the Material 3 [ColorScheme] derived from [LaPlaceDesignTokens].
 */
fun buildLaPlaceColorScheme(tokens: LaPlaceDesignTokens): ColorScheme {
    if (tokens.isEInk) {
        return lightColorScheme(
            primary = tokens.accent,
            onPrimary = tokens.onAccent,
            primaryContainer = tokens.accentContainer,
            onPrimaryContainer = tokens.onAccentContainer,
            secondary = tokens.textSecondary,
            onSecondary = tokens.surfaceCard,
            secondaryContainer = tokens.surfaceInset,
            onSecondaryContainer = tokens.textPrimary,
            tertiary = tokens.textPrimary,
            onTertiary = tokens.surfaceCard,
            tertiaryContainer = tokens.surfaceInset,
            onTertiaryContainer = tokens.textPrimary,
            background = tokens.surfaceCanvas,
            onBackground = tokens.textPrimary,
            surface = tokens.surfaceCanvas,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.surfaceInset,
            onSurfaceVariant = tokens.textSecondary,
            surfaceTint = Color.Transparent,
            inverseSurface = tokens.textPrimary,
            inverseOnSurface = tokens.surfaceCanvas,
            inversePrimary = tokens.surfaceCanvas,
            outline = tokens.hairline,
            outlineVariant = tokens.hairline,
            scrim = Color(0x66000000),
            error = tokens.danger,
            onError = tokens.surfaceCard,
            errorContainer = tokens.surfaceInset,
            onErrorContainer = tokens.textPrimary,
            surfaceBright = tokens.surfaceCard,
            surfaceDim = tokens.surfaceCanvas,
            surfaceContainerLowest = tokens.surfaceCard,
            surfaceContainerLow = tokens.surfaceCard,
            surfaceContainer = tokens.surfaceCard,
            surfaceContainerHigh = Color(0xFFF4F4F4),
            surfaceContainerHighest = Color(0xFFEAEAEA)
        )
    }

    return if (tokens.isDark) {
        val containerLowest = if (tokens.isOled) Color(0xFF000000) else Color(0xFF0C0E13)
        val containerLow = if (tokens.isOled) Color(0xFF101216) else Color(0xFF181B22)
        val containerDefault = if (tokens.isOled) Color(0xFF15181E) else Color(0xFF1E222B)
        val containerHigh = if (tokens.isOled) Color(0xFF1D212B) else Color(0xFF252A36)
        val containerHighest = if (tokens.isOled) Color(0xFF252934) else Color(0xFF2E3443)

        darkColorScheme(
            primary = tokens.accent,
            onPrimary = tokens.onAccent,
            primaryContainer = tokens.accentContainer,
            onPrimaryContainer = tokens.onAccentContainer,
            secondary = tokens.accentSecondary,
            onSecondary = tokens.onAccent,
            secondaryContainer = tokens.accentContainer,
            onSecondaryContainer = tokens.onAccentContainer,
            tertiary = tokens.info,
            onTertiary = Color(0xFF0A101A),
            tertiaryContainer = lerp(tokens.surfaceCard, tokens.info, 0.22f),
            onTertiaryContainer = lerp(tokens.info, Color.White, 0.70f),
            background = tokens.surfaceCanvas,
            onBackground = tokens.textPrimary,
            surface = tokens.surfaceCanvas,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.surfaceInset,
            onSurfaceVariant = tokens.textSecondary,
            surfaceTint = Color.Transparent,
            inverseSurface = Color(0xFFEEF0F6),
            inverseOnSurface = Color(0xFF181B22),
            inversePrimary = lerp(tokens.accent, Color(0xFF111318), 0.42f),
            outline = Color(0xFF8C93A4),
            outlineVariant = tokens.hairline,
            scrim = Color(0xA3000000),
            error = tokens.danger,
            onError = Color(0xFF280709),
            errorContainer = lerp(tokens.surfaceCard, tokens.danger, 0.24f),
            onErrorContainer = lerp(tokens.danger, Color.White, 0.72f),
            surfaceBright = if (tokens.isOled) Color(0xFF252934) else Color(0xFF333949),
            surfaceDim = if (tokens.isOled) Color(0xFF000000) else Color(0xFF0B0D11),
            surfaceContainerLowest = containerLowest,
            surfaceContainerLow = containerLow,
            surfaceContainer = containerDefault,
            surfaceContainerHigh = containerHigh,
            surfaceContainerHighest = containerHighest
        )
    } else {
        lightColorScheme(
            primary = tokens.accent,
            onPrimary = tokens.onAccent,
            primaryContainer = tokens.accentContainer,
            onPrimaryContainer = tokens.onAccentContainer,
            secondary = tokens.accentSecondary,
            onSecondary = tokens.onAccent,
            secondaryContainer = tokens.accentContainer,
            onSecondaryContainer = tokens.onAccentContainer,
            tertiary = tokens.info,
            onTertiary = Color.White,
            tertiaryContainer = lerp(Color.White, tokens.info, 0.14f),
            onTertiaryContainer = lerp(tokens.info, Color(0xFF101828), 0.35f),
            background = tokens.surfaceCanvas,
            onBackground = tokens.textPrimary,
            surface = tokens.surfaceCanvas,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.surfaceInset,
            onSurfaceVariant = tokens.textSecondary,
            surfaceTint = Color.Transparent,
            inverseSurface = Color(0xFF1E222B),
            inverseOnSurface = Color(0xFFF4F6F9),
            inversePrimary = lerp(tokens.accent, Color.White, 0.48f),
            outline = Color(0xFF7B8294),
            outlineVariant = tokens.hairline,
            scrim = Color(0x6B111318),
            error = tokens.danger,
            onError = Color.White,
            errorContainer = lerp(Color.White, tokens.danger, 0.14f),
            onErrorContainer = lerp(tokens.danger, Color(0xFF14171F), 0.42f),
            surfaceBright = Color(0xFFFFFFFF),
            surfaceDim = Color(0xFFE5E8EF),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFFAFBFD),
            surfaceContainer = Color(0xFFEEF0F4),
            surfaceContainerHigh = Color(0xFFE5E8EF),
            surfaceContainerHighest = Color(0xFFDCE0E8)
        )
    }
}

/**
 * Adapts a base accent color in HSV space so it remains crisp and legible on Light and Dark/OLED surfaces.
 */
fun adaptAccentForContrast(base: Color, isDark: Boolean): Color {
    val hsv = rgbToHsv(base.red, base.green, base.blue)
    val h = hsv[0]
    var s = hsv[1]
    var v = hsv[2]

    if (isDark) {
        // Lift dark accents (e.g. graphite, forest green) so they stay crisp on dark / OLED canvases
        if (v < 0.72f) {
            v = (v + 0.24f).coerceIn(0.68f, 0.94f)
        }
        if (s > 0.12f) {
            s = (s * 0.88f).coerceIn(0.18f, 0.86f)
        }
    } else {
        // Keep light-mode accent crisp and legible against white cards
        if (base.luminance() > 0.65f) {
            v = (v * 0.78f).coerceAtLeast(0.45f)
        }
    }
    return hsvToColor(h, s, v)
}

/**
 * Derives a hue-faithful secondary accent for gradients and subtle ambient washes.
 */
fun deriveSecondaryHueColor(accent: Color, isDark: Boolean): Color {
    val hsv = rgbToHsv(accent.red, accent.green, accent.blue)
    val h = hsv[0]
    val s = hsv[1]
    val v = hsv[2]

    // Neutral/slate accents shift subtly in brightness rather than inventing a hue
    if (s < 0.09f) {
        val nextV = if (v > 0.55f) max(0.28f, v - 0.14f) else min(0.90f, v + 0.14f)
        return hsvToColor(h, s, nextV)
    }

    val shiftedHue = (h + 16f) % 360f
    val shiftedSat = (s * 0.90f).coerceIn(0.10f, 0.95f)
    val shiftedVal = if (isDark) {
        min(0.96f, v + 0.08f)
    } else {
        if (v < 0.78f) min(0.92f, v + 0.10f) else max(0.42f, v - 0.10f)
    }
    return hsvToColor(shiftedHue, shiftedSat, shiftedVal)
}

private fun rgbToHsv(r: Float, g: Float, b: Float): FloatArray {
    val maxC = max(r, max(g, b))
    val minC = min(r, min(g, b))
    val delta = maxC - minC

    val h = when {
        delta <= 1e-5f -> 0f
        maxC == r -> 60f * (((g - b) / delta) % 6f)
        maxC == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }.let { if (it < 0f) it + 360f else it }

    val s = if (maxC <= 1e-5f) 0f else delta / maxC
    return floatArrayOf(h, s, maxC)
}

private fun hsvToColor(h: Float, s: Float, v: Float): Color {
    val hue = ((h % 360f) + 360f) % 360f
    val c = v * s
    val x = c * (1f - abs((hue / 60f) % 2f - 1f))
    val m = v - c
    val (r1, g1, b1) = when {
        hue < 60f -> Triple(c, x, 0f)
        hue < 120f -> Triple(x, c, 0f)
        hue < 180f -> Triple(0f, c, x)
        hue < 240f -> Triple(0f, x, c)
        hue < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(
        red = (r1 + m).coerceIn(0f, 1f),
        green = (g1 + m).coerceIn(0f, 1f),
        blue = (b1 + m).coerceIn(0f, 1f),
        alpha = 1f
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
