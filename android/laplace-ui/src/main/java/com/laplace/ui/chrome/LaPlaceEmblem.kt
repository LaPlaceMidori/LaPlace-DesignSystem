package com.laplace.ui.chrome

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.laplace.ui.theme.LocalLaPlaceTokens

/**
 * Rendering styles for [LaPlaceEmblem].
 */
enum class LaPlaceEmblemStyle {
    /** Luminous layered 6-petal LaPlace brand rosette with warm accent core petals. */
    BRAND,

    /** Single-tone 6-petal rosette for headers, watermarks, and E-Ink displays. */
    MONOCHROME
}

/**
 * Vector Compose Canvas rendering the LaPlace master 6-petal rosette emblem
 * for About screens, navigation drawer headers, and suite switcher branding.
 */
@Composable
fun LaPlaceEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    style: LaPlaceEmblemStyle = LaPlaceEmblemStyle.BRAND,
    tint: Color = LocalLaPlaceTokens.current.accent,
    showContainer: Boolean = false,
    containerBrush: Brush? = null
) {
    val tokens = LocalLaPlaceTokens.current
    val effectiveStyle = if (tokens.isEInk) LaPlaceEmblemStyle.MONOCHROME else style

    if (showContainer) {
        val cornerRadius = size * 0.24f
        val shape = RoundedCornerShape(cornerRadius)
        val resolvedBgBrush = when {
            tokens.isEInk -> SolidColor(tokens.surfaceCanvas)
            containerBrush != null -> containerBrush
            else -> Brush.linearGradient(
                listOf(
                    lerp(tint, Color.White, 0.16f),
                    tint,
                    lerp(tint, Color(0xFF0E1124), 0.34f)
                )
            )
        }
        val rosetteTint = if (tokens.isEInk) tokens.textPrimary else Color.White

        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(resolvedBgBrush)
                .then(
                    if (tokens.isEInk) {
                        Modifier.border(1.25.dp, tokens.hairline, shape)
                    } else {
                        Modifier
                    }
                )
                .padding(size * 0.15f),
            contentAlignment = Alignment.Center
        ) {
            RosetteCanvas(
                style = effectiveStyle,
                primaryColor = rosetteTint,
                onDarkContainer = !tokens.isEInk,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        RosetteCanvas(
            style = effectiveStyle,
            primaryColor = if (tokens.isEInk) tokens.textPrimary else tint,
            onDarkContainer = false,
            modifier = modifier.size(size)
        )
    }
}

@Composable
private fun RosetteCanvas(
    style: LaPlaceEmblemStyle,
    primaryColor: Color,
    onDarkContainer: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val radius = size.minDimension * 0.48f
        val baseOffset = radius * 0.042f
        val halfWidth = radius * 0.205f

        val outerPetal = createPetalPath(
            cx = cx,
            cy = cy,
            innerOffset = baseOffset,
            outerRadius = radius,
            halfWidth = halfWidth
        )
        val innerPetal = createPetalPath(
            cx = cx,
            cy = cy,
            innerOffset = baseOffset,
            outerRadius = radius * 0.48f,
            halfWidth = halfWidth * 0.46f
        )

        when (style) {
            LaPlaceEmblemStyle.MONOCHROME -> {
                for (i in 0 until 6) {
                    val alpha = if (i % 2 == 0) 1f else 0.55f
                    rotate(degrees = i * 60f, pivot = Offset(cx, cy)) {
                        drawPath(
                            path = outerPetal,
                            color = primaryColor.copy(alpha = alpha)
                        )
                    }
                }
            }

            LaPlaceEmblemStyle.BRAND -> {
                val secondaryBrush = if (onDarkContainer) {
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFE1F5DE).copy(alpha = 0.92f),
                            Color(0xFFE1F5DE).copy(alpha = 0.28f)
                        ),
                        startY = cy - radius,
                        endY = cy - baseOffset
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.62f),
                            primaryColor.copy(alpha = 0.18f)
                        ),
                        startY = cy - radius,
                        endY = cy - baseOffset
                    )
                }

                val primaryBrush = if (onDarkContainer) {
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFFFFFFF),
                            Color(0xFFFEFDFC),
                            Color(0xFFE6DCC8)
                        ),
                        startY = cy - radius,
                        endY = cy - baseOffset
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(
                            lerp(primaryColor, Color.White, 0.22f),
                            primaryColor,
                            lerp(primaryColor, Color(0xFF14171F), 0.18f)
                        ),
                        startY = cy - radius,
                        endY = cy - baseOffset
                    )
                }

                val warmCoreBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFFAF75).copy(alpha = if (onDarkContainer) 0.92f else 0.72f),
                        Color(0xFFFFAF75).copy(alpha = 0f)
                    ),
                    startY = cy - radius * 0.48f,
                    endY = cy - baseOffset
                )

                // Secondary alternating petals (60°, 180°, 300°) drawn underneath
                for (angle in listOf(60f, 180f, 300f)) {
                    rotate(degrees = angle, pivot = Offset(cx, cy)) {
                        drawPath(path = outerPetal, brush = secondaryBrush)
                    }
                }

                // Primary luminous petals (0°, 120°, 240°) with subtle warm center accent
                for (angle in listOf(0f, 120f, 240f)) {
                    rotate(degrees = angle, pivot = Offset(cx, cy)) {
                        drawPath(path = outerPetal, brush = primaryBrush)
                        drawPath(path = innerPetal, brush = warmCoreBrush)
                    }
                }
            }
        }
    }
}

private fun DrawScope.createPetalPath(
    cx: Float,
    cy: Float,
    innerOffset: Float,
    outerRadius: Float,
    halfWidth: Float
): Path {
    val baseY = cy - innerOffset
    val tipY = cy - outerRadius
    val midY = (baseY + tipY) * 0.5f
    val ctrlDy = (baseY - tipY) * 0.26f

    return Path().apply {
        moveTo(cx, baseY)
        cubicTo(
            cx + halfWidth * 0.62f, baseY - ctrlDy,
            cx + halfWidth, midY + ctrlDy * 0.72f,
            cx + halfWidth, midY
        )
        cubicTo(
            cx + halfWidth, midY - ctrlDy * 0.72f,
            cx + halfWidth * 0.62f, tipY + ctrlDy,
            cx, tipY
        )
        cubicTo(
            cx - halfWidth * 0.62f, tipY + ctrlDy,
            cx - halfWidth, midY - ctrlDy * 0.72f,
            cx - halfWidth, midY
        )
        cubicTo(
            cx - halfWidth, midY + ctrlDy * 0.72f,
            cx - halfWidth * 0.62f, baseY - ctrlDy,
            cx, baseY
        )
        close()
    }
}
