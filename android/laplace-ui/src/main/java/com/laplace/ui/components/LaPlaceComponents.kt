package com.laplace.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.laplace.ui.theme.LaPlacePalettes
import com.laplace.ui.theme.LaPlaceRadius
import com.laplace.ui.theme.LaPlaceSpacing
import com.laplace.ui.theme.LocalLaPlaceTokens
import com.laplace.ui.theme.normalizeHexColor
import com.laplace.ui.theme.parseHexColor
import com.laplace.ui.theme.tabular
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Clean Material 3 tonal card.
 * Relies on LDS 3.0 tonal surface hierarchy with zero forced borders in Light/Dark/OLED,
 * and renders a crisp 1.25dp ink frame in E-Ink mode (unless [border] is explicitly supplied).
 */
@Composable
fun LaPlaceCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = LocalLaPlaceTokens.current.surfaceCard,
    contentColor: Color = LocalLaPlaceTokens.current.textPrimary,
    shape: Shape = RoundedCornerShape(LaPlaceRadius.Card),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = PaddingValues(LaPlaceSpacing.lg),
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalLaPlaceTokens.current
    val resolvedBorder = border ?: if (tokens.isEInk) {
        BorderStroke(width = 1.25.dp, color = tokens.hairline)
    } else {
        null
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = containerColor,
            contentColor = contentColor,
            border = resolvedBorder,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content
            )
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            contentColor = contentColor,
            border = resolvedBorder,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content
            )
        }
    }
}

/**
 * Hairline divider honoring Light/Dark subtle dividers (0.6dp) and E-Ink 1.25dp solid ink rules.
 */
@Composable
fun LaPlaceDivider(
    modifier: Modifier = Modifier,
    color: Color = LocalLaPlaceTokens.current.hairline
) {
    val tokens = LocalLaPlaceTokens.current
    HorizontalDivider(
        modifier = modifier,
        thickness = if (tokens.isEInk) 1.25.dp else 0.6.dp,
        color = color
    )
}

/**
 * Clean rounded horizontal progress bar using the dynamic user accent and zero stop-indicator dots.
 */
@Composable
fun LaPlaceProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 4.dp,
    color: Color = LocalLaPlaceTokens.current.accent,
    trackColor: Color = LocalLaPlaceTokens.current.surfaceInset
) {
    val tokens = LocalLaPlaceTokens.current
    val clamped = progress.coerceIn(0f, 1f)
    LinearProgressIndicator(
        progress = { clamped },
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .then(
                if (tokens.isEInk) {
                    Modifier.border(1.dp, tokens.hairline, CircleShape)
                } else {
                    Modifier
                }
            ),
        color = color,
        trackColor = if (tokens.isEInk) tokens.surfaceCanvas else trackColor,
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
        drawStopIndicator = {}
    )
}

/**
 * Native Material 3 accent section title (`14sp Medium`, aligned with list content).
 */
@Composable
fun LaPlaceSectionLabel(
    title: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLaPlaceTokens.current
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = tokens.accent,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp)
    )
}

/**
 * Native Android 15 Material 3 list row (56dp single-line / 72dp two-line).
 * Full-bleed with default press ripple, zero card wrapper, and zero persistent selection fill.
 */
@Composable
fun LaPlaceListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    destructive: Boolean = false
) {
    val tokens = LocalLaPlaceTokens.current
    val hasSubtitle = !subtitle.isNullOrBlank()
    val minHeight = if (hasSubtitle) 72.dp else 56.dp
    val titleColor = when {
        !enabled -> tokens.textTertiary
        destructive -> tokens.resolveTint(tokens.danger)
        else -> tokens.textPrimary
    }
    val leadingTint = when {
        !enabled -> tokens.textTertiary
        destructive -> tokens.resolveTint(tokens.danger)
        else -> tokens.textSecondary
    }
    val subtitleColor = if (enabled) tokens.textSecondary else tokens.textTertiary

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .then(
                if (onClick != null) {
                    Modifier.clickable(enabled = enabled, onClick = onClick)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (leading != null) {
            CompositionLocalProvider(LocalContentColor provides leadingTint) {
                Box(contentAlignment = Alignment.Center) {
                    leading()
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (hasSubtitle) {
                Text(
                    text = subtitle.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (trailing != null) {
            CompositionLocalProvider(LocalContentColor provides subtitleColor) {
                Box(contentAlignment = Alignment.CenterEnd) {
                    trailing()
                }
            }
        }
    }
}

/**
 * Full-row toggleable Material 3 Switch row (56dp single-line / 72dp two-line).
 * Uses clean M3 [Switch] without noisy checkmark glyphs and native row ripple feedback.
 */
@Composable
fun LaPlaceSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    enabled: Boolean = true
) {
    val tokens = LocalLaPlaceTokens.current
    val hasSubtitle = !subtitle.isNullOrBlank()
    val minHeight = if (hasSubtitle) 72.dp else 56.dp
    val titleColor = if (enabled) tokens.textPrimary else tokens.textTertiary
    val secondaryColor = if (enabled) tokens.textSecondary else tokens.textTertiary

    val switchColors = SwitchDefaults.colors(
        checkedThumbColor = tokens.onAccent,
        checkedTrackColor = tokens.accent,
        checkedBorderColor = tokens.accent,
        uncheckedThumbColor = if (tokens.isEInk) tokens.textPrimary else MaterialTheme.colorScheme.outline,
        uncheckedTrackColor = if (tokens.isEInk) tokens.surfaceCanvas else MaterialTheme.colorScheme.surfaceContainerHighest,
        uncheckedBorderColor = if (tokens.isEInk) tokens.hairline else MaterialTheme.colorScheme.outline,
        disabledCheckedThumbColor = tokens.surfaceCanvas,
        disabledCheckedTrackColor = tokens.textTertiary.copy(alpha = 0.45f),
        disabledCheckedBorderColor = Color.Transparent,
        disabledUncheckedThumbColor = tokens.textTertiary,
        disabledUncheckedTrackColor = tokens.surfaceInset,
        disabledUncheckedBorderColor = tokens.hairline
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (leading != null) {
            CompositionLocalProvider(LocalContentColor provides secondaryColor) {
                Box(contentAlignment = Alignment.Center) {
                    leading()
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (hasSubtitle) {
                Text(
                    text = subtitle.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = secondaryColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            thumbContent = null,
            colors = switchColors
        )
    }
}

/**
 * 40dp circular tonal icon badge for Settings Home rows and detail actions.
 * Automatically switches to a crisp bordered monochrome outline in E-Ink mode.
 */
@Composable
fun LaPlaceCircleIconBadge(
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp
) {
    val tokens = LocalLaPlaceTokens.current
    val resolvedBg = if (tokens.isEInk) tokens.surfaceCanvas else containerColor
    val resolvedFg = if (tokens.isEInk) tokens.textPrimary else contentColor

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(resolvedBg)
            .then(
                if (tokens.isEInk) {
                    Modifier.border(1.25.dp, tokens.hairline, CircleShape)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = resolvedFg,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Primary high-emphasis LDS 3.0 action button (min 48dp touch target, zero forced drop shadow).
 */
@Composable
fun LaPlacePrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    destructive: Boolean = false,
    shape: Shape = RoundedCornerShape(LaPlaceRadius.Control),
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
) {
    val tokens = LocalLaPlaceTokens.current
    val containerColor = if (destructive) tokens.resolveTint(tokens.danger) else tokens.accent
    val contentColor = if (destructive && !tokens.isEInk) {
        if (containerColor.luminance() > 0.54f) Color(0xFF101114) else Color.White
    } else {
        tokens.onAccent
    }

    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        enabled = enabled && !loading,
        shape = shape,
        contentPadding = contentPadding,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = tokens.surfaceInset,
            disabledContentColor = tokens.textTertiary
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            hoveredElevation = 0.dp,
            focusedElevation = 0.dp,
            disabledElevation = 0.dp
        )
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = contentColor,
                strokeWidth = 2.dp
            )
            Spacer(modifier = Modifier.width(LaPlaceSpacing.sm))
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(LaPlaceSpacing.sm))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Secondary tonal LDS 3.0 button (borderless in Light/Dark/OLED, 1.25dp ink frame in E-Ink).
 */
@Composable
fun LaPlaceSecondaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    destructive: Boolean = false,
    shape: Shape = RoundedCornerShape(LaPlaceRadius.Control),
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
) {
    val tokens = LocalLaPlaceTokens.current
    val bgColor = when {
        tokens.isEInk -> tokens.surfaceCanvas
        destructive -> tokens.danger.copy(alpha = if (tokens.isDark) 0.18f else 0.11f)
        else -> tokens.accentContainer
    }
    val fgColor = when {
        !enabled -> tokens.textTertiary
        tokens.isEInk -> tokens.textPrimary
        destructive -> tokens.danger
        else -> tokens.onAccentContainer
    }
    val border = if (tokens.isEInk) BorderStroke(1.25.dp, tokens.hairline) else null

    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = shape,
        color = if (enabled) bgColor else tokens.surfaceInset,
        contentColor = fgColor,
        border = border,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(LaPlaceSpacing.sm))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Clean tonal pill search bar (`>= 48dp` height, zero hard border in Light/Dark/OLED,
 * 1.25dp crisp frame in E-Ink).
 */
@Composable
fun LaPlaceSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "搜索",
    onSearch: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val tokens = LocalLaPlaceTokens.current
    val barShape = CircleShape
    val bgColor = if (tokens.isEInk) tokens.surfaceCanvas else tokens.surfaceInset
    val border = if (tokens.isEInk) BorderStroke(1.25.dp, tokens.hairline) else null

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        shape = barShape,
        color = bgColor,
        contentColor = tokens.textPrimary,
        border = border,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LaPlaceSpacing.sm)
        ) {
            if (leading != null) {
                leading()
            } else {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = tokens.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = tokens.textTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = tokens.textPrimary),
                    cursorBrush = SolidColor(tokens.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = { onSearch?.invoke() }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (focusRequester != null) {
                                Modifier.focusRequester(focusRequester)
                            } else {
                                Modifier
                            }
                        )
                )
            }

            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "清除",
                        tint = tokens.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (trailing != null) {
                trailing()
            }
        }
    }
}

/**
 * Native Material 3 [ModalBottomSheet] with 28dp top corners, drag handle, tonal surface,
 * optional concise 20sp title, and proper navigation-bar inset handling.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaPlaceModalSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalLaPlaceTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetShape = RoundedCornerShape(topStart = LaPlaceRadius.Sheet, topEnd = LaPlaceRadius.Sheet)
    val containerColor = if (tokens.isEInk) {
        tokens.surfaceCanvas
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        modifier = modifier.then(
            if (tokens.isEInk) {
                Modifier.border(1.25.dp, tokens.hairline, sheetShape)
            } else {
                Modifier
            }
        ),
        shape = sheetShape,
        containerColor = containerColor,
        contentColor = tokens.textPrimary,
        tonalElevation = 0.dp,
        scrimColor = MaterialTheme.colorScheme.scrim,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = if (tokens.isEInk) tokens.textPrimary else tokens.textSecondary.copy(alpha = 0.40f)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
        ) {
            if (!title.isNullOrBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 12.dp)
                )
            }
            content()
        }
    }
}

/**
 * 52dp native bottom-sheet action row (24dp leading icon + concise label + optional trailing text).
 */
@Composable
fun LaPlaceSheetActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    destructive: Boolean = false,
    trailingText: String? = null
) {
    val tokens = LocalLaPlaceTokens.current
    val fgColor = if (destructive) tokens.resolveTint(tokens.danger) else tokens.textPrimary
    val iconColor = if (destructive) tokens.resolveTint(tokens.danger) else tokens.textSecondary

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Pixel-style Material 3 single-choice radio dialog with 52dp radio rows.
 * Selecting an option invokes [onSelect] and dismisses immediately via [onDismiss].
 */
@Composable
fun <T> LaPlaceRadioDialog(
    title: String,
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalLaPlaceTokens.current
    val dialogShape = RoundedCornerShape(LaPlaceRadius.Sheet)
    val containerColor = if (tokens.isEInk) {
        tokens.surfaceCanvas
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = if (tokens.isEInk) {
            Modifier.border(1.25.dp, tokens.hairline, dialogShape)
        } else {
            Modifier
        },
        shape = dialogShape,
        containerColor = containerColor,
        titleContentColor = tokens.textPrimary,
        textContentColor = tokens.textPrimary,
        tonalElevation = 0.dp,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Normal),
                color = tokens.textPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                options.forEach { option ->
                    val isSelected = option == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(LaPlaceRadius.Control))
                            .selectable(
                                selected = isSelected,
                                role = Role.RadioButton,
                                onClick = {
                                    onSelect(option)
                                    onDismiss()
                                }
                            )
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(
                                selectedColor = tokens.accent,
                                unselectedColor = tokens.textSecondary
                            )
                        )
                        Text(
                            text = labelOf(option),
                            style = MaterialTheme.typography.bodyLarge,
                            color = tokens.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "取消",
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.accent
                )
            }
        }
    )
}

/**
 * Minimal Material 3 confirmation [AlertDialog].
 * Invokes [onConfirm] when confirmed and [onDismiss] on cancel or outside tap.
 */
@Composable
fun LaPlaceConfirmDialog(
    title: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    message: String? = null,
    cancelLabel: String = "取消",
    destructive: Boolean = false
) {
    val tokens = LocalLaPlaceTokens.current
    val dialogShape = RoundedCornerShape(LaPlaceRadius.Sheet)
    val containerColor = if (tokens.isEInk) {
        tokens.surfaceCanvas
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val confirmColor = if (destructive) tokens.resolveTint(tokens.danger) else tokens.accent

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = if (tokens.isEInk) {
            Modifier.border(1.25.dp, tokens.hairline, dialogShape)
        } else {
            Modifier
        },
        shape = dialogShape,
        containerColor = containerColor,
        titleContentColor = tokens.textPrimary,
        textContentColor = tokens.textSecondary,
        tonalElevation = 0.dp,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = tokens.textPrimary
            )
        },
        text = if (!message.isNullOrBlank()) {
            {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary
                )
            }
        } else {
            null
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = cancelLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.textSecondary
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = confirmLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = confirmColor
                )
            }
        }
    )
}

/**
 * Minimal v2 icon-ends slider with zero permanent numeric readout and strictly tickless track (`steps = 0`).
 * Optional [step] snapping is computed purely in software.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaPlaceIconSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    leadingIcon: ImageVector,
    trailingIcon: ImageVector,
    modifier: Modifier = Modifier,
    step: Float = 0f,
    onValueChangeFinished: (() -> Unit)? = null,
    enabled: Boolean = true
) {
    val tokens = LocalLaPlaceTokens.current
    val clampedValue = value.coerceIn(valueRange.start, valueRange.endInclusive)
    val iconTint = if (enabled) tokens.textSecondary else tokens.textTertiary
    val sliderColors = SliderDefaults.colors(
        thumbColor = tokens.accent,
        activeTrackColor = tokens.accent,
        inactiveTrackColor = if (tokens.isEInk) {
            tokens.hairline.copy(alpha = 0.25f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        activeTickColor = Color.Transparent,
        inactiveTickColor = Color.Transparent,
        disabledThumbColor = tokens.textTertiary,
        disabledActiveTrackColor = tokens.textTertiary,
        disabledInactiveTrackColor = tokens.surfaceInset
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = leadingIcon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(18.dp)
        )

        Slider(
            value = clampedValue,
            onValueChange = { raw ->
                val bounded = raw.coerceIn(valueRange.start, valueRange.endInclusive)
                val snapped = if (step > 0f) {
                    val count = ((bounded - valueRange.start) / step).roundToInt()
                    val candidate = valueRange.start + count * step
                    candidate.coerceIn(valueRange.start, valueRange.endInclusive)
                } else {
                    bounded
                }
                if (abs(snapped - clampedValue) > 1e-5f || step <= 0f) {
                    onValueChange(snapped)
                }
            },
            modifier = Modifier.weight(1f),
            enabled = enabled,
            valueRange = valueRange,
            steps = 0,
            onValueChangeFinished = onValueChangeFinished,
            colors = sliderColors,
            track = { sliderState ->
                SliderDefaults.Track(
                    sliderState = sliderState,
                    enabled = enabled,
                    colors = sliderColors,
                    drawStopIndicator = null,
                    drawTick = { _, _ -> },
                    thumbTrackGapSize = 4.dp,
                    trackInsideCornerSize = 2.dp
                )
            }
        )

        Icon(
            imageVector = trailingIcon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(24.dp)
        )
    }
}

/**
 * Clean Material 3 section heading with optional icon, subtitle, and trailing action.
 */
@Composable
fun LaPlaceSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val tokens = LocalLaPlaceTokens.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = LaPlaceSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LaPlaceSpacing.sm)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tokens.accent,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

/**
 * Pixel-aligned, strictly tickless slider row:
 * `[Fixed-width label] — [Full-width tickless M3 slider (steps = 0)] — [Fixed-width tabular value]`.
 *
 * Step snapping is performed in software inside [onValueChange] so Material 3 NEVER renders
 * distracting tick-mark dots along the track.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaPlaceSliderRow(
    title: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    step: Float = 0f,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onValueChangeFinished: (() -> Unit)? = null,
    enabled: Boolean = true,
    labelWidth: Dp = 84.dp,
    valueWidth: Dp = 58.dp
) {
    val tokens = LocalLaPlaceTokens.current
    val clampedValue = value.coerceIn(valueRange.start, valueRange.endInclusive)
    val sliderColors = SliderDefaults.colors(
        thumbColor = tokens.accent,
        activeTrackColor = tokens.accent,
        inactiveTrackColor = if (tokens.isEInk) {
            tokens.hairline.copy(alpha = 0.25f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        activeTickColor = Color.Transparent,
        inactiveTickColor = Color.Transparent,
        disabledThumbColor = tokens.textTertiary,
        disabledActiveTrackColor = tokens.textTertiary,
        disabledInactiveTrackColor = tokens.surfaceInset
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LaPlaceSpacing.sm)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = if (enabled) tokens.textPrimary else tokens.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(labelWidth)
        )

        Slider(
            value = clampedValue,
            onValueChange = { raw ->
                val bounded = raw.coerceIn(valueRange.start, valueRange.endInclusive)
                val snapped = if (step > 0f) {
                    val count = ((bounded - valueRange.start) / step).roundToInt()
                    val candidate = valueRange.start + count * step
                    candidate.coerceIn(valueRange.start, valueRange.endInclusive)
                } else {
                    bounded
                }
                if (abs(snapped - clampedValue) > 1e-5f || step <= 0f) {
                    onValueChange(snapped)
                }
            },
            modifier = Modifier.weight(1f),
            enabled = enabled,
            valueRange = valueRange,
            steps = 0,
            onValueChangeFinished = onValueChangeFinished,
            colors = sliderColors,
            track = { sliderState ->
                SliderDefaults.Track(
                    sliderState = sliderState,
                    enabled = enabled,
                    colors = sliderColors,
                    drawStopIndicator = null,
                    drawTick = { _, _ -> },
                    thumbTrackGapSize = 4.dp,
                    trackInsideCornerSize = 2.dp
                )
            }
        )

        Box(
            modifier = Modifier.width(valueWidth),
            contentAlignment = Alignment.CenterEnd
        ) {
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = if (enabled) tokens.textSecondary else tokens.textTertiary,
                textAlign = TextAlign.End,
                maxLines = 1
            )
        }
    }
}

/**
 * Convenience [Double] overload of [LaPlaceSliderRow].
 */
@Composable
fun LaPlaceSliderRow(
    title: String,
    valueText: String,
    value: Double,
    valueRange: ClosedFloatingPointRange<Double>,
    step: Double = 0.0,
    onValueChange: (Double) -> Unit,
    modifier: Modifier = Modifier,
    onValueChangeFinished: (() -> Unit)? = null,
    enabled: Boolean = true,
    labelWidth: Dp = 84.dp,
    valueWidth: Dp = 58.dp
) {
    LaPlaceSliderRow(
        title = title,
        valueText = valueText,
        value = value.toFloat(),
        valueRange = valueRange.start.toFloat()..valueRange.endInclusive.toFloat(),
        step = step.toFloat(),
        onValueChange = { next ->
            val asDouble = next.toDouble()
            val cleaned = if (step > 0.0) {
                val count = ((asDouble - valueRange.start) / step).roundToInt()
                val raw = valueRange.start + count * step
                ((raw * 10000.0).roundToInt() / 10000.0).coerceIn(valueRange.start, valueRange.endInclusive)
            } else {
                asDouble.coerceIn(valueRange.start, valueRange.endInclusive)
            }
            onValueChange(cleaned)
        },
        modifier = modifier,
        onValueChangeFinished = onValueChangeFinished,
        enabled = enabled,
        labelWidth = labelWidth,
        valueWidth = valueWidth
    )
}

/**
 * Clean Material 3 pill segmented selector with dynamic accent fill and native press feedback.
 * Zero heavy border in Light/Dark/OLED; crisp 1dp border in E-Ink mode.
 */
@Composable
fun <T> LaPlaceSegmentedRow(
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    iconOf: ((T) -> ImageVector?)? = null,
    enabled: Boolean = true
) {
    val tokens = LocalLaPlaceTokens.current
    val containerShape = CircleShape
    val itemShape = CircleShape

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(containerShape)
            .background(
                if (tokens.isEInk) {
                    tokens.surfaceCanvas
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                }
            )
            .then(
                if (tokens.isEInk) {
                    Modifier.border(width = 1.dp, color = tokens.hairline, shape = containerShape)
                } else {
                    Modifier
                }
            )
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val targetBg = if (isSelected) tokens.accent else Color.Transparent
            val targetFg = when {
                !enabled -> tokens.textTertiary
                isSelected -> tokens.onAccent
                else -> tokens.textSecondary
            }

            val animSpec = if (tokens.reduceMotion) snap<Color>() else tween(durationMillis = 160)
            val bgColor by animateColorAsState(targetValue = targetBg, animationSpec = animSpec, label = "segBg")
            val fgColor by animateColorAsState(targetValue = targetFg, animationSpec = animSpec, label = "segFg")
            val icon = iconOf?.invoke(option)

            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .clip(itemShape)
                    .background(bgColor)
                    .semantics { this.selected = isSelected }
                    .clickable(
                        enabled = enabled,
                        role = Role.RadioButton,
                        onClick = { if (!isSelected) onSelect(option) }
                    )
                    .padding(horizontal = LaPlaceSpacing.sm, vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = fgColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = labelOf(option),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = fgColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Tonal surface segmented view switcher (modernized LDS 3.0 control for View / Period / Workspace tabs).
 * Uses `LaPlaceRadius.Control` (12dp) track + `LaPlaceRadius.Chip` (8dp) raised active pill.
 */
@Composable
fun <T> LaPlaceSegmentedBar(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val tokens = LocalLaPlaceTokens.current
    val trackShape = RoundedCornerShape(LaPlaceRadius.Control)
    val thumbShape = RoundedCornerShape(LaPlaceRadius.Chip)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = trackShape,
        color = if (tokens.isEInk) tokens.surfaceCanvas else tokens.surfaceInset,
        border = if (tokens.isEInk) BorderStroke(1.25.dp, tokens.hairline) else null,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEach { (value, label) ->
                val active = value == selected
                val targetBg = when {
                    active && tokens.isEInk -> tokens.accent
                    active -> tokens.surfaceCard
                    else -> Color.Transparent
                }
                val targetFg = when {
                    !enabled -> tokens.textTertiary
                    active && tokens.isEInk -> tokens.onAccent
                    active -> tokens.textPrimary
                    else -> tokens.textSecondary
                }
                val animSpec = if (tokens.reduceMotion) snap<Color>() else tween(durationMillis = 150)
                val bgColor by animateColorAsState(targetValue = targetBg, animationSpec = animSpec, label = "segBarBg")
                val fgColor by animateColorAsState(targetValue = targetFg, animationSpec = animSpec, label = "segBarFg")

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp)
                        .clip(thumbShape)
                        .background(bgColor)
                        .semantics { this.selected = active }
                        .clickable(
                            enabled = enabled,
                            role = Role.RadioButton,
                            onClick = { if (!active) onSelect(value) }
                        )
                        .padding(horizontal = LaPlaceSpacing.sm, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = fgColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Modernized LDS 3.0 color swatch selector row (defaults to the unified 8-color [LaPlacePalettes.accentPresets]).
 * Wraps cleanly on compact screens and guarantees generous touch targets.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LaPlaceColorSwatchRow(
    selectedHex: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    colors: List<String> = LaPlacePalettes.accentPresets.map { "#${it.hex}" },
    swatchSize: Dp = 32.dp
) {
    val tokens = LocalLaPlaceTokens.current
    val normalizedSelected = remember(selectedHex) {
        LaPlacePalettes.resolveAccentKeyOrHex(selectedHex)
    }

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(LaPlaceSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(LaPlaceSpacing.sm)
    ) {
        colors.forEach { rawHex ->
            val normalizedItem = remember(rawHex) {
                normalizeHexColor(rawHex, fallbackHex = LaPlacePalettes.DEFAULT_ACCENT_HEX)
            }
            val color = remember(normalizedItem) { parseHexColor(normalizedItem) }
            val isSelected = normalizedItem.equals(normalizedSelected, ignoreCase = true)
            val checkTint = if (color.luminance() > 0.56f) Color(0xFF14171F) else Color.White

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .semantics { this.selected = isSelected }
                    .clickable(role = Role.RadioButton) { onSelect(rawHex) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(swatchSize)
                        .clip(CircleShape)
                        .background(if (tokens.isEInk) tokens.surfaceCanvas else color)
                        .then(
                            when {
                                tokens.isEInk -> Modifier.border(
                                    width = if (isSelected) 2.5.dp else 1.25.dp,
                                    color = tokens.hairline,
                                    shape = CircleShape
                                )

                                isSelected -> Modifier.border(
                                    width = 2.5.dp,
                                    color = tokens.textPrimary,
                                    shape = CircleShape
                                )

                                else -> Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "已选",
                            tint = if (tokens.isEInk) tokens.textPrimary else checkTint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Material 3 themed date picker dialog aligned with LDS 3.0 surfaces and dynamic accent.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaPlaceDatePickerDialog(
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit,
    confirmLabel: String = "确定",
    cancelLabel: String = "取消"
) {
    val tokens = LocalLaPlaceTokens.current
    val initMillis = remember(initialDate) {
        initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val state = rememberDatePickerState(initialSelectedDateMillis = initMillis)
    val dialogShape = RoundedCornerShape(LaPlaceRadius.Sheet)
    val containerColor = if (tokens.isEInk) {
        tokens.surfaceCanvas
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val pickerColors = DatePickerDefaults.colors(
        containerColor = containerColor,
        titleContentColor = tokens.textSecondary,
        headlineContentColor = tokens.textPrimary,
        weekdayContentColor = tokens.textSecondary,
        subheadContentColor = tokens.textSecondary,
        navigationContentColor = tokens.textPrimary,
        yearContentColor = tokens.textPrimary,
        currentYearContentColor = tokens.accent,
        selectedYearContentColor = tokens.onAccent,
        selectedYearContainerColor = tokens.accent,
        dayContentColor = tokens.textPrimary,
        selectedDayContentColor = tokens.onAccent,
        selectedDayContainerColor = tokens.accent,
        todayContentColor = tokens.accent,
        todayDateBorderColor = tokens.accent,
        dividerColor = tokens.hairline
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        shape = dialogShape,
        tonalElevation = 0.dp,
        colors = pickerColors,
        confirmButton = {
            TextButton(
                onClick = {
                    val ms = state.selectedDateMillis
                    val picked = if (ms != null) {
                        Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                    } else {
                        initialDate
                    }
                    onConfirm(picked)
                }
            ) {
                Text(
                    text = confirmLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = tokens.accent
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = cancelLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.textSecondary
                )
            }
        }
    ) {
        DatePicker(
            state = state,
            colors = pickerColors
        )
    }
}

/**
 * Material 3 themed time picker dialog aligned with LDS 3.0 surfaces and dynamic accent.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaPlaceTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit,
    title: String = "选择时间",
    is24Hour: Boolean = true,
    confirmLabel: String = "确定",
    cancelLabel: String = "取消"
) {
    val tokens = LocalLaPlaceTokens.current
    val state = rememberTimePickerState(
        initialHour = initialHour.coerceIn(0, 23),
        initialMinute = initialMinute.coerceIn(0, 59),
        is24Hour = is24Hour
    )
    val dialogShape = RoundedCornerShape(LaPlaceRadius.Sheet)
    val containerColor = if (tokens.isEInk) {
        tokens.surfaceCanvas
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val timeColors = TimePickerDefaults.colors(
        clockDialColor = tokens.surfaceInset,
        selectorColor = tokens.accent,
        containerColor = containerColor,
        periodSelectorBorderColor = tokens.hairline,
        clockDialSelectedContentColor = tokens.onAccent,
        clockDialUnselectedContentColor = tokens.textPrimary,
        periodSelectorSelectedContainerColor = tokens.accentContainer,
        periodSelectorUnselectedContainerColor = Color.Transparent,
        periodSelectorSelectedContentColor = tokens.onAccentContainer,
        periodSelectorUnselectedContentColor = tokens.textSecondary,
        timeSelectorSelectedContainerColor = tokens.accentContainer,
        timeSelectorUnselectedContainerColor = tokens.surfaceInset,
        timeSelectorSelectedContentColor = tokens.onAccentContainer,
        timeSelectorUnselectedContentColor = tokens.textPrimary
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = if (tokens.isEInk) {
            Modifier.border(1.25.dp, tokens.hairline, dialogShape)
        } else {
            Modifier
        },
        shape = dialogShape,
        containerColor = containerColor,
        titleContentColor = tokens.textPrimary,
        textContentColor = tokens.textPrimary,
        tonalElevation = 0.dp,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = tokens.textPrimary
            )
        },
        text = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TimePicker(
                    state = state,
                    colors = timeColors
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour, state.minute) }) {
                Text(
                    text = confirmLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = tokens.accent
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = cancelLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.textSecondary
                )
            }
        }
    )
}

/**
 * Clean Material 3 tonal display chip for formats, tags, and compact metadata.
 * Borderless in Light/Dark/OLED; crisp 1dp border in E-Ink.
 */
@Composable
fun LaPlaceChip(
    label: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    dotColor: Color? = null,
    containerColor: Color = LocalLaPlaceTokens.current.surfaceInset,
    contentColor: Color = LocalLaPlaceTokens.current.textSecondary,
    onClick: (() -> Unit)? = null
) {
    val tokens = LocalLaPlaceTokens.current
    val shape = RoundedCornerShape(LaPlaceRadius.Chip)
    val effectiveBg = if (tokens.isEInk) tokens.surfaceCanvas else containerColor
    val effectiveFg = if (tokens.isEInk) tokens.textPrimary else contentColor
    val border = if (tokens.isEInk) {
        BorderStroke(1.dp, tokens.hairline)
    } else {
        null
    }

    val contentRow: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .then(if (onClick != null) Modifier.heightIn(min = 32.dp) else Modifier)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (tokens.isEInk) tokens.textPrimary else dotColor)
                )
            }
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = effectiveFg,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = effectiveFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = effectiveBg,
            contentColor = effectiveFg,
            border = border,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            content = contentRow
        )
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = effectiveBg,
            contentColor = effectiveFg,
            border = border,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            content = contentRow
        )
    }
}

/**
 * Interactive Material 3 filter chip dynamically tinted with the user's accent color.
 * Selected state uses tonal container fill with no border; unselected uses subtle outlined frame.
 */
@Composable
fun LaPlaceFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    dotColor: Color? = null,
    count: Int? = null,
    enabled: Boolean = true
) {
    val tokens = LocalLaPlaceTokens.current
    val shape = RoundedCornerShape(LaPlaceRadius.Chip)

    val containerColor = when {
        tokens.isEInk && selected -> tokens.accent
        tokens.isEInk -> tokens.surfaceCanvas
        selected -> tokens.accentContainer
        else -> Color.Transparent
    }
    val contentColor = when {
        !enabled -> tokens.textTertiary
        tokens.isEInk && selected -> tokens.onAccent
        tokens.isEInk -> tokens.textPrimary
        selected -> tokens.onAccentContainer
        else -> tokens.textSecondary
    }
    val border = when {
        tokens.isEInk -> BorderStroke(1.25.dp, tokens.hairline)
        selected -> null
        else -> BorderStroke(1.dp, tokens.hairline)
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.semantics { this.selected = selected },
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        border = border,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 36.dp)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                tokens.isEInk && selected -> tokens.onAccent
                                tokens.isEInk -> tokens.textPrimary
                                else -> dotColor
                            }
                        )
                )
            }
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected && !tokens.isEInk) tokens.accent else contentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (count != null) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = contentColor.copy(alpha = 0.8f),
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Minimalist v2 empty / loading placeholder: subtle icon + concise title + optional single action.
 */
@Composable
fun LaPlaceEmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    isLoading: Boolean = false
) {
    val tokens = LocalLaPlaceTokens.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = LaPlaceSpacing.xl, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(32.dp),
                color = tokens.accent,
                strokeWidth = 2.5.dp
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (tokens.isEInk) tokens.textPrimary else tokens.textTertiary,
                modifier = Modifier.size(44.dp)
            )
        }

        Spacer(modifier = Modifier.height(LaPlaceSpacing.lg))

        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = if (tokens.isEInk) tokens.textPrimary else tokens.textSecondary,
            textAlign = TextAlign.Center
        )

        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(LaPlaceSpacing.xs))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 300.dp)
            )
        }

        if (!isLoading && !actionLabel.isNullOrBlank() && onAction != null) {
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onAction,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.accent,
                    contentColor = tokens.onAccent
                ),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 0.dp,
                    pressedElevation = 0.dp,
                    hoveredElevation = 0.dp
                )
            ) {
                Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

// MARK: - Toast / Snackbar System

enum class ToastKind {
    INFO,
    SUCCESS,
    WARNING,
    ERROR
}

@Immutable
data class ToastMessage(
    val id: Long,
    val text: String,
    val kind: ToastKind = ToastKind.INFO,
    val durationMillis: Long = 2600L,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null
)

@Stable
class ToastController {
    private val idGenerator = AtomicLong(1L)
    private val _currentToast = MutableStateFlow<ToastMessage?>(null)
    val currentToast: StateFlow<ToastMessage?> = _currentToast.asStateFlow()

    fun show(
        text: String,
        kind: ToastKind = ToastKind.INFO,
        durationMillis: Long = 2600L,
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null
    ) {
        if (text.isBlank()) return
        _currentToast.value = ToastMessage(
            id = idGenerator.getAndIncrement(),
            text = text,
            kind = kind,
            durationMillis = durationMillis.coerceAtLeast(1000L),
            actionLabel = actionLabel,
            onAction = onAction
        )
    }

    fun info(text: String, durationMillis: Long = 2600L) = show(text, ToastKind.INFO, durationMillis)
    fun success(text: String, durationMillis: Long = 2400L) = show(text, ToastKind.SUCCESS, durationMillis)
    fun warning(text: String, durationMillis: Long = 3200L) = show(text, ToastKind.WARNING, durationMillis)
    fun error(text: String, durationMillis: Long = 3600L) = show(text, ToastKind.ERROR, durationMillis)

    fun dismiss() {
        _currentToast.value = null
    }
}

val LocalToastController = staticCompositionLocalOf { ToastController() }

@Composable
fun rememberToastController(): ToastController = remember { ToastController() }

/**
 * Authentic Material 3 inverted Snackbar host (`inverseSurface` / `inverseOnSurface` + semantic status icon +
 * optional `inversePrimary` action button), adapting to a crisp bordered pill in E-Ink mode.
 */
@Composable
fun LaPlaceToastHost(
    controller: ToastController,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.BottomCenter
) {
    val tokens = LocalLaPlaceTokens.current
    val toast by controller.currentToast.collectAsState()

    LaunchedEffect(toast?.id) {
        val active = toast ?: return@LaunchedEffect
        delay(active.durationMillis)
        if (controller.currentToast.value?.id == active.id) {
            controller.dismiss()
        }
    }

    val isTop = alignment == Alignment.TopCenter ||
        alignment == Alignment.TopStart ||
        alignment == Alignment.TopEnd

    val enterAnim = if (tokens.reduceMotion) {
        fadeIn(animationSpec = snap())
    } else {
        fadeIn(tween(150)) + slideInVertically(tween(200)) { h -> if (isTop) -h / 2 else h / 2 }
    }
    val exitAnim = if (tokens.reduceMotion) {
        fadeOut(animationSpec = snap())
    } else {
        fadeOut(tween(140)) + slideOutVertically(tween(160)) { h -> if (isTop) -h / 2 else h / 2 }
    }

    val snackbarContainer = if (tokens.isEInk) {
        tokens.surfaceCanvas
    } else {
        MaterialTheme.colorScheme.inverseSurface
    }
    val snackbarContent = if (tokens.isEInk) {
        tokens.textPrimary
    } else {
        MaterialTheme.colorScheme.inverseOnSurface
    }
    val snackbarAction = if (tokens.isEInk) {
        tokens.textPrimary
    } else {
        MaterialTheme.colorScheme.inversePrimary
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = LaPlaceSpacing.lg, vertical = LaPlaceSpacing.md),
        contentAlignment = alignment
    ) {
        AnimatedVisibility(
            visible = toast != null,
            enter = enterAnim,
            exit = exitAnim
        ) {
            toast?.let { activeToast ->
                val hasAction = !activeToast.actionLabel.isNullOrBlank() && activeToast.onAction != null
                val snackbarShape = if (tokens.isEInk) {
                    RoundedCornerShape(24.dp)
                } else {
                    RoundedCornerShape(LaPlaceRadius.Control)
                }
                val (statusIcon, statusTint) = when (activeToast.kind) {
                    ToastKind.SUCCESS -> Icons.Rounded.CheckCircle to when {
                        tokens.isEInk -> tokens.textPrimary
                        tokens.isDark -> Color(0xFF257952)
                        else -> Color(0xFF4CD090)
                    }

                    ToastKind.WARNING -> Icons.Rounded.WarningAmber to when {
                        tokens.isEInk -> tokens.textPrimary
                        tokens.isDark -> Color(0xFFD97706)
                        else -> Color(0xFFF5B841)
                    }

                    ToastKind.ERROR -> Icons.Rounded.ErrorOutline to when {
                        tokens.isEInk -> tokens.textPrimary
                        tokens.isDark -> Color(0xFFE5484D)
                        else -> Color(0xFFF26D72)
                    }

                    ToastKind.INFO -> Icons.Rounded.Info to when {
                        tokens.isEInk -> tokens.textPrimary
                        tokens.isDark -> Color(0xFF2563EB)
                        else -> Color(0xFF6CA8FF)
                    }
                }

                Surface(
                    shape = snackbarShape,
                    color = snackbarContainer,
                    contentColor = snackbarContent,
                    border = if (tokens.isEInk) {
                        BorderStroke(1.25.dp, tokens.hairline)
                    } else {
                        null
                    },
                    tonalElevation = 0.dp,
                    shadowElevation = if (tokens.isEInk) 0.dp else 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 460.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .padding(
                                start = LaPlaceSpacing.lg,
                                end = if (hasAction) LaPlaceSpacing.sm else LaPlaceSpacing.lg,
                                top = 10.dp,
                                bottom = 10.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(LaPlaceSpacing.md)
                    ) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = null,
                            tint = statusTint,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = activeToast.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = snackbarContent,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (hasAction) {
                            TextButton(
                                onClick = {
                                    activeToast.onAction?.invoke()
                                    controller.dismiss()
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = activeToast.actionLabel.orEmpty(),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = snackbarAction
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
