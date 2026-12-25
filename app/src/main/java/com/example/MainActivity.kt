package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.calc.CalculatorScreen
import com.example.calc.CalculatorViewModel
import com.example.calc.CalculatorViewModelFactory
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ThemePreference
import com.example.vault.HiddenSettingsScreen
import com.example.vault.PinSetupScreen
import com.example.vault.VaultStorage

private enum class AppDestination { CALCULATOR, PIN_SETUP, HIDDEN_SETTINGS }

class MainActivity : ComponentActivity() {

    private val viewModel: CalculatorViewModel by viewModels {
        CalculatorViewModelFactory(VaultStorage(applicationContext))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isDark = when (state.themePreference) {
                ThemePreference.SYSTEM -> systemDark
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
            }

            val destination = when {
                state.isPinSetupOpen -> AppDestination.PIN_SETUP
                state.isVaultUnlocked -> AppDestination.HIDDEN_SETTINGS
                else -> AppDestination.CALCULATOR
            }

            // Sync edge-to-edge system bar icon contrast with current theme
            LaunchedEffect(isDark) {
                val style = if (isDark) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT,
                    )
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            // Apply FLAG_SECURE while Hidden Settings or PIN setup is open when enabled
            val shouldBlockScreenshots =
                (destination != AppDestination.CALCULATOR) && state.vaultSettings.blockScreenshots
            LaunchedEffect(shouldBlockScreenshots) {
                if (shouldBlockScreenshots) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            // Auto-lock Hidden Settings when the app leaves the foreground
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_STOP) {
                        viewModel.onAppStopped()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            MyApplicationTheme(themePreference = state.themePreference) {
                Crossfade(targetState = destination, label = "app_destination") { target ->
                    when (target) {
                        AppDestination.CALCULATOR -> {
                            CalculatorScreen(viewModel = viewModel)
                        }
                        AppDestination.PIN_SETUP -> {
                            PinSetupScreen(
                                isChangingExisting = state.isChangingPin,
                                onPinConfirmed = viewModel::onSaveNewPin,
                                onDismiss = viewModel::onDismissPinSetup,
                            )
                        }
                        AppDestination.HIDDEN_SETTINGS -> {
                            HiddenSettingsScreen(
                                settings = state.vaultSettings,
                                apps = state.vaultApps,
                                notes = state.vaultNotes,
                                photos = state.vaultPhotos,
                                storageBytes = state.vaultStorageBytes,
                                installedApps = state.installedApps,
                                isLoadingInstalledApps = state.isLoadingInstalledApps,
                                onLoadInstalledApps = viewModel::onLoadInstalledApps,
                                onSaveVaultApps = viewModel::onSaveVaultApps,
                                onRemoveVaultApp = viewModel::onRemoveVaultApp,
                                onToggleHideSettingsIcon = viewModel::onToggleHideSettingsIcon,
                                onToggleBlockScreenshots = viewModel::onToggleBlockScreenshots,
                                onToggleAutoLock = viewModel::onToggleAutoLock,
                                onToggleClearHistoryOnLock = viewModel::onToggleClearHistoryOnLock,
                                onChangePin = viewModel::onStartChangePin,
                                onDisablePin = viewModel::onDisablePin,
                                onSaveNote = viewModel::onSaveVaultNote,
                                onDeleteNote = viewModel::onDeleteVaultNote,
                                onImportPhotoUri = viewModel::onImportVaultPhoto,
                                onDeletePhoto = viewModel::onDeleteVaultPhoto,
                                onLock = viewModel::onLockVault,
                            )
                        }
                    }
                }
            }
        }
    }
}
