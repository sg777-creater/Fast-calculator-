package com.example.vault

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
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
import kotlinx.coroutines.withContext

@Composable
fun HiddenAppsTab(
    apps: List<VaultAppEntry>,
    notesCount: Int,
    photosCount: Int,
    storageBytes: Long,
    isPinConfigured: Boolean,
    onAddApps: () -> Unit,
    onSetupPin: () -> Unit,
    onRemoveApp: (String) -> Unit,
    onLaunchFailed: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = CalcTheme.colors

    var isDefaultLauncher by remember {
        mutableStateOf(LauncherActivity.isDefaultHomeLauncher(context))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isDefaultLauncher = LauncherActivity.isDefaultHomeLauncher(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val roleRequestLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        isDefaultLauncher = LauncherActivity.isDefaultHomeLauncher(context)
    }

    val requestSetDefaultLauncher: () -> Unit = {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = context.getSystemService(RoleManager::class.java)
                if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                    if (!roleManager.isRoleHeld(RoleManager.ROLE_HOME)) {
                        roleRequestLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME))
                    } else {
                        context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
                    }
                } else {
                    context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
                }
            } else {
                context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
            }
        } catch (_: Exception) {
            try {
                context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
            } catch (_: Exception) {
                // Ignore if system settings screen is unavailable
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Real Home Screen Hiding (Launcher Mode) Control Card
        item(key = "launcher_mode_card") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("launcher_mode_card"),
                shape = RoundedCornerShape(20.dp),
                color = if (isDefaultLauncher) colors.statusActiveBg else colors.displayBg,
                border = BorderStroke(
                    1.dp,
                    if (isDefaultLauncher) colors.statusActive.copy(alpha = 0.45f) else colors.displayBorder,
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isDefaultLauncher) colors.statusActive.copy(alpha = 0.18f)
                                    else colors.keyUtility
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isDefaultLauncher) Icons.Outlined.CheckCircle else Icons.Outlined.Home,
                                contentDescription = null,
                                tint = if (isDefaultLauncher) colors.statusActive else colors.inkPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.launcher_card_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isDefaultLauncher) colors.statusActive else colors.inkPrimary,
                            )
                            Text(
                                text = if (isDefaultLauncher) {
                                    stringResource(R.string.launcher_active_status)
                                } else {
                                    stringResource(R.string.launcher_inactive_status)
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, lineHeight = 16.sp),
                                color = colors.inkSecondary,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = requestSetDefaultLauncher,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDefaultLauncher) colors.keyUtility else colors.keyEquals,
                                contentColor = if (isDefaultLauncher) colors.inkPrimary else colors.onKeyEquals,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("set_default_launcher_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Home,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isDefaultLauncher) {
                                    stringResource(R.string.launcher_change_default)
                                } else {
                                    stringResource(R.string.launcher_set_default)
                                },
                                maxLines = 1,
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(context, LauncherActivity::class.java).apply {
                                    putExtra(LauncherActivity.EXTRA_PREVIEW_MODE, true)
                                }
                                context.startActivity(intent)
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, colors.displayBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("preview_launcher_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.OpenInNew,
                                contentDescription = null,
                                tint = colors.inkPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.launcher_preview_button),
                                color = colors.inkPrimary,
                                maxLines = 1,
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                            )
                        }
                    }
                }
            }
        }
        // Prominent setup card when no 4-digit PIN is set yet
        if (!isPinConfigured) {
            item(key = "setup_pin_banner") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_pin_banner_card")
                        .clickable(onClick = onSetupPin),
                    shape = RoundedCornerShape(20.dp),
                    color = colors.accentSoft,
                    border = BorderStroke(1.dp, colors.accentText.copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.keyEquals),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = colors.onKeyEquals,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.pin_setup_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.accentText,
                            )
                            Text(
                                text = stringResource(R.string.pin_setup_subtitle),
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, lineHeight = 16.sp),
                                color = colors.inkPrimary,
                            )
                        }
                    }
                }
            }
        }

        // Real Private Vault Storage Summary + Prominent Add Apps button
        item(key = "storage_card") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vault_storage_card"),
                shape = RoundedCornerShape(20.dp),
                color = colors.displayBg,
                border = BorderStroke(1.dp, colors.displayBorder),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.accentSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Storage,
                                contentDescription = null,
                                tint = colors.accentText,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.vault_storage_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.inkPrimary,
                            )
                            Text(
                                text = stringResource(
                                    R.string.vault_storage_detail,
                                    apps.size,
                                    notesCount,
                                    photosCount,
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary,
                            )
                        }
                        Text(
                            text = formatStorageBytes(storageBytes),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                            ),
                            color = colors.accentText,
                        )
                    }

                    Button(
                        onClick = onAddApps,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.keyEquals,
                            contentColor = colors.onKeyEquals,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("add_apps_primary_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.add_apps_button),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }

        // Honest Android platform boundary card
        item(key = "android_notice") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = colors.keySci,
                border = BorderStroke(0.8.dp, colors.displayBorder),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = colors.inkSecondary,
                        modifier = Modifier.size(18.dp).padding(top = 2.dp),
                    )
                    Text(
                        text = stringResource(R.string.apps_android_note),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                        ),
                        color = colors.inkSecondary,
                    )
                }
            }
        }

        if (apps.isEmpty()) {
            item(key = "empty_apps") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp, horizontal = 24.dp),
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
                                imageVector = Icons.Outlined.Apps,
                                contentDescription = null,
                                tint = colors.inkTertiary,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        Text(
                            text = stringResource(R.string.apps_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.inkPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = stringResource(R.string.apps_empty_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        } else {
            items(apps, key = { it.packageName }) { app ->
                VaultAppRow(
                    app = app,
                    onOpen = {
                        if (!launchApp(context, app.packageName)) {
                            onLaunchFailed()
                        }
                    },
                    onOpenAppInfo = {
                        openAppInfo(context, app.packageName)
                    },
                    onRemove = { onRemoveApp(app.packageName) },
                )
            }
        }
    }
}

@Composable
private fun VaultAppRow(
    app: VaultAppEntry,
    onOpen: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onRemove: () -> Unit,
) {
    val context = LocalContext.current
    val colors = CalcTheme.colors
    val iconBitmap = rememberAppIconBitmap(context, app.packageName)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vault_app_card")
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(18.dp),
        color = colors.displayBg.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, colors.displayBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppIconBadge(bitmap = iconBitmap, sizeDp = 42)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onOpenAppInfo) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.app_info),
                    tint = colors.inkSecondary,
                    modifier = Modifier.size(19.dp),
                )
            }
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.remove),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

@Composable
fun AppPickerDialog(
    installedApps: List<InstalledAppInfo>,
    isLoading: Boolean,
    initiallySelectedPackages: Set<String>,
    onDismiss: () -> Unit,
    onSaveSelection: (List<VaultAppEntry>) -> Unit,
) {
    val context = LocalContext.current
    val colors = CalcTheme.colors
    var query by remember { mutableStateOf("") }
    var selected by remember(initiallySelectedPackages) { mutableStateOf(initiallySelectedPackages) }

    val filtered = remember(installedApps, query) {
        if (query.isBlank()) installedApps
        else {
            val q = query.trim().lowercase()
            installedApps.filter {
                it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.84f),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, colors.displayBorder),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${stringResource(R.string.pick_apps_title)} (${selected.size})",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.inkPrimary,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = colors.inkSecondary,
                        )
                    }
                }

                // Search
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.search_apps_hint)) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("search_apps_input"),
                )

                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(top = 6.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        isLoading -> CircularProgressIndicator(color = colors.keyEquals)
                        filtered.isEmpty() -> Text(
                            text = stringResource(R.string.no_apps_found),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkSecondary,
                        )
                        else -> LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(vertical = 4.dp),
                        ) {
                            items(filtered, key = { it.packageName }) { app ->
                                val isChecked = selected.contains(app.packageName)
                                val iconBitmap = rememberAppIconBitmap(context, app.packageName)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selected = if (isChecked) {
                                                selected - app.packageName
                                            } else {
                                                selected + app.packageName
                                            }
                                        }
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    AppIconBadge(bitmap = iconBitmap, sizeDp = 40)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                            color = colors.inkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = app.packageName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.inkTertiary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { checked ->
                                            selected = if (checked) {
                                                selected + app.packageName
                                            } else {
                                                selected - app.packageName
                                            }
                                        },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = colors.keyEquals,
                                            checkmarkColor = colors.onKeyEquals,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = colors.divider)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Button(
                        onClick = {
                            val chosen = installedApps
                                .filter { selected.contains(it.packageName) }
                                .map { VaultAppEntry(packageName = it.packageName, label = it.label) }
                            onSaveSelection(chosen)
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.keyEquals,
                            contentColor = colors.onKeyEquals,
                        ),
                        modifier = Modifier.testTag("save_selected_apps_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.done),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppIconBadge(bitmap: Bitmap?, sizeDp: Int) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(CalcTheme.colors.keyUtility),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.Apps,
                contentDescription = null,
                tint = CalcTheme.colors.inkTertiary,
                modifier = Modifier.size((sizeDp / 2).dp),
            )
        }
    }
}

@Composable
private fun rememberAppIconBitmap(context: Context, packageName: String): Bitmap? {
    var bitmap by remember(packageName) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(packageName) {
        bitmap = withContext(Dispatchers.IO) {
            try {
                val drawable = context.packageManager.getApplicationIcon(packageName)
                drawableToBitmap(drawable, sizePx = 128)
            } catch (_: Exception) {
                null
            }
        }
    }
    return bitmap
}

private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
    if (drawable is BitmapDrawable && drawable.bitmap != null) {
        return drawable.bitmap
    }
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bmp
}

private fun launchApp(context: Context, packageName: String): Boolean {
    return try {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }
}

private fun openAppInfo(context: Context, packageName: String) {
    try {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        // Ignore if device cannot open settings screen
    }
}

private fun formatStorageBytes(bytes: Long): String {
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format("%.1f KB", bytes / 1024.0)
        else -> String.format("%.2f MB", bytes / (1024.0 * 1024.0))
    }
}
