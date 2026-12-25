package com.example.vault

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.CalcTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun HiddenSettingsScreen(
    settings: VaultSettings,
    apps: List<VaultAppEntry>,
    notes: List<VaultNote>,
    photos: List<VaultPhoto>,
    storageBytes: Long,
    installedApps: List<InstalledAppInfo>,
    isLoadingInstalledApps: Boolean,
    onLoadInstalledApps: () -> Unit,
    onSaveVaultApps: (List<VaultAppEntry>) -> Unit,
    onRemoveVaultApp: (String) -> Unit,
    onToggleHideSettingsIcon: (Boolean) -> Unit,
    onToggleBlockScreenshots: (Boolean) -> Unit,
    onToggleAutoLock: (Boolean) -> Unit,
    onToggleClearHistoryOnLock: (Boolean) -> Unit,
    onChangePin: () -> Unit,
    onDisablePin: () -> Unit,
    onSaveNote: (id: String?, title: String, body: String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onImportPhotoUri: (android.net.Uri, (Boolean) -> Unit) -> Unit,
    onDeletePhoto: (VaultPhoto) -> Unit,
    onLock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CalcTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showDisableDialog by remember { mutableStateOf(false) }
    var showAppPicker by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<VaultNote?>(null) }
    var isCreatingNote by remember { mutableStateOf(false) }
    var previewPhoto by remember { mutableStateOf<VaultPhoto?>(null) }

    val photoAddedMsg = stringResource(R.string.photo_added)
    val photoFailedMsg = stringResource(R.string.photo_add_failed)
    val appLaunchErrorMsg = stringResource(R.string.app_launch_error)

    BackHandler(onBack = onLock)

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onImportPhotoUri(uri) { success ->
                coroutineScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = if (success) photoAddedMsg else photoFailedMsg,
                        duration = SnackbarDuration.Short,
                    )
                }
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            when (selectedTab) {
                0 -> FloatingActionButton(
                    onClick = {
                        onLoadInstalledApps()
                        showAppPicker = true
                    },
                    containerColor = colors.keyEquals,
                    contentColor = colors.onKeyEquals,
                    modifier = Modifier.testTag("add_vault_apps_fab"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.cd_add_apps),
                    )
                }
                1 -> FloatingActionButton(
                    onClick = { isCreatingNote = true },
                    containerColor = colors.keyEquals,
                    contentColor = colors.onKeyEquals,
                    modifier = Modifier.testTag("add_vault_note_fab"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.cd_add_note),
                    )
                }
                2 -> FloatingActionButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    containerColor = colors.keyEquals,
                    contentColor = colors.onKeyEquals,
                    modifier = Modifier.testTag("add_vault_photo_fab"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.cd_add_photo),
                    )
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.accentSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VisibilityOff,
                            contentDescription = null,
                            tint = colors.accentText,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.hidden_settings_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.inkPrimary,
                        )
                        Text(
                            text = stringResource(R.string.hidden_settings_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkTertiary,
                        )
                    }
                }

                Button(
                    onClick = onLock,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.keyUtility,
                        contentColor = colors.inkPrimary,
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("lock_vault_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = stringResource(R.string.cd_lock_vault),
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.lock),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            // Tabs: Apps | Notes | Photos | Settings
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = colors.accentText,
                divider = { HorizontalDivider(color = colors.divider, thickness = 1.dp) },
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(stringResource(R.string.tab_apps), maxLines = 1) },
                    icon = { Icon(Icons.Outlined.Apps, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("vault_tab_apps"),
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(stringResource(R.string.tab_notes), maxLines = 1) },
                    icon = { Icon(Icons.Outlined.Notes, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("vault_tab_notes"),
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text(stringResource(R.string.tab_photos), maxLines = 1) },
                    icon = { Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("vault_tab_photos"),
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text(stringResource(R.string.tab_hide_short), maxLines = 1) },
                    icon = { Icon(Icons.Outlined.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("vault_tab_settings"),
                )
            }

            // Tab Content
            when (selectedTab) {
                0 -> HiddenAppsTab(
                    apps = apps,
                    notesCount = notes.size,
                    photosCount = photos.size,
                    storageBytes = storageBytes,
                    isPinConfigured = settings.isPinConfigured,
                    onAddApps = {
                        onLoadInstalledApps()
                        showAppPicker = true
                    },
                    onSetupPin = onChangePin,
                    onRemoveApp = onRemoveVaultApp,
                    onLaunchFailed = {
                        coroutineScope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(
                                message = appLaunchErrorMsg,
                                duration = SnackbarDuration.Short,
                            )
                        }
                    },
                )
                1 -> VaultNotesTab(
                    notes = notes,
                    onEdit = { editingNote = it },
                    onDelete = onDeleteNote,
                )
                2 -> VaultPhotosTab(
                    photos = photos,
                    onPhotoClick = { previewPhoto = it },
                )
                3 -> HideAppSettingsTab(
                    settings = settings,
                    onToggleHideSettingsIcon = onToggleHideSettingsIcon,
                    onToggleBlockScreenshots = onToggleBlockScreenshots,
                    onToggleAutoLock = onToggleAutoLock,
                    onToggleClearHistoryOnLock = onToggleClearHistoryOnLock,
                    onChangePin = onChangePin,
                    onRequestDisablePin = { showDisableDialog = true },
                )
            }
        }
    }

    if (showAppPicker) {
        AppPickerDialog(
            installedApps = installedApps,
            isLoading = isLoadingInstalledApps,
            initiallySelectedPackages = apps.map { it.packageName }.toSet(),
            onDismiss = { showAppPicker = false },
            onSaveSelection = { chosen ->
                onSaveVaultApps(chosen)
                showAppPicker = false
            },
        )
    }

    if (showDisableDialog) {
        AlertDialog(
            onDismissRequest = { showDisableDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.disable_pin_dialog_title)) },
            text = { Text(stringResource(R.string.disable_pin_dialog_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDisableDialog = false
                        onDisablePin()
                    },
                    modifier = Modifier.testTag("confirm_disable_pin_button"),
                ) {
                    Text(
                        stringResource(R.string.disable),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDisableDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (isCreatingNote || editingNote != null) {
        NoteEditorDialog(
            existing = editingNote,
            onDismiss = {
                isCreatingNote = false
                editingNote = null
            },
            onSave = { title, body ->
                onSaveNote(editingNote?.id, title, body)
                isCreatingNote = false
                editingNote = null
            },
        )
    }

    previewPhoto?.let { photo ->
        PhotoViewerDialog(
            photo = photo,
            onClose = { previewPhoto = null },
            onDelete = {
                onDeletePhoto(photo)
                previewPhoto = null
            },
        )
    }
}

@Composable
private fun HideAppSettingsTab(
    settings: VaultSettings,
    onToggleHideSettingsIcon: (Boolean) -> Unit,
    onToggleBlockScreenshots: (Boolean) -> Unit,
    onToggleAutoLock: (Boolean) -> Unit,
    onToggleClearHistoryOnLock: (Boolean) -> Unit,
    onChangePin: () -> Unit,
    onRequestDisablePin: () -> Unit,
) {
    val colors = CalcTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // How-to chip
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = colors.accentSoft.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, colors.accentText.copy(alpha = 0.25f)),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Key,
                    contentDescription = null,
                    tint = colors.accentText,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = stringResource(R.string.pin_quick_how),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        lineHeight = 18.sp,
                    ),
                    color = colors.accentText,
                )
            }
        }

        SectionLabel(stringResource(R.string.section_stealth))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = colors.displayBg.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, colors.displayBorder),
        ) {
            Column {
                SettingsSwitchRow(
                    title = stringResource(R.string.setting_hide_icon_title),
                    description = stringResource(R.string.setting_hide_icon_desc),
                    checked = settings.hideSettingsIcon,
                    onCheckedChange = onToggleHideSettingsIcon,
                    testTag = "switch_hide_icon",
                )
                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsSwitchRow(
                    title = stringResource(R.string.setting_block_screenshots_title),
                    description = stringResource(R.string.setting_block_screenshots_desc),
                    checked = settings.blockScreenshots,
                    onCheckedChange = onToggleBlockScreenshots,
                    testTag = "switch_block_screenshots",
                )
                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsSwitchRow(
                    title = stringResource(R.string.setting_auto_lock_title),
                    description = stringResource(R.string.setting_auto_lock_desc),
                    checked = settings.autoLockOnExit,
                    onCheckedChange = onToggleAutoLock,
                    testTag = "switch_auto_lock",
                )
                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsSwitchRow(
                    title = stringResource(R.string.setting_clear_history_title),
                    description = stringResource(R.string.setting_clear_history_desc),
                    checked = settings.clearHistoryOnLock,
                    onCheckedChange = onToggleClearHistoryOnLock,
                    testTag = "switch_clear_history",
                )
            }
        }

        SectionLabel(stringResource(R.string.section_password))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = colors.displayBg.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, colors.displayBorder),
        ) {
            Column {
                SettingsActionRow(
                    icon = Icons.Outlined.Lock,
                    title = if (settings.isPinConfigured) {
                        stringResource(R.string.action_change_pin)
                    } else {
                        stringResource(R.string.pin_setup_title)
                    },
                    description = if (settings.isPinConfigured) {
                        stringResource(R.string.action_change_pin_desc)
                    } else {
                        stringResource(R.string.pin_setup_subtitle)
                    },
                    onClick = onChangePin,
                    testTag = "action_change_pin",
                )
                if (settings.isPinConfigured) {
                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsActionRow(
                        icon = Icons.Outlined.LockOpen,
                        title = stringResource(R.string.action_disable_pin),
                        description = stringResource(R.string.action_disable_pin_desc),
                        isDestructive = true,
                        onClick = onRequestDisablePin,
                        testTag = "action_disable_pin",
                    )
                }
            }
        }

        // Honest Android boundary explanation card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = colors.keySci,
            border = BorderStroke(1.dp, colors.displayBorder),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = colors.inkSecondary,
                    modifier = Modifier.size(20.dp).padding(top = 2.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.android_hide_note_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                        color = colors.inkPrimary,
                    )
                    Text(
                        text = stringResource(R.string.android_hide_note_body),
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                        color = colors.inkSecondary,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = CalcTheme.colors.inkTertiary,
        modifier = Modifier.padding(start = 6.dp, top = 4.dp),
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    val colors = CalcTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                color = colors.inkPrimary,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp, lineHeight = 17.sp),
                color = colors.inkSecondary,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onKeyEquals,
                checkedTrackColor = colors.keyEquals,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    description: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit,
    testTag: String,
) {
    val colors = CalcTheme.colors
    val tint = if (isDestructive) MaterialTheme.colorScheme.error else colors.inkPrimary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                color = tint,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                color = colors.inkSecondary,
            )
        }
    }
}

@Composable
private fun VaultNotesTab(
    notes: List<VaultNote>,
    onEdit: (VaultNote) -> Unit,
    onDelete: (String) -> Unit,
) {
    val colors = CalcTheme.colors
    if (notes.isEmpty()) {
        VaultEmptyState(
            icon = Icons.Outlined.Notes,
            title = stringResource(R.string.vault_notes_empty_title),
            subtitle = stringResource(R.string.vault_notes_empty_subtitle),
        )
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(notes, key = { it.id }) { note ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vault_note_card")
                        .clickable { onEdit(note) },
                    shape = RoundedCornerShape(18.dp),
                    color = colors.displayBg.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, colors.displayBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (note.title.isNotBlank()) {
                                Text(
                                    text = note.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = note.body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.inkSecondary,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = { onEdit(note) }) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = stringResource(R.string.cd_edit_note),
                                tint = colors.inkTertiary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = { onDelete(note.id) }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_delete_note),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultPhotosTab(
    photos: List<VaultPhoto>,
    onPhotoClick: (VaultPhoto) -> Unit,
) {
    val colors = CalcTheme.colors
    if (photos.isEmpty()) {
        VaultEmptyState(
            icon = Icons.Outlined.PhotoLibrary,
            title = stringResource(R.string.vault_photos_empty_title),
            subtitle = stringResource(R.string.vault_photos_empty_subtitle),
        )
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = stringResource(R.string.vault_storage_note),
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkTertiary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 92.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(photos, key = { it.id }) { photo ->
                    VaultPhotoTile(photo = photo, onClick = { onPhotoClick(photo) })
                }
            }
        }
    }
}

@Composable
private fun VaultPhotoTile(
    photo: VaultPhoto,
    onClick: () -> Unit,
) {
    var bitmap by remember(photo.filePath) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(photo.filePath) {
        bitmap = withContext(Dispatchers.IO) {
            decodeSampledBitmap(photo.filePath, maxDim = 420)
        }
    }

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(14.dp))
            .background(CalcTheme.colors.displayBg)
            .clickable(onClick = onClick)
            .testTag("vault_photo_tile"),
        contentAlignment = Alignment.Center,
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = stringResource(R.string.cd_vault_photo_preview),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.PhotoLibrary,
                contentDescription = null,
                tint = CalcTheme.colors.inkTertiary,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun VaultEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    val colors = CalcTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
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
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.inkTertiary,
                    modifier = Modifier.size(30.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.inkPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun NoteEditorDialog(
    existing: VaultNote?,
    onDismiss: () -> Unit,
    onSave: (title: String, body: String) -> Unit,
) {
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var body by remember(existing) { mutableStateOf(existing?.body ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = if (existing == null) stringResource(R.string.new_note) else stringResource(R.string.edit_note),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text(stringResource(R.string.note_title_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("note_title_input"),
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    placeholder = { Text(stringResource(R.string.note_body_hint)) },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth().testTag("note_body_input"),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(title.trim(), body.trim()) },
                enabled = title.isNotBlank() || body.isNotBlank(),
                modifier = Modifier.testTag("save_note_button"),
            ) {
                Text(stringResource(R.string.save), fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
private fun PhotoViewerDialog(
    photo: VaultPhoto,
    onClose: () -> Unit,
    onDelete: () -> Unit,
) {
    var bitmap by remember(photo.filePath) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(photo.filePath) {
        bitmap = withContext(Dispatchers.IO) {
            decodeSampledBitmap(photo.filePath, maxDim = 1600)
        }
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            val loaded = bitmap
            if (loaded != null) {
                Image(
                    bitmap = loaded.asImageBitmap(),
                    contentDescription = stringResource(R.string.cd_vault_photo_preview),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 12.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = CalcTheme.colors.inkPrimary,
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_photo),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

private fun decodeSampledBitmap(path: String, maxDim: Int): Bitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        BitmapFactory.decodeFile(path, opts)
    } catch (_: Exception) {
        null
    }
}
