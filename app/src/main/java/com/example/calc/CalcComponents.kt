package com.example.calc

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CalcTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily

enum class CalcKeyTone { NUMBER, UTILITY, OPERATOR, EQUALS, SCIENTIFIC }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalcKeyButton(
    label: String,
    modifier: Modifier = Modifier,
    tone: CalcKeyTone = CalcKeyTone.NUMBER,
    icon: ImageVector? = null,
    contentDescription: String? = null,
    testTag: String,
    fontSize: TextUnit? = null,
    isActive: Boolean = false,
    cornerRadius: Dp = 22.dp,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val colors = CalcTheme.colors
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh,
        ),
        label = "key_scale",
    )

    val containerColor = when {
        isActive && tone == CalcKeyTone.SCIENTIFIC -> colors.accentSoft
        tone == CalcKeyTone.NUMBER -> colors.keyNumber
        tone == CalcKeyTone.UTILITY -> colors.keyUtility
        tone == CalcKeyTone.OPERATOR -> colors.keyOperator
        tone == CalcKeyTone.EQUALS -> colors.keyEquals
        tone == CalcKeyTone.SCIENTIFIC -> colors.keySci
        else -> colors.keyNumber
    }

    val contentColor = when {
        isActive && tone == CalcKeyTone.SCIENTIFIC -> colors.accentText
        tone == CalcKeyTone.EQUALS -> colors.onKeyEquals
        tone == CalcKeyTone.OPERATOR -> colors.accentText
        tone == CalcKeyTone.UTILITY -> colors.inkPrimary
        tone == CalcKeyTone.SCIENTIFIC -> colors.inkSecondary
        else -> colors.inkPrimary
    }

    val borderStroke = when {
        tone == CalcKeyTone.EQUALS -> null
        isActive && tone == CalcKeyTone.SCIENTIFIC -> BorderStroke(1.dp, colors.accentText.copy(alpha = 0.45f))
        tone == CalcKeyTone.NUMBER -> BorderStroke(0.8.dp, colors.displayBorder.copy(alpha = if (colors.isDark) 0.55f else 0.7f))
        tone == CalcKeyTone.SCIENTIFIC -> BorderStroke(0.6.dp, colors.displayBorder.copy(alpha = 0.5f))
        else -> null
    }

    val shape = RoundedCornerShape(cornerRadius)
    val defaultFontSize = when (tone) {
        CalcKeyTone.NUMBER -> 28.sp
        CalcKeyTone.OPERATOR -> 30.sp
        CalcKeyTone.EQUALS -> 32.sp
        CalcKeyTone.UTILITY -> 20.sp
        CalcKeyTone.SCIENTIFIC -> 15.sp
    }

    val resolvedFontFamily = if (tone == CalcKeyTone.SCIENTIFIC) {
        JetBrainsMonoFontFamily
    } else {
        SpaceGroteskFontFamily
    }

    val resolvedFontWeight = when (tone) {
        CalcKeyTone.NUMBER -> FontWeight.Medium
        CalcKeyTone.OPERATOR, CalcKeyTone.EQUALS -> FontWeight.SemiBold
        CalcKeyTone.UTILITY -> FontWeight.SemiBold
        CalcKeyTone.SCIENTIFIC -> FontWeight.Medium
    }

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .testTag(testTag)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = contentColor.copy(alpha = 0.2f)),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
                onLongClick = if (onLongClick != null) {
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    }
                } else null,
            ),
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        border = borderStroke,
        tonalElevation = if (tone == CalcKeyTone.NUMBER && !colors.isDark) 1.dp else 0.dp,
        shadowElevation = if (tone == CalcKeyTone.EQUALS) 2.dp else 0.dp,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription ?: label,
                    modifier = Modifier.size(24.dp),
                    tint = contentColor,
                )
            } else {
                Text(
                    text = label,
                    color = contentColor,
                    fontFamily = resolvedFontFamily,
                    fontWeight = resolvedFontWeight,
                    fontSize = fontSize ?: defaultFontSize,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
fun DisplayPanel(
    state: CalculatorUiState,
    onSwipeBackspace: () -> Unit,
    onToggleAngleUnit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CalcTheme.colors
    val haptic = LocalHapticFeedback.current
    val scrollState = rememberScrollState()
    var dragAccumulated by remember { mutableFloatStateOf(0f) }

    val primaryText = when {
        state.expression.isEmpty() -> "0"
        else -> state.displayExpression
    }

    val errorMessage = state.error?.let { err ->
        when (err) {
            CalcError.DIVIDE_BY_ZERO -> stringResource(R.string.error_divide_by_zero)
            CalcError.INVALID_EXPRESSION -> stringResource(R.string.error_invalid_expression)
            CalcError.DOMAIN -> stringResource(R.string.error_domain)
            CalcError.OVERFLOW -> stringResource(R.string.error_overflow)
        }
    }

    // Auto-scroll expression to the trailing edge whenever input changes
    LaunchedEffect(primaryText) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    val displayShape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(displayShape)
            .background(colors.displayBg)
            .border(1.dp, colors.displayBorder, displayShape)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccumulated = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        dragAccumulated += dragAmount
                        if (dragAccumulated < -72f) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSwipeBackspace()
                            dragAccumulated = 0f
                        }
                    },
                )
            }
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag("calculator_display"),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top micro-telemetry row inside the LCD well
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Angle Mode Indicator Pill (tappable, >= 48dp touch area)
                    Box(
                        modifier = Modifier
                            .testTag("display_angle_pill")
                            .minimumInteractiveComponentSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleAngleUnit()
                                },
                            )
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (state.angleUnit == AngleUnit.RAD) {
                                        colors.statusActiveBg
                                    } else {
                                        colors.divider.copy(alpha = 0.55f)
                                    }
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (state.angleUnit == AngleUnit.RAD) {
                                            colors.statusActive
                                        } else {
                                            colors.inkTertiary
                                        }
                                    )
                            )
                            Text(
                                text = if (state.angleUnit == AngleUnit.DEG) {
                                    stringResource(R.string.mode_deg)
                                } else {
                                    stringResource(R.string.mode_rad)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.angleUnit == AngleUnit.RAD) {
                                    colors.statusActive
                                } else {
                                    colors.inkSecondary
                                },
                            )
                        }
                    }

                    // Active Memory Badge
                    if (state.hasMemory) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.accentSoft)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                .testTag("memory_badge"),
                        ) {
                            Text(
                                text = stringResource(R.string.memory_indicator),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accentText,
                            )
                        }
                    }
                }

                // Previous evaluated expression shown subtly at top-right after '='
                AnimatedContent(
                    targetState = if (state.justEvaluated) state.displayLastExpression else "",
                    transitionSpec = {
                        (fadeIn() + slideInVertically { it / 2 })
                            .togetherWith(fadeOut() + slideOutVertically { -it / 2 })
                    },
                    label = "last_expr",
                ) { prevExpr ->
                    if (prevExpr.isNotEmpty()) {
                        Text(
                            text = "$prevExpr =",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 14.sp,
                                lineHeight = 18.sp,
                            ),
                            color = colors.inkTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Primary expression / result readout with adaptive sizing
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.CenterEnd,
            ) {
                val len = primaryText.length
                val adaptiveFontSize = when {
                    len <= 7 -> 60.sp
                    len <= 10 -> 48.sp
                    len <= 13 -> 39.sp
                    len <= 17 -> 32.sp
                    else -> 28.sp
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(scrollState),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = primaryText,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = adaptiveFontSize,
                        lineHeight = adaptiveFontSize * 1.12f,
                        letterSpacing = (-1.2).sp,
                        color = if (state.expression.isEmpty()) {
                            colors.inkTertiary
                        } else if (state.error != null) {
                            MaterialTheme.colorScheme.error
                        } else {
                            colors.inkPrimary
                        },
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.End,
                        modifier = Modifier.testTag("display_primary_text"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Secondary row: live preview result or error message
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                when {
                    errorMessage != null -> {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Medium,
                                fontFamily = JetBrainsMonoFontFamily,
                            ),
                            color = MaterialTheme.colorScheme.error,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("display_error_text"),
                        )
                    }
                    state.livePreview != null -> {
                        Text(
                            text = "= ${state.livePreview}",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 22.sp,
                            color = colors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("display_preview_text"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryTapeContent(
    history: List<HistoryEntry>,
    onSelectResult: (HistoryEntry) -> Unit,
    onSelectExpression: (HistoryEntry) -> Unit,
    onDeleteItem: (String) -> Unit,
    onClearAll: () -> Unit,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = CalcTheme.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        // Header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = null,
                    tint = colors.accentText,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = stringResource(R.string.history_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.inkPrimary,
                )
                if (history.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.divider.copy(alpha = 0.7f))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = history.size.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary,
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (history.isNotEmpty()) {
                    TextButton(
                        onClick = onClearAll,
                        modifier = Modifier.testTag("clear_history_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = colors.accentText,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.clear),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.accentText,
                        )
                    }
                }
                if (onClose != null) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("close_history_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = colors.inkSecondary,
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = colors.divider, thickness = 1.dp)

        if (history.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(colors.displayBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = null,
                            tint = colors.inkTertiary,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.history_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.inkPrimary,
                    )
                    Text(
                        text = stringResource(R.string.history_empty_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            Text(
                text = stringResource(R.string.tap_result_hint),
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkTertiary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(items = history, key = { it.id }) { entry ->
                    HistoryEntryRow(
                        entry = entry,
                        onSelectResult = { onSelectResult(entry) },
                        onSelectExpression = { onSelectExpression(entry) },
                        onDelete = { onDeleteItem(entry.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryEntryRow(
    entry: HistoryEntry,
    onSelectResult: () -> Unit,
    onSelectExpression: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = CalcTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_entry_card"),
        shape = RoundedCornerShape(16.dp),
        color = colors.displayBg.copy(alpha = 0.7f),
        border = BorderStroke(0.8.dp, colors.displayBorder.copy(alpha = 0.65f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.End,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onSelectExpression)
                        .padding(vertical = 4.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Text(
                        text = entry.displayExpression,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                        color = colors.inkSecondary,
                        textAlign = TextAlign.End,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onSelectResult)
                        .padding(vertical = 4.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Text(
                        text = "= ${entry.result}",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 24.sp,
                        color = colors.accentText,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_history_entry_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.cd_delete_history_item),
                    tint = colors.inkTertiary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
