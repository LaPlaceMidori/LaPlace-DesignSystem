package com.laplace.ui.theme

import androidx.compose.ui.graphics.Color
import java.util.Locale
import kotlin.math.roundToInt

private val DefaultFallbackColor: Color
    get() = LaPlacePalettes.accentPresets.first().color

/**
 * Normalizes a hex string (`#RRGGBB`, `RRGGBB`, `#AARRGGBB`, `AARRGGBB`, `0xRRGGBB`, `#RGB`)
 * into an uppercase 6-char `RRGGBB` string.
 */
fun normalizeHexColor(
    hex: String?,
    fallbackHex: String = LaPlacePalettes.DEFAULT_ACCENT_HEX
): String {
    val cleaned = hex.orEmpty()
        .trim()
        .removePrefix("#")
        .removePrefix("0x")
        .removePrefix("0X")
        .uppercase(Locale.US)

    return when (cleaned.length) {
        3 -> if (cleaned.all { it in '0'..'9' || it in 'A'..'F' }) {
            buildString(6) {
                for (ch in cleaned) {
                    append(ch)
                    append(ch)
                }
            }
        } else {
            fallbackHex
        }

        6 -> if (cleaned.all { it in '0'..'9' || it in 'A'..'F' }) cleaned else fallbackHex
        8 -> {
            val rgb = cleaned.takeLast(6)
            if (rgb.all { it in '0'..'9' || it in 'A'..'F' }) rgb else fallbackHex
        }

        else -> fallbackHex
    }
}

/**
 * Parses a hex string (`#RRGGBB`, `RRGGBB`, `#AARRGGBB`, `AARRGGBB`, `0xRRGGBB`, `#RGB`)
 * into a Compose [Color].
 */
fun parseHexColor(
    hex: String?,
    fallback: Color = DefaultFallbackColor
): Color {
    val cleaned = hex.orEmpty()
        .trim()
        .removePrefix("#")
        .removePrefix("0x")
        .removePrefix("0X")

    if (cleaned.isEmpty()) return fallback

    val expanded = if (cleaned.length == 3) {
        buildString(6) {
            for (ch in cleaned) {
                append(ch)
                append(ch)
            }
        }
    } else {
        cleaned
    }

    val value = expanded.toLongOrNull(16) ?: return fallback
    return when (expanded.length) {
        6 -> {
            val r = ((value shr 16) and 0xFF).toInt()
            val g = ((value shr 8) and 0xFF).toInt()
            val b = (value and 0xFF).toInt()
            Color(red = r, green = g, blue = b, alpha = 255)
        }

        8 -> {
            val a = ((value shr 24) and 0xFF).toInt()
            val r = ((value shr 16) and 0xFF).toInt()
            val g = ((value shr 8) and 0xFF).toInt()
            val b = (value and 0xFF).toInt()
            Color(red = r, green = g, blue = b, alpha = a)
        }

        else -> fallback
    }
}

/**
 * Converts a 24-bit `0xRRGGBB` integer into a Compose [Color].
 */
fun colorFromRgbInt(rgb: Int): Color {
    val sanitized = rgb and 0x00FFFFFF
    val r = (sanitized shr 16) and 0xFF
    val g = (sanitized shr 8) and 0xFF
    val b = sanitized and 0xFF
    return Color(red = r, green = g, blue = b, alpha = 255)
}

/**
 * Converts a Compose [Color] into an uppercase `#RRGGBB` (or `RRGGBB`) hex string.
 */
fun Color.toHexString(includeHash: Boolean = true): String {
    val r = (red.coerceIn(0f, 1f) * 255f).roundToInt()
    val g = (green.coerceIn(0f, 1f) * 255f).roundToInt()
    val b = (blue.coerceIn(0f, 1f) * 255f).roundToInt()
    val prefix = if (includeHash) "#" else ""
    return String.format(Locale.US, "%s%02X%02X%02X", prefix, r, g, b)
}

/**
 * Converts a Compose [Color] into a 24-bit `0xRRGGBB` integer.
 */
fun Color.toRgbInt(): Int {
    val r = (red.coerceIn(0f, 1f) * 255f).roundToInt()
    val g = (green.coerceIn(0f, 1f) * 255f).roundToInt()
    val b = (blue.coerceIn(0f, 1f) * 255f).roundToInt()
    return (r shl 16) or (g shl 8) or b
}
