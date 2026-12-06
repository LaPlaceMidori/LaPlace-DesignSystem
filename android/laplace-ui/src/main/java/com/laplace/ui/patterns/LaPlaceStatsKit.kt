package com.laplace.ui.patterns

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.laplace.ui.components.LaPlaceCard
import com.laplace.ui.theme.LaPlaceDesignTokens
import com.laplace.ui.theme.LaPlaceRadius
import com.laplace.ui.theme.LaPlaceSpacing
import com.laplace.ui.theme.LocalLaPlaceTokens
import com.laplace.ui.theme.tabular
import kotlin.math.abs

/**
 * Shared LDS 3.0 Bento KPI metric card with tabular numerals, concise caption,
 * optional unit suffix, leading icon, and subtle trend delta indicator.
 */
@Composable
fun LaPlaceMetricCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
    icon: ImageVector? = null,
    accentColor: Color = LocalLaPlaceTokens.current.accent,
    trendDeltaPercent: Int? = null,
    onClick: (() -> Unit)? = null
) {
    val tokens = LocalLaPlaceTokens.current
    val resolvedAccent = tokens.resolveTint(accentColor)

    LaPlaceCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = PaddingValues(LaPlaceSpacing.lg)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = resolvedAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (trendDeltaPercent != null && trendDeltaPercent != 0) {
                val positive = trendDeltaPercent > 0
                val deltaColor = if (positive) {
                    tokens.resolveTint(tokens.success)
                } else {
                    tokens.textSecondary
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Icon(
                        imageVector = if (positive) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                        contentDescription = null,
                        tint = deltaColor,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "${abs(trendDeltaPercent)}%",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = deltaColor,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(LaPlaceSpacing.sm))

        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.tabular().copy(
                    fontWeight = FontWeight.Bold
                ),
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!unit.isNullOrBlank()) {
                Text(
                    text = unit,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
        }
    }
}

/**
 * Unified 5-level heatmap color ramp (`0.055 / 0.28 / 0.52 / 0.76 / 1.0`) matching Apple LDS 3.0.
 */
object LaPlaceHeatmapScale {
    private val levelAlphas = floatArrayOf(0.055f, 0.28f, 0.52f, 0.76f, 1.0f)

    /**
     * Maps a normalized `0f..1f` intensity ratio into a discrete `0..4` heatmap level.
     */
    fun levelForRatio(ratio: Float): Int = when {
        ratio <= 0f -> 0
        ratio < 0.25f -> 1
        ratio < 0.50f -> 2
        ratio < 0.75f -> 3
        else -> 4
    }

    /**
     * Maps a raw value & maximum into a discrete `0..4` heatmap level.
     */
    fun levelForValue(value: Float, maxValue: Float): Int {
        if (value <= 0f || maxValue <= 0f) return 0
        return levelForRatio((value / maxValue).coerceIn(0f, 1f))
    }

    /**
     * Resolves the LDS 3.0 cell color for discrete [level] (`0..4`), honoring Light, Dark, OLED, and E-Ink.
     */
    fun colorForLevel(
        level: Int,
        tokens: LaPlaceDesignTokens,
        accent: Color = tokens.accent
    ): Color {
        val clamped = level.coerceIn(0, 4)
        if (tokens.isEInk) {
            return when (clamped) {
                0 -> tokens.surfaceCanvas
                1 -> Color(0xFFDCDCDC)
                2 -> Color(0xFFA3A3A3)
                3 -> Color(0xFF595959)
                else -> Color(0xFF111111)
            }
        }

        if (clamped == 0) {
            return lerp(
                tokens.surfaceCard,
                tokens.textPrimary,
                if (tokens.isDark) 0.08f else 0.055f
            )
        }
        return accent.copy(alpha = levelAlphas[clamped])
    }

    /**
     * Convenience helper resolving color directly from [value] and [maxValue].
     */
    fun colorForValue(
        value: Float,
        maxValue: Float,
        tokens: LaPlaceDesignTokens,
        accent: Color = tokens.accent
    ): Color = colorForLevel(levelForValue(value, maxValue), tokens, accent)
}

/**
 * Compact 5-step heatmap legend strip (`少 [][][][][] 多`).
 */
@Composable
fun LaPlaceHeatmapLegend(
    modifier: Modifier = Modifier,
    lessLabel: String = "少",
    moreLabel: String = "多",
    accent: Color = LocalLaPlaceTokens.current.accent,
    cellSize: Dp = 10.dp
) {
    val tokens = LocalLaPlaceTokens.current
    val cellShape = RoundedCornerShape(3.dp)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = lessLabel,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textTertiary
        )
        for (level in 0..4) {
            val fill = LaPlaceHeatmapScale.colorForLevel(level, tokens, accent)
            Box(
                modifier = Modifier
                    .size(cellSize)
                    .clip(cellShape)
                    .background(fill)
                    .then(
                        if (tokens.isEInk) {
                            Modifier.border(0.75.dp, tokens.hairline, cellShape)
                        } else {
                            Modifier
                        }
                    )
            )
        }
        Text(
            text = moreLabel,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textTertiary
        )
    }
}

/**
 * Single bar datum for [LaPlaceCompactBarChart].
 */
@Immutable
data class LaPlaceBarDatum(
    val id: String,
    val label: String,
    val value: Float,
    val valueText: String = ""
)

/**
 * Clean LDS 3.0 rounded bar chart for 7-day / weekly / monthly statistics cards.
 */
@Composable
fun LaPlaceCompactBarChart(
    bars: List<LaPlaceBarDatum>,
    modifier: Modifier = Modifier,
    barHeight: Dp = 92.dp,
    barWidth: Dp = 20.dp,
    selectedBarId: String? = null,
    onSelectBar: ((String) -> Unit)? = null,
    accent: Color = LocalLaPlaceTokens.current.accent
) {
    val tokens = LocalLaPlaceTokens.current
    val maxVal = (bars.maxOfOrNull { it.value } ?: 0f).coerceAtLeast(1f)
    val barShape = RoundedCornerShape(topStart = LaPlaceRadius.Xs, topEnd = LaPlaceRadius.Xs)
    val resolvedAccent = tokens.resolveTint(accent)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        bars.forEach { datum ->
            val ratio = (datum.value / maxVal).coerceIn(0f, 1f)
            val isSelected = selectedBarId != null && selectedBarId == datum.id
            val barColor = when {
                datum.value <= 0f -> if (tokens.isEInk) tokens.surfaceInset else tokens.surfaceInset
                selectedBarId == null || isSelected -> resolvedAccent
                else -> resolvedAccent.copy(alpha = 0.35f)
            }

            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(LaPlaceRadius.Chip))
                    .then(
                        if (onSelectBar != null) {
                            Modifier.clickable { onSelectBar(datum.id) }
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                if (datum.valueText.isNotBlank()) {
                    Text(
                        text = datum.valueText,
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = if (isSelected) tokens.textPrimary else tokens.textTertiary,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }

                Box(
                    modifier = Modifier.height(barHeight),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    val computedHeight = if (datum.value <= 0f) {
                        4.dp
                    } else {
                        maxOf(6.dp, barHeight * ratio)
                    }
                    Box(
                        modifier = Modifier
                            .width(barWidth)
                            .height(computedHeight)
                            .clip(barShape)
                            .background(barColor)
                            .then(
                                if (tokens.isEInk && datum.value > 0f) {
                                    Modifier.border(1.dp, tokens.hairline, barShape)
                                } else {
                                    Modifier
                                }
                            )
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = datum.label,
                    style = MaterialTheme.typography.labelSmall.tabular().copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = if (isSelected) tokens.textPrimary else tokens.textSecondary,
                    maxLines = 1
                )
            }
        }
    }
}
