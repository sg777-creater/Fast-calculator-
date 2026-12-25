package com.example.vault

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.calc.CalcKeyButton
import com.example.calc.CalcKeyTone
import com.example.ui.theme.CalcTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay

@Composable
fun PinSetupScreen(
    isChangingExisting: Boolean,
    onPinConfirmed: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CalcTheme.colors
    val haptic = LocalHapticFeedback.current

    var firstPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var isConfirmStep by remember { mutableStateOf(false) }
    var showMismatch by remember { mutableStateOf(false) }

    val shakeOffset = remember { Animatable(0f) }

    BackHandler(onBack = onDismiss)

    val activePin = if (isConfirmStep) confirmPin else firstPin

    LaunchedEffect(showMismatch) {
        if (showMismatch) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            val pattern = listOf(-18f, 18f, -12f, 12f, -6f, 0f)
            for (target in pattern) {
                shakeOffset.animateTo(
                    targetValue = target,
                    animationSpec = spring(stiffness = Spring.StiffnessHigh),
                )
            }
            delay(350)
            confirmPin = ""
            showMismatch = false
        }
    }

    val handleDigit: (Char) -> Unit = { digit ->
        if (!showMismatch) {
            if (!isConfirmStep && firstPin.length < 4) {
                firstPin += digit
                if (firstPin.length == 4) {
                    isConfirmStep = true
                }
            } else if (isConfirmStep && confirmPin.length < 4) {
                confirmPin += digit
                if (confirmPin.length == 4) {
                    if (confirmPin == firstPin) {
                        onPinConfirmed(confirmPin)
                    } else {
                        showMismatch = true
                    }
                }
            }
        }
    }

    val handleBackspace: () -> Unit = {
        if (!showMismatch) {
            if (isConfirmStep) {
                if (confirmPin.isNotEmpty()) {
                    confirmPin = confirmPin.dropLast(1)
                } else {
                    isConfirmStep = false
                    firstPin = firstPin.dropLast(1)
                }
            } else if (firstPin.isNotEmpty()) {
                firstPin = firstPin.dropLast(1)
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 460.dp)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("pin_setup_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = colors.inkPrimary,
                        )
                    }
                }

                // Header + PIN Dots
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.accentSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = colors.accentText,
                            modifier = Modifier.size(26.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = when {
                            isConfirmStep -> stringResource(R.string.pin_confirm_title)
                            isChangingExisting -> stringResource(R.string.pin_change_title)
                            else -> stringResource(R.string.pin_setup_title)
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.inkPrimary,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = if (isConfirmStep) {
                            stringResource(R.string.pin_confirm_subtitle)
                        } else {
                            stringResource(R.string.pin_setup_subtitle)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    // 4-Digit Dot Slots
                    Row(
                        modifier = Modifier
                            .graphicsLayer { translationX = shakeOffset.value }
                            .testTag("pin_dots_row"),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(4) { index ->
                            val filled = index < activePin.length
                            val dotColor by animateColorAsState(
                                targetValue = when {
                                    showMismatch -> MaterialTheme.colorScheme.error
                                    filled -> colors.keyEquals
                                    else -> colors.displayBg
                                },
                                label = "pin_dot_color",
                            )
                            val borderColor by animateColorAsState(
                                targetValue = when {
                                    showMismatch -> MaterialTheme.colorScheme.error
                                    filled -> colors.keyEquals
                                    else -> colors.displayBorder
                                },
                                label = "pin_dot_border",
                            )
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                                    .border(1.5.dp, borderColor, CircleShape),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Box(
                        modifier = Modifier.height(22.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (showMismatch) {
                            Text(
                                text = stringResource(R.string.pin_mismatch_error),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.displayBg,
                        border = BorderStroke(1.dp, colors.displayBorder),
                    ) {
                        Text(
                            text = stringResource(R.string.pin_entry_tip),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Normal,
                                lineHeight = 16.sp,
                            ),
                            color = colors.inkSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }

                // Compact Tactile Numeric Pad
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val rows = listOf(
                        listOf('1', '2', '3'),
                        listOf('4', '5', '6'),
                        listOf('7', '8', '9'),
                    )
                    rows.forEach { row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            row.forEach { digit ->
                                CalcKeyButton(
                                    label = digit.toString(),
                                    tone = CalcKeyTone.NUMBER,
                                    testTag = "pin_key_$digit",
                                    onClick = { handleDigit(digit) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize(),
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        CalcKeyButton(
                            label = "0",
                            tone = CalcKeyTone.NUMBER,
                            testTag = "pin_key_0",
                            onClick = { handleDigit('0') },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                        )
                        CalcKeyButton(
                            label = "⌫",
                            icon = Icons.AutoMirrored.Outlined.Backspace,
                            tone = CalcKeyTone.UTILITY,
                            contentDescription = stringResource(R.string.cd_backspace),
                            testTag = "pin_key_backspace",
                            onClick = handleBackspace,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}
