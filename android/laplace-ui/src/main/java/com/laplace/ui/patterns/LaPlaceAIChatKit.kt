package com.laplace.ui.patterns

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.laplace.ui.components.LaPlaceCard
import com.laplace.ui.theme.LaPlaceRadius
import com.laplace.ui.theme.LaPlaceSpacing
import com.laplace.ui.theme.LocalLaPlaceTokens

/**
 * Quick-start prompt suggestion displayed inside [LaPlaceAIEmptyGreeting].
 */
@Immutable
data class LaPlaceAISuggestion(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val prompt: String
)

/**
 * Shared LDS 3.0 AI empty-state hero:
 * accent sparkle emblem + dynamic gradient greeting headline + quick suggestion pills.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LaPlaceAIEmptyGreeting(
    greeting: String,
    suggestions: List<LaPlaceAISuggestion>,
    onSelectSuggestion: (LaPlaceAISuggestion) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    heroIcon: ImageVector = Icons.Rounded.AutoAwesome
) {
    val tokens = LocalLaPlaceTokens.current
    val greetingStyle = if (tokens.isEInk) {
        MaterialTheme.typography.headlineLarge.copy(
            fontWeight = FontWeight.Medium,
            color = tokens.textPrimary
        )
    } else {
        MaterialTheme.typography.headlineLarge.copy(
            fontWeight = FontWeight.Medium,
            brush = tokens.accentBrush
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            Icon(
                imageVector = heroIcon,
                contentDescription = null,
                tint = if (tokens.isEInk) tokens.textPrimary else tokens.accent,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = greeting,
                style = greetingStyle
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(LaPlaceSpacing.xs))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary
                )
            }
        }

        if (suggestions.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(LaPlaceSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(LaPlaceSpacing.sm)
            ) {
                suggestions.forEach { item ->
                    Surface(
                        onClick = { onSelectSuggestion(item) },
                        shape = CircleShape,
                        color = if (tokens.isEInk) {
                            tokens.surfaceCanvas
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            width = if (tokens.isEInk) 1.25.dp else 1.dp,
                            color = tokens.hairline
                        ),
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .padding(start = 12.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(LaPlaceSpacing.sm)
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = if (tokens.isEInk) tokens.textPrimary else tokens.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Right-aligned tonal user message bubble for AI conversation streams.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LaPlaceAIUserBubble(
    text: String,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null
) {
    val tokens = LocalLaPlaceTokens.current
    val bubbleShape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = 20.dp,
        bottomEnd = 6.dp
    )
    val bgColor = if (tokens.isEInk) tokens.surfaceCanvas else tokens.accentContainer
    val fgColor = if (tokens.isEInk) tokens.textPrimary else tokens.onAccentContainer
    val border = if (tokens.isEInk) BorderStroke(1.25.dp, tokens.hairline) else null

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.CenterEnd
    ) {
        Surface(
            shape = bubbleShape,
            color = bgColor,
            contentColor = fgColor,
            border = border,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .widthIn(max = 308.dp)
                .clip(bubbleShape)
                .then(
                    if (onLongClick != null) {
                        Modifier.combinedClickable(
                            onClick = {},
                            onLongClick = onLongClick
                        )
                    } else {
                        Modifier
                    }
                )
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = fgColor,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }
    }
}

/**
 * Shared tonal assistant card container for structured AI outputs, tool proposals,
 * mindmap previews, or task-plan diffs across all LaPlace apps.
 */
@Composable
fun LaPlaceAIAssistantCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    icon: ImageVector? = null,
    isError: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(LaPlaceSpacing.lg),
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalLaPlaceTokens.current
    val containerColor = when {
        tokens.isEInk -> tokens.surfaceCanvas
        isError -> tokens.danger.copy(alpha = if (tokens.isDark) 0.16f else 0.10f)
        else -> tokens.surfaceCard
    }
    val borderStroke = when {
        tokens.isEInk -> BorderStroke(1.25.dp, tokens.hairline)
        isError -> BorderStroke(0.8.dp, tokens.danger.copy(alpha = if (tokens.isDark) 0.45f else 0.30f))
        else -> BorderStroke(0.6.dp, tokens.hairline.copy(alpha = if (tokens.isDark) 0.80f else 0.85f))
    }
    val iconTint = when {
        tokens.isEInk -> tokens.textPrimary
        isError -> tokens.danger
        else -> tokens.accent
    }

    LaPlaceCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = containerColor,
        shape = RoundedCornerShape(LaPlaceRadius.Card),
        border = borderStroke,
        contentPadding = contentPadding
    ) {
        if (!title.isNullOrBlank() || icon != null || trailing != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = LaPlaceSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LaPlaceSpacing.sm)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (!title.isNullOrBlank()) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isError && !tokens.isEInk) tokens.danger else tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                trailing?.invoke()
            }
        }
        content()
    }
}

/**
 * Compact collapsible reasoning / thinking disclosure bar used above assistant responses.
 */
@Composable
fun LaPlaceAIReasoningDisclosure(
    reasoningText: String,
    modifier: Modifier = Modifier,
    title: String = "思考过程",
    initiallyExpanded: Boolean = false
) {
    val tokens = LocalLaPlaceTokens.current
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val shape = RoundedCornerShape(LaPlaceRadius.Control)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(LaPlaceSpacing.xs)
    ) {
        Row(
            modifier = Modifier
                .clip(shape)
                .clickable { expanded = !expanded }
                .padding(horizontal = LaPlaceSpacing.sm, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Psychology,
                contentDescription = null,
                tint = tokens.textSecondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = tokens.textSecondary
            )
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "收起" else "展开",
                tint = tokens.textSecondary,
                modifier = Modifier.size(16.dp)
            )
        }

        AnimatedVisibility(visible = expanded) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = shape,
                color = if (tokens.isEInk) tokens.surfaceCanvas else tokens.surfaceInset,
                border = if (tokens.isEInk) BorderStroke(1.dp, tokens.hairline) else null,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp
            ) {
                Text(
                    text = reasoningText,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    modifier = Modifier.padding(LaPlaceSpacing.md)
                )
            }
        }
    }
}

/**
 * Shared LDS 3.0 bottom capsule AI composer dock:
 * optional context/status pills above + tonal rounded input pill + circular Send/Stop button.
 */
@Composable
fun LaPlaceAIComposerDock(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "问点什么",
    isStreaming: Boolean = false,
    onStop: (() -> Unit)? = null,
    enabled: Boolean = true,
    topSlot: (@Composable ColumnScope.() -> Unit)? = null,
    leadingAccessory: (@Composable RowScope.() -> Unit)? = null
) {
    val tokens = LocalLaPlaceTokens.current
    val composerShape = RoundedCornerShape(LaPlaceRadius.Sheet)
    val composerBg = if (tokens.isEInk) {
        tokens.surfaceCanvas
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val canSend = enabled && !isStreaming && value.trim().isNotEmpty()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(LaPlaceSpacing.sm)
    ) {
        if (topSlot != null) {
            topSlot()
        }

        Surface(
            shape = composerShape,
            color = composerBg,
            border = if (tokens.isEInk) BorderStroke(1.25.dp, tokens.hairline) else null,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(
                        start = if (leadingAccessory != null) 8.dp else 20.dp,
                        end = 6.dp,
                        top = 6.dp,
                        bottom = 6.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LaPlaceSpacing.sm)
            ) {
                if (leadingAccessory != null) {
                    leadingAccessory()
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = tokens.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        enabled = enabled,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = tokens.textPrimary
                        ),
                        maxLines = 5,
                        cursorBrush = SolidColor(tokens.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (canSend) onSend()
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (isStreaming && onStop != null) {
                    Surface(
                        onClick = onStop,
                        shape = CircleShape,
                        color = tokens.resolveTint(tokens.danger),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = "停止",
                                tint = tokens.onAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                } else {
                    val sendBg = when {
                        canSend -> tokens.accent
                        tokens.isEInk -> tokens.surfaceInset
                        else -> MaterialTheme.colorScheme.surfaceContainerHighest
                    }
                    Surface(
                        onClick = onSend,
                        enabled = canSend,
                        shape = CircleShape,
                        color = sendBg,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = "发送",
                                tint = if (canSend) tokens.onAccent else tokens.textTertiary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
