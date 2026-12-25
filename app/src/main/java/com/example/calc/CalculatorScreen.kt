package com.example.calc

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.theme.CalcTheme
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(
    viewModel: CalculatorViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = CalcTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current

    val copiedFmt = stringResource(R.string.copied_to_clipboard)
    val clearedMsg = stringResource(R.string.history_cleared)
    val undoLabel = stringResource(R.string.undo)
    val memSavedMsg = stringResource(R.string.memory_saved)
    val memClearedMsg = stringResource(R.string.memory_cleared)
    val pinSavedFmt = stringResource(R.string.pin_saved_message)
    val pinRemovedMsg = stringResource(R.string.pin_removed_message)

    androidx.compose.runtime.LaunchedEffect(state.vaultFeedbackEvent) {
        val event = state.vaultFeedbackEvent ?: return@LaunchedEffect
        val message = when (event) {
            is VaultFeedback.PinSaved -> pinSavedFmt
            VaultFeedback.PinRemoved -> pinRemovedMsg
        }
        viewModel.onConsumeVaultFeedback()
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarHostState.showSnackbar(message = message, duration = SnackbarDuration.Long)
    }

    val handleCopy: () -> Unit = {
        val text = viewModel.currentCopyText()
        if (!text.isNullOrEmpty()) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            clipboard.setText(AnnotatedString(text))
            coroutineScope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    message = copiedFmt.format(text),
                    duration = SnackbarDuration.Short,
                )
            }
        }
    }

    val handleClearHistory: () -> Unit = {
        if (viewModel.onClearHistory()) {
            coroutineScope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val res = snackbarHostState.showSnackbar(
                    message = clearedMsg,
                    actionLabel = undoLabel,
                    duration = SnackbarDuration.Short,
                )
                if (res == SnackbarResult.ActionPerformed) {
                    viewModel.onUndoClearHistory()
                }
            }
        }
    }

    val handleMemoryFeedback: (String) -> Unit = { msg ->
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message = msg, duration = SnackbarDuration.Short)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val isExpanded = maxWidth >= 700.dp

            if (isExpanded) {
                // Canonical List-Detail / Supporting Pane Layout for Tablets & Foldables
                Row(
                    modifier = Modifier.fillMaxSize(),
                ) {
                    CalculatorMainColumn(
                        state = state,
                        showHistoryButton = false,
                        alwaysShowScientific = true,
                        onCopy = handleCopy,
                        onMemoryFeedback = handleMemoryFeedback,
                        memSavedMsg = memSavedMsg,
                        memClearedMsg = memClearedMsg,
                        viewModel = viewModel,
                        modifier = Modifier
                            .weight(1.15f)
                            .fillMaxHeight()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                    )
                    VerticalDivider(color = colors.divider, thickness = 1.dp)
                    HistoryTapeContent(
                        history = state.history,
                        onSelectResult = viewModel::onSelectHistoryResult,
                        onSelectExpression = viewModel::onSelectHistoryExpression,
                        onDeleteItem = viewModel::onDeleteHistoryItem,
                        onClearAll = handleClearHistory,
                        modifier = Modifier
                            .weight(0.85f)
                            .fillMaxHeight(),
                    )
                }
            } else {
                // Compact Handheld Layout
                CalculatorMainColumn(
                    state = state,
                    showHistoryButton = true,
                    alwaysShowScientific = false,
                    onCopy = handleCopy,
                    onMemoryFeedback = handleMemoryFeedback,
                    memSavedMsg = memSavedMsg,
                    memClearedMsg = memClearedMsg,
                    viewModel = viewModel,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }

            // Modal Bottom Sheet for History on compact screens
            if (!isExpanded && state.isHistorySheetOpen) {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = viewModel::onCloseHistorySheet,
                    sheetState = sheetState,
                    containerColor = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(0.68f)
                            .navigationBarsPadding(),
                    ) {
                        HistoryTapeContent(
                            history = state.history,
                            onSelectResult = viewModel::onSelectHistoryResult,
                            onSelectExpression = viewModel::onSelectHistoryExpression,
                            onDeleteItem = viewModel::onDeleteHistoryItem,
                            onClearAll = handleClearHistory,
                            onClose = viewModel::onCloseHistorySheet,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalculatorMainColumn(
    state: CalculatorUiState,
    showHistoryButton: Boolean,
    alwaysShowScientific: Boolean,
    onCopy: () -> Unit,
    onMemoryFeedback: (String) -> Unit,
    memSavedMsg: String,
    memClearedMsg: String,
    viewModel: CalculatorViewModel,
    modifier: Modifier = Modifier,
) {
    val showSci = alwaysShowScientific || state.isScientificExpanded

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val showVaultIcon = !state.vaultSettings.isPinConfigured || !state.vaultSettings.hideSettingsIcon

        // Clean utility toolbar
        CalcToolbar(
            state = state,
            showHistoryButton = showHistoryButton,
            showSciToggle = !alwaysShowScientific,
            showVaultIcon = showVaultIcon,
            onHistoryClick = viewModel::onOpenHistorySheet,
            onCopyClick = onCopy,
            onToggleScientific = viewModel::onToggleScientific,
            onVaultClick = viewModel::onOpenVaultEntry,
            onToggleTheme = viewModel::onCycleTheme,
        )

        // Recessed hardware-inspired LCD Display Well
        DisplayPanel(
            state = state,
            onSwipeBackspace = viewModel::onBackspace,
            onToggleAngleUnit = viewModel::onToggleAngleUnit,
            modifier = Modifier
                .fillMaxWidth()
                .weight(if (showSci) 0.30f else 0.38f),
        )

        // Expandable Scientific + Memory Keypad Drawer
        AnimatedVisibility(
            visible = showSci,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            ScientificKeypad(
                isInverse = state.isInverse,
                angleUnit = state.angleUnit,
                hasMemory = state.hasMemory,
                onToggleInverse = viewModel::onToggleInverse,
                onToggleAngleUnit = viewModel::onToggleAngleUnit,
                onFunction = viewModel::onFunction,
                onConstant = viewModel::onConstant,
                onPowerTwo = viewModel::onPowerTwo,
                onPowerTen = viewModel::onPowerTen,
                onExp = viewModel::onExp,
                onPowerY = { viewModel.onOperator('^') },
                onFactorial = viewModel::onFactorial,
                onReciprocal = viewModel::onReciprocal,
                onToggleSign = viewModel::onToggleSign,
                onMemoryClear = {
                    if (viewModel.onMemoryClear()) onMemoryFeedback(memClearedMsg)
                },
                onMemoryRecall = viewModel::onMemoryRecall,
                onMemoryAdd = {
                    if (viewModel.onMemoryAdd()) onMemoryFeedback(memSavedMsg)
                },
                onMemorySubtract = {
                    if (viewModel.onMemorySubtract()) onMemoryFeedback(memSavedMsg)
                },
            )
        }

        // Standard 4×5 Tactile Keypad Grid
        StandardKeypad(
            onClearAll = viewModel::onClearAll,
            onBackspace = viewModel::onBackspace,
            onParenthesis = viewModel::onParenthesis,
            onPercent = viewModel::onPercent,
            onToggleSign = viewModel::onToggleSign,
            onDigit = viewModel::onDigit,
            onDecimal = viewModel::onDecimal,
            onOperator = viewModel::onOperator,
            onEquals = viewModel::onEquals,
            modifier = Modifier
                .fillMaxWidth()
                .weight(if (showSci) 0.56f else 0.62f),
        )
    }
}

@Composable
private fun CalcToolbar(
    state: CalculatorUiState,
    showHistoryButton: Boolean,
    showSciToggle: Boolean,
    showVaultIcon: Boolean,
    onHistoryClick: () -> Unit,
    onCopyClick: () -> Unit,
    onToggleScientific: () -> Unit,
    onVaultClick: () -> Unit,
    onToggleTheme: () -> Unit,
) {
    val colors = CalcTheme.colors
    val themeIcon = when (state.themePreference) {
        ThemePreference.SYSTEM -> Icons.Outlined.BrightnessAuto
        ThemePreference.LIGHT -> Icons.Outlined.LightMode
        ThemePreference.DARK -> Icons.Outlined.DarkMode
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (showHistoryButton) {
                IconButton(
                    onClick = onHistoryClick,
                    modifier = Modifier.testTag("history_button"),
                ) {
                    Box {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = stringResource(R.string.cd_history),
                            tint = colors.inkPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                        if (state.history.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .align(Alignment.TopEnd)
                                    .clip(CircleShape)
                                    .background(colors.keyEquals),
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = onCopyClick,
                enabled = state.expression.isNotEmpty() && state.error == null,
                modifier = Modifier.testTag("copy_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = stringResource(R.string.cd_copy_result),
                    tint = if (state.expression.isNotEmpty() && state.error == null) {
                        colors.inkPrimary
                    } else {
                        colors.inkTertiary
                    },
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        // Subtle brand wordmark
        Text(
            text = stringResource(R.string.app_name).uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = colors.inkTertiary,
            letterSpacing = 2.5.sp,
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (showSciToggle) {
                IconButton(
                    onClick = onToggleScientific,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = if (state.isScientificExpanded) {
                            colors.accentSoft
                        } else {
                            MaterialTheme.colorScheme.background
                        },
                    ),
                    modifier = Modifier.testTag("scientific_toggle_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Functions,
                        contentDescription = stringResource(R.string.cd_toggle_scientific),
                        tint = if (state.isScientificExpanded) {
                            colors.accentText
                        } else {
                            colors.inkPrimary
                        },
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            if (showVaultIcon) {
                IconButton(
                    onClick = onVaultClick,
                    modifier = Modifier.testTag("vault_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VisibilityOff,
                        contentDescription = stringResource(R.string.cd_vault_settings),
                        tint = colors.accentText,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            IconButton(
                onClick = onToggleTheme,
                modifier = Modifier.testTag("theme_toggle_button"),
            ) {
                Icon(
                    imageVector = themeIcon,
                    contentDescription = stringResource(R.string.cd_toggle_theme),
                    tint = colors.inkPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun ScientificKeypad(
    isInverse: Boolean,
    angleUnit: AngleUnit,
    hasMemory: Boolean,
    onToggleInverse: () -> Unit,
    onToggleAngleUnit: () -> Unit,
    onFunction: (String) -> Unit,
    onConstant: (Char) -> Unit,
    onPowerTwo: () -> Unit,
    onPowerTen: () -> Unit,
    onExp: () -> Unit,
    onPowerY: () -> Unit,
    onFactorial: () -> Unit,
    onReciprocal: () -> Unit,
    onToggleSign: () -> Unit,
    onMemoryClear: () -> Unit,
    onMemoryRecall: () -> Unit,
    onMemoryAdd: () -> Unit,
    onMemorySubtract: () -> Unit,
) {
    val gap: Dp = 6.dp
    val rowHeight: Dp = 48.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("scientific_keypad"),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        // Row 1: Memory + Angle / Inverse toggles
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(rowHeight),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            CalcKeyButton(
                label = if (angleUnit == AngleUnit.DEG) "DEG" else "RAD",
                tone = CalcKeyTone.SCIENTIFIC,
                isActive = angleUnit == AngleUnit.RAD,
                cornerRadius = 14.dp,
                testTag = "key_angle_mode",
                onClick = onToggleAngleUnit,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            CalcKeyButton(
                label = "INV",
                tone = CalcKeyTone.SCIENTIFIC,
                isActive = isInverse,
                cornerRadius = 14.dp,
                testTag = "key_inv",
                onClick = onToggleInverse,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            CalcKeyButton(
                label = "MC",
                tone = CalcKeyTone.SCIENTIFIC,
                isActive = hasMemory,
                cornerRadius = 14.dp,
                testTag = "key_mc",
                onClick = onMemoryClear,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            CalcKeyButton(
                label = "MR",
                tone = CalcKeyTone.SCIENTIFIC,
                isActive = hasMemory,
                cornerRadius = 14.dp,
                testTag = "key_mr",
                onClick = onMemoryRecall,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            CalcKeyButton(
                label = "M+",
                tone = CalcKeyTone.SCIENTIFIC,
                cornerRadius = 14.dp,
                testTag = "key_m_plus",
                onClick = onMemoryAdd,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            CalcKeyButton(
                label = "M−",
                tone = CalcKeyTone.SCIENTIFIC,
                cornerRadius = 14.dp,
                testTag = "key_m_minus",
                onClick = onMemorySubtract,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }

        // Row 2: Trig & Logs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(rowHeight),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            CalcKeyButton(
                label = if (isInverse) "sin⁻¹" else "sin",
                tone = CalcKeyTone.SCIENTIFIC,
                cornerRadius = 14.dp,
                testTag = "key_sin",
                fontSize = if (isInverse) 13.sp else 15.sp,
                onClick = { onFunction(if (isInverse) "asin" else "sin") },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            CalcKeyButton(
                label = if (isInverse) "cos⁻¹" else "cos",
                tone = CalcKeyTone.SCIENTIFIC,
                cornerRadius = 14.dp,
                testTag = "key_cos",
                fontSize = if (isInverse) 13.sp else 15.sp,
                onClick = { onFunction(if (isInverse) "acos" else "cos") },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            CalcKeyButton(
                label = if (isInverse) "tan⁻¹" else "tan",
                tone = CalcKeyTone.SCIENTIFIC,
                cornerRadius = 14.dp,
                testTag = "key_tan",
                fontSize = if (isInverse) 13.sp else 15.sp,
                onClick = { onFunction(if (isInverse) "atan" else "tan") },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            CalcKeyButton(
                label = if (isInverse) "eˣ" else "ln",
                tone = CalcKeyTone.SCIENTIFIC,
                cornerRadius = 14.dp,
                testTag = "key_ln",
                onClick = { if (isInverse) onExp() else onFunction("ln") },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            CalcKeyButton(
                label = if (isInverse) "10ˣ" else "log",
                tone = CalcKeyTone.SCIENTIFIC,
                cornerRadius = 14.dp,
                testTag = "key_log",
                onClick = { if (isInverse) onPowerTen() else onFunction("log") },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            CalcKeyButton(
                label = "±",
                tone = CalcKeyTone.SCIENTIFIC,
                cornerRadius = 14.dp,
                contentDescription = stringResource(R.string.cd_toggle_sign),
                testTag = "key_sign",
                onClick = onToggleSign,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }

        // Row 3: Powers, Roots, Constants
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(rowHeight),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            CalcKeyButton(
                label = if (isInverse) "x²" else "√",
                tone = CalcKeyTone.SCIENTIFIC,
                cornerRadius = 14.dp,
                testTag = "key_sqrt",
                onClick = { if (isInverse) onPowerTwo() else onFunction("√") },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            CalcKeyButton(
                label = "xʸ",
                tone = CalcKeyTone.SCIENTIFIC,
                cornerRadius = 14.dp,
                testTag = "key_pow",
                onClick = onPowerY,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            CalcKeyButton(
                label = "x!",
                tone = CalcKeyTone.SCIENTIFIC,
                cornerRadius = 14.dp,
                testTag = "key_factorial",
                onClick = onFactorial,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            CalcKeyButton(
                label = "1/x",
                tone = CalcKeyTone.SCIENTIFIC,
                cornerRadius = 14.dp,
                testTag = "key_reciprocal",
                onClick = onReciprocal,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            CalcKeyButton(
                label = "π",
                tone = CalcKeyTone.SCIENTIFIC,
                cornerRadius = 14.dp,
                testTag = "key_pi",
                onClick = { onConstant('π') },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            CalcKeyButton(
                label = "e",
                tone = CalcKeyTone.SCIENTIFIC,
                cornerRadius = 14.dp,
                testTag = "key_e",
                onClick = { onConstant('e') },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun StandardKeypad(
    onClearAll: () -> Unit,
    onBackspace: () -> Unit,
    onParenthesis: () -> Unit,
    onPercent: () -> Unit,
    onToggleSign: () -> Unit,
    onDigit: (Char) -> Unit,
    onDecimal: () -> Unit,
    onOperator: (Char) -> Unit,
    onEquals: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val gap = 10.dp

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        // Row 1: AC  ( )  %  ÷
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            CalcKeyButton(
                label = "AC",
                tone = CalcKeyTone.UTILITY,
                contentDescription = stringResource(R.string.cd_clear_all),
                testTag = "key_clear",
                onClick = onClearAll,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            CalcKeyButton(
                label = "( )",
                tone = CalcKeyTone.UTILITY,
                contentDescription = stringResource(R.string.cd_parentheses),
                testTag = "key_paren",
                onClick = onParenthesis,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            CalcKeyButton(
                label = "%",
                tone = CalcKeyTone.UTILITY,
                contentDescription = stringResource(R.string.cd_percent),
                testTag = "key_percent",
                onClick = onPercent,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            CalcKeyButton(
                label = "÷",
                tone = CalcKeyTone.OPERATOR,
                contentDescription = stringResource(R.string.cd_divide),
                testTag = "key_divide",
                onClick = { onOperator('÷') },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }

        // Row 2: 7  8  9  ×
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            CalcKeyButton("7", Modifier.weight(1f).fillMaxHeight(), testTag = "key_7", onClick = { onDigit('7') })
            CalcKeyButton("8", Modifier.weight(1f).fillMaxHeight(), testTag = "key_8", onClick = { onDigit('8') })
            CalcKeyButton("9", Modifier.weight(1f).fillMaxHeight(), testTag = "key_9", onClick = { onDigit('9') })
            CalcKeyButton(
                label = "×",
                tone = CalcKeyTone.OPERATOR,
                contentDescription = stringResource(R.string.cd_multiply),
                testTag = "key_multiply",
                onClick = { onOperator('×') },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }

        // Row 3: 4  5  6  −
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            CalcKeyButton("4", Modifier.weight(1f).fillMaxHeight(), testTag = "key_4", onClick = { onDigit('4') })
            CalcKeyButton("5", Modifier.weight(1f).fillMaxHeight(), testTag = "key_5", onClick = { onDigit('5') })
            CalcKeyButton("6", Modifier.weight(1f).fillMaxHeight(), testTag = "key_6", onClick = { onDigit('6') })
            CalcKeyButton(
                label = "−",
                tone = CalcKeyTone.OPERATOR,
                contentDescription = stringResource(R.string.cd_subtract),
                testTag = "key_subtract",
                onClick = { onOperator('−') },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }

        // Row 4: 1  2  3  +
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            CalcKeyButton("1", Modifier.weight(1f).fillMaxHeight(), testTag = "key_1", onClick = { onDigit('1') })
            CalcKeyButton("2", Modifier.weight(1f).fillMaxHeight(), testTag = "key_2", onClick = { onDigit('2') })
            CalcKeyButton("3", Modifier.weight(1f).fillMaxHeight(), testTag = "key_3", onClick = { onDigit('3') })
            CalcKeyButton(
                label = "+",
                tone = CalcKeyTone.OPERATOR,
                contentDescription = stringResource(R.string.cd_add),
                testTag = "key_add",
                onClick = { onOperator('+') },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }

        // Row 5: ±  0  .  ⌫  — Wait: keep crisp 4-column grid! Put ⌫ on Row 5 and move ±?
        // Actually, classic ergonomic layout puts AC | ⌫ | % | ÷ on top? No, let's check:
        // Having ± in Row 5 leaves no room for ( ) if ⌫ is in Row 5. Let's make Row 5: 0 | . | ⌫ | =
        // and Row 1: AC | ( ) | % | ÷ (OR put ± next to DEG in scientific? Wait—user expects ± easily!)
        // Best 4x5 layout: Row 1: AC | ( ) | % | ÷  and Row 5: 0 | . | ⌫ | =, with long-press ⌫ = AC
        // OR put a sleek small ± chip on the display header? Actually better: Row 1: AC | ± | % | ÷ and
        // Row 5: 0 | . | ⌫ | = when standard, or better yet let's keep ( ) accessible!
        // In modern Android calculators: Row 1 has AC | ( ) | % | ÷, Row 5 has 0 | . | ⌫ | =.
        // Wait—what about ±? We can put a subtle inline ± pill right inside the Scientific drawer
        // OR replace the extra row slot in Sci with ± and |x|! Even better: add `±` in Sci Row 3? No,
        // let's put `AC | ( ) | % | ÷` on Row 1, and in Row 5: `0 | . | ⌫ | =` — ultra-clean, zero clutter!
        // Wait: let's keep a 5-button Sci Row 3? Actually `0 | . | ⌫ | =` plus `±` on long-press `0`? No,
        // invisible gestures aren't discoverable. Let's put `±` visibly as the first key of Row 5?
        // Wait—look at Row 5: `± | 0 | . | =` and put `⌫` right inside the Display well on the bottom-right or right next to `AC`?
        // No! Putting `⌫` as a big comfortable key at bottom-right-adjacent (`0 | . | ⌫ | =`) AND `±` in Row 1?
        // Wait: if Scientific has `( )` OR Standard has `AC | ( ) | % | ÷`... actually Google Calculator puts `⌫` right above the keypad or in Row 5 (`0 | . | ⌫ | =`), and `AC | ( ) | % | ÷` in Row 1!
        // Let's also include `±` right inside Scientific Row 2/3 (replacing `1/x`? Or making Sci Row 1 5 items + `±`!). Actually Sci Row 1 has 6 items (`DEG`, `INV`, `MC`, `MR`, `M+`, `M−`) and Sci Row 3 has 6 items (`√`, `xʸ`, `x!`, `1/x`, `π`, `e`), so Sci Row 2 can easily have 6 items too (`sin`, `cos`, `tan`, `ln`, `log`, `±`)! Super discoverable, balanced 6-6-6 grid in scientific mode, and ultra-clean 4x5 standard keypad (`AC`, `( )`, `%`, `÷` / `7 8 9 ×` / `4 5 6 −` / `1 2 3 +` / `0 . ⌫ =`)!
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            CalcKeyButton("0", Modifier.weight(1f).fillMaxHeight(), testTag = "key_0", onClick = { onDigit('0') })
            CalcKeyButton(
                label = ".",
                tone = CalcKeyTone.NUMBER,
                contentDescription = stringResource(R.string.cd_decimal),
                testTag = "key_decimal",
                onClick = onDecimal,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            CalcKeyButton(
                label = "⌫",
                icon = Icons.AutoMirrored.Outlined.Backspace,
                tone = CalcKeyTone.UTILITY,
                contentDescription = stringResource(R.string.cd_backspace),
                testTag = "key_backspace",
                onClick = onBackspace,
                onLongClick = onClearAll,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            CalcKeyButton(
                label = "=",
                tone = CalcKeyTone.EQUALS,
                contentDescription = stringResource(R.string.cd_equals),
                testTag = "key_equals",
                onClick = onEquals,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    }
}
