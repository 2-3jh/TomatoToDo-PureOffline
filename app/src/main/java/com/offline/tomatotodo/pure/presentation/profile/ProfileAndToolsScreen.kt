package com.offline.tomatotodo.pure.presentation.profile

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.offline.tomatotodo.pure.AppContainer
import com.offline.tomatotodo.pure.presentation.theme.MorandiClay
import com.offline.tomatotodo.pure.presentation.theme.MorandiSage
import com.offline.tomatotodo.pure.presentation.theme.PresetSwatchColors
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileAndToolsScreen(
    container: AppContainer,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val xuebaEnabled by container.xuebaController.isEnabled.collectAsState()
    val whitelist by container.xuebaController.whitelist.collectAsState()
    val installedApps by container.xuebaController.installedApps.collectAsState()

    val themeColorArgb by container.resourceManager.themeColorArgb.collectAsState()
    val darkMode by container.resourceManager.darkMode.collectAsState()
    val mainBgSpec by container.resourceManager.mainBackgroundSpec.collectAsState()
    val usePhotoTodoCards by container.resourceManager.usePhotoTodoCards.collectAsState()
    val importedWallpapers by container.resourceManager.importedWallpapers.collectAsState()
    val importedAudios by container.resourceManager.importedAudios.collectAsState()
    val importedFonts by container.resourceManager.importedFonts.collectAsState()
    val webDavConfig by container.webDavSyncManager.config.collectAsState()
    val isSyncing by container.webDavSyncManager.isSyncing.collectAsState()

    var showBgDialog by remember { mutableStateOf(false) }
    var showXuebaDialog by remember { mutableStateOf(false) }
    var showWhitelistDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var showSyncActionsDialog by remember { mutableStateOf(false) }
    var showWebDavDialog by remember { mutableStateOf(false) }
    var showOverwriteConfirmDialog by remember { mutableStateOf(false) }

    // Cache permission IPC checks and only refresh on ON_RESUME to keep scroll jank-free.
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasUsage by remember { mutableStateOf(container.xuebaController.hasUsageStatsPermission()) }
    var hasOverlay by remember { mutableStateOf(container.xuebaController.hasOverlayPermission()) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasUsage = container.xuebaController.hasUsageStatsPermission()
                hasOverlay = container.xuebaController.hasOverlayPermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                container.resourceManager.importLocalWallpaper(uri)
                    .onSuccess(onShowMessage)
                    .onFailure { onShowMessage("导入失败：${it.message}") }
            }
        }
    }
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                container.resourceManager.importLocalAudio(uri)
                    .onSuccess(onShowMessage)
                    .onFailure { onShowMessage("导入失败：${it.message}") }
            }
        }
    }
    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                container.resourceManager.importLocalFont(uri)
                    .onSuccess(onShowMessage)
                    .onFailure { onShowMessage("导入失败：${it.message}") }
            }
        }
    }
    val ttpackPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                container.resourceManager.importTtPack(uri)
                    .onSuccess(onShowMessage)
                    .onFailure { onShowMessage("主题包导入失败：${it.message}") }
            }
        }
    }
    val backupExporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) {
            scope.launch {
                container.resourceManager.exportTdbak(uri)
                    .onSuccess(onShowMessage)
                    .onFailure { onShowMessage("备份失败：${it.message}") }
            }
        }
    }
    val backupImporter = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                container.resourceManager.importTdbak(uri)
                    .onSuccess(onShowMessage)
                    .onFailure { onShowMessage("恢复失败：${it.message}") }
            }
        }
    }
    val csvExporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            scope.launch {
                container.resourceManager.exportCsvReport(uri)
                    .onSuccess(onShowMessage)
                    .onFailure { onShowMessage("导出失败：${it.message}") }
            }
        }
    }
    val mdExporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) { uri ->
        if (uri != null) {
            scope.launch {
                container.resourceManager.exportMarkdownReport(uri)
                    .onSuccess(onShowMessage)
                    .onFailure { onShowMessage("导出失败：${it.message}") }
            }
        }
    }

    val cardShape = remember { RoundedCornerShape(18.dp) }
    val cardColors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f))
    val cardBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    val cardElevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    val syncTimeFormatter = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }
    val bgPresets = remember {
        listOf(
            null to "纯色默认",
            "res:twilight_port" to "暮色灯塔",
            "res:moon_lake_port" to "月影静湖",
            "res:sea_salt_port" to "海盐晨曦",
            "res:starry_alpine_port" to "星夜雪峰",
            "res:pastel_dawn" to "云海粉黛",
            "res:morandi_wave" to "莫兰迪波纹"
        )
    }
    val currentBgLabel = remember(mainBgSpec, bgPresets, importedWallpapers) {
        bgPresets.firstOrNull { it.first == mainBgSpec }?.second
            ?: importedWallpapers.firstOrNull { "file:${it.path}" == mainBgSpec }?.name
            ?: "自定义壁纸"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Group 1: Appearance
        item(key = "group_appearance", contentType = "settings_group") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                GroupSectionHeader("外观与主题")
                Card(
                    shape = cardShape,
                    colors = cardColors,
                    border = cardBorder,
                    elevation = cardElevation,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SettingsIconBox(Icons.Rounded.Palette)
                                    Column {
                                        Text("莫兰迪主题配色", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                        Text(if (darkMode) "当前：深色外观" else "当前：柔雾浅色", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("深色", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.width(6.dp))
                                    Switch(
                                        checked = darkMode,
                                        onCheckedChange = { container.resourceManager.setDarkMode(it) }
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PresetSwatchColors.forEach { color ->
                                    val argb = color.toArgb()
                                    val selected = argb == themeColorArgb
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                            .border(
                                                width = if (selected) 2.5.dp else 0.dp,
                                                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                                shape = CircleShape
                                            )
                                            .clickable { container.resourceManager.setThemeColor(argb) }
                                    )
                                }
                            }
                        }

                        GroupDivider()

                        SettingsSwitchRow(
                            icon = Icons.Rounded.ViewAgenda,
                            title = "待办使用照片底图卡片",
                            subtitle = if (usePhotoTodoCards) "当前：风景照片卡片" else "当前：极简莫兰迪纯色卡片",
                            checked = usePhotoTodoCards,
                            onCheckedChange = { container.resourceManager.setUsePhotoTodoCards(it) }
                        )

                        GroupDivider()

                        SettingsNavRow(
                            icon = Icons.Rounded.Wallpaper,
                            title = "主界面背景壁纸",
                            valueText = currentBgLabel,
                            onClick = { showBgDialog = true }
                        )
                    }
                }
            }
        }

        // Group 2: Focus & Local Resources
        item(key = "group_tools", contentType = "settings_group") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                GroupSectionHeader("专注与本地资源")
                Card(
                    shape = cardShape,
                    colors = cardColors,
                    border = cardBorder,
                    elevation = cardElevation,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showXuebaDialog = true }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                SettingsIconBox(Icons.Rounded.Lock)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("学霸锁机模式", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                    val permText = if (hasUsage && hasOverlay) "权限已就绪" else "需授权限（点击配置）"
                                    Text(
                                        "白名单 ${whitelist.size} 项 · $permText",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = xuebaEnabled,
                                onCheckedChange = { enable ->
                                    if (enable && (!hasUsage || !hasOverlay)) {
                                        showXuebaDialog = true
                                        onShowMessage("请先授予「使用情况访问」与「悬浮窗」权限")
                                    } else {
                                        container.xuebaController.setEnabled(enable)
                                    }
                                }
                            )
                        }

                        GroupDivider()

                        SettingsNavRow(
                            icon = Icons.Rounded.FolderOpen,
                            title = "本地资源导入 (SAF)",
                            subtitle = "壁纸 ${importedWallpapers.size} · 音频 ${importedAudios.size} · 字体 ${importedFonts.size}",
                            onClick = { showImportDialog = true }
                        )
                    }
                }
            }
        }

        // Group 3: Sync & Backup
        item(key = "group_sync", contentType = "settings_group") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                GroupSectionHeader("云端同步与数据备份")
                Card(
                    shape = cardShape,
                    colors = cardColors,
                    border = cardBorder,
                    elevation = cardElevation,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (!webDavConfig.isConfigured) showWebDavDialog = true else showSyncActionsDialog = true
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                SettingsIconBox(Icons.Rounded.CloudSync)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("WebDAV 云端同步", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                    val syncSub = when {
                                        !webDavConfig.isConfigured -> "支持坚果云免费版 / Alist（点击配置）"
                                        webDavConfig.lastSyncStatus.isNotBlank() -> {
                                            val t = if (webDavConfig.lastSyncMillis > 0L) {
                                                syncTimeFormatter.format(Date(webDavConfig.lastSyncMillis))
                                            } else ""
                                            if (t.isNotBlank()) "$t · ${webDavConfig.lastSyncStatus}" else webDavConfig.lastSyncStatus
                                        }
                                        else -> "已配置：${webDavConfig.username} · /${webDavConfig.remoteFolder}"
                                    }
                                    Text(
                                        text = syncSub,
                                        fontSize = 12.sp,
                                        color = if (webDavConfig.isConfigured) MorandiSage else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable(enabled = !isSyncing) {
                                        if (!webDavConfig.isConfigured) {
                                            showWebDavDialog = true
                                        } else {
                                            scope.launch {
                                                container.webDavSyncManager.twoWaySync()
                                                    .onSuccess(onShowMessage)
                                                    .onFailure { onShowMessage(it.message ?: "同步失败") }
                                            }
                                        }
                                    }
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSyncing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    } else {
                                        Text(
                                            if (webDavConfig.isConfigured) "立即同步" else "去配置",
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }

                        GroupDivider()

                        SettingsNavRow(
                            icon = Icons.Rounded.Tune,
                            title = "同步模式与账号设置",
                            subtitle = if (webDavConfig.autoSyncAfterFocus) "专注后自动同步已开启" else "双向 / 上传 / 拉取覆盖",
                            onClick = { showSyncActionsDialog = true }
                        )

                        GroupDivider()

                        SettingsNavRow(
                            icon = Icons.Rounded.Backup,
                            title = "本地备份与数据导出",
                            subtitle = ".tdbak 备份恢复 · CSV · Markdown",
                            onClick = { showBackupDialog = true }
                        )
                    }
                }
            }
        }
    }

    // Main Background Wallpaper Picker Dialog
    if (showBgDialog) {
        AlertDialog(
            onDismissRequest = { showBgDialog = false },
            title = { Text("主界面背景壁纸") },
            text = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    bgPresets.forEach { (spec, label) ->
                        FilterChip(
                            selected = mainBgSpec == spec,
                            onClick = {
                                container.resourceManager.setMainBackgroundSpec(spec)
                                showBgDialog = false
                            },
                            label = { Text(label) }
                        )
                    }
                    importedWallpapers.forEach { wp ->
                        val spec = "file:${wp.path}"
                        FilterChip(
                            selected = mainBgSpec == spec,
                            onClick = {
                                container.resourceManager.setMainBackgroundSpec(spec)
                                showBgDialog = false
                            },
                            label = { Text(wp.name, maxLines = 1) }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBgDialog = false }) { Text("关闭") }
            }
        )
    }

    // Xueba Settings Dialog
    if (showXuebaDialog) {
        AlertDialog(
            onDismissRequest = { showXuebaDialog = false },
            title = { Text("学霸锁机模式设置") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "纯本地 UsageStats 拦截非白名单应用。开启前需先授予以下两项系统权限：",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (hasUsage) "使用情况访问权限（已授权）" else "前往授予「使用情况访问」权限")
                    }
                    OutlinedButton(
                        onClick = {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (hasOverlay) "悬浮窗权限（已授权）" else "前往授予「悬浮窗」权限")
                    }
                    Button(
                        onClick = {
                            container.xuebaController.refreshInstalledApps()
                            showXuebaDialog = false
                            showWhitelistDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("管理应用白名单 (${whitelist.size})")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showXuebaDialog = false }) { Text("完成") }
            }
        )
    }

    if (showWhitelistDialog) {
        AlertDialog(
            onDismissRequest = { showWhitelistDialog = false },
            title = { Text("学霸模式应用白名单") },
            text = {
                LazyColumn(modifier = Modifier.height(320.dp)) {
                    items(installedApps, key = { it.packageName }) { app ->
                        val checked = app.packageName in whitelist
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { container.xuebaController.toggleWhitelistPackage(app.packageName) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { container.xuebaController.toggleWhitelistPackage(app.packageName) }
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(app.label, fontSize = 14.sp)
                                Text(app.packageName, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWhitelistDialog = false }) { Text("完成") }
            }
        )
    }

    // Local Resource Import Dialog
    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("本地资源导入中心 (SAF)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "已导入：壁纸 ${importedWallpapers.size} · 音频 ${importedAudios.size} · 字体 ${importedFonts.size}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { imagePicker.launch(arrayOf("image/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("导入自定义壁纸") }
                    Button(
                        onClick = { audioPicker.launch(arrayOf("audio/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("导入背景白噪音 / 音乐") }
                    OutlinedButton(
                        onClick = { fontPicker.launch(arrayOf("*/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("导入时钟字体 (.ttf / .otf)") }
                    OutlinedButton(
                        onClick = { ttpackPicker.launch(arrayOf("application/zip", "*/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("导入 .ttpack 主题包") }
                }
            },
            confirmButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("关闭") }
            }
        )
    }

    // Backup & Export Dialog
    if (showBackupDialog) {
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            title = { Text("本地备份与数据导出") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { backupExporter.launch("ctime_backup_${System.currentTimeMillis()}.tdbak") },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("导出全量备份 (.tdbak)") }
                    OutlinedButton(
                        onClick = { backupImporter.launch(arrayOf("*/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("从 .tdbak 恢复数据") }
                    OutlinedButton(
                        onClick = { csvExporter.launch("ctime_focus_${System.currentTimeMillis()}.csv") },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("导出专注记录表格 (CSV)") }
                    OutlinedButton(
                        onClick = { mdExporter.launch("ctime_focus_${System.currentTimeMillis()}.md") },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("导出专注统计报表 (Markdown)") }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBackupDialog = false }) { Text("关闭") }
            }
        )
    }

    // WebDAV Sync Actions Dialog
    if (showSyncActionsDialog) {
        AlertDialog(
            onDismissRequest = { showSyncActionsDialog = false },
            title = { Text("WebDAV 同步操作") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("专注完成后自动双向同步", fontSize = 14.sp)
                        Switch(
                            checked = webDavConfig.autoSyncAfterFocus,
                            onCheckedChange = { enabled ->
                                if (enabled && !webDavConfig.isConfigured) {
                                    onShowMessage("请先配置 WebDAV 账号信息")
                                } else {
                                    container.webDavSyncManager.setAutoSyncAfterFocus(enabled)
                                }
                            }
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            showSyncActionsDialog = false
                            showWebDavDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("修改服务器与账号配置") }
                    Button(
                        enabled = !isSyncing,
                        onClick = {
                            if (!webDavConfig.isConfigured) {
                                showSyncActionsDialog = false
                                showWebDavDialog = true
                            } else {
                                showSyncActionsDialog = false
                                scope.launch {
                                    container.webDavSyncManager.twoWaySync()
                                        .onSuccess(onShowMessage)
                                        .onFailure { onShowMessage(it.message ?: "同步失败") }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("立即双向同步（合并并上传）") }
                    OutlinedButton(
                        enabled = !isSyncing,
                        onClick = {
                            if (!webDavConfig.isConfigured) {
                                showSyncActionsDialog = false
                                showWebDavDialog = true
                            } else {
                                showSyncActionsDialog = false
                                scope.launch {
                                    container.webDavSyncManager.uploadOnly()
                                        .onSuccess(onShowMessage)
                                        .onFailure { onShowMessage(it.message ?: "上传失败") }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("仅上传到云端") }
                    OutlinedButton(
                        enabled = !isSyncing,
                        onClick = {
                            if (!webDavConfig.isConfigured) {
                                showSyncActionsDialog = false
                                showWebDavDialog = true
                            } else {
                                showSyncActionsDialog = false
                                scope.launch {
                                    container.webDavSyncManager.pullAndMergeOnly()
                                        .onSuccess(onShowMessage)
                                        .onFailure { onShowMessage(it.message ?: "拉取失败") }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("仅拉取合并（保留本地记录）") }
                    OutlinedButton(
                        enabled = !isSyncing,
                        onClick = {
                            if (!webDavConfig.isConfigured) {
                                showSyncActionsDialog = false
                                showWebDavDialog = true
                            } else {
                                showSyncActionsDialog = false
                                showOverwriteConfirmDialog = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("仅拉取（清空本地并覆盖为云端数据）", color = MorandiClay)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSyncActionsDialog = false }) { Text("关闭") }
            }
        )
    }

    if (showWebDavDialog) {
        var serverUrl by remember(webDavConfig) { mutableStateOf(webDavConfig.serverUrl) }
        var username by remember(webDavConfig) { mutableStateOf(webDavConfig.username) }
        var password by remember(webDavConfig) { mutableStateOf(webDavConfig.password) }
        var remoteFolder by remember(webDavConfig) { mutableStateOf(webDavConfig.remoteFolder) }
        var testStatus by remember { mutableStateOf<String?>(null) }
        var testing by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showWebDavDialog = false },
            title = { Text("配置 WebDAV 云端同步") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "以坚果云为例：服务器填 https://dav.jianguoyun.com/dav/ ，密码请使用客户端「设置 -> 第三方应用管理」生成的应用密码。",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = serverUrl,
                        onValueChange = { serverUrl = it },
                        label = { Text("服务器地址") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("账号 / 邮箱") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("应用密码") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = remoteFolder,
                        onValueChange = { remoteFolder = it },
                        label = { Text("云端文件夹名称") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            enabled = !testing,
                            onClick = {
                                testing = true
                                testStatus = "正在测试连接..."
                                scope.launch {
                                    container.webDavSyncManager.testConnection(serverUrl, username, password)
                                        .onSuccess { testStatus = it }
                                        .onFailure { testStatus = it.message ?: "连接失败" }
                                    testing = false
                                }
                            }
                        ) {
                            Text("测试连接", fontSize = 12.sp)
                        }
                        if (testStatus != null) {
                            Text(
                                text = testStatus.orEmpty(),
                                fontSize = 11.sp,
                                color = if (testStatus?.startsWith("连接成功") == true) MorandiSage else MorandiClay,
                                modifier = Modifier.weight(1f).padding(start = 8.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    container.webDavSyncManager.saveConfig(serverUrl, username, password, remoteFolder)
                    showWebDavDialog = false
                    onShowMessage("已保存 WebDAV 配置")
                }) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { showWebDavDialog = false }) { Text("取消") }
            }
        )
    }

    if (showOverwriteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showOverwriteConfirmDialog = false },
            title = { Text("确认覆盖本地数据？") },
            text = {
                Text("此操作会先清空本机当前所有待办、待办集、专注记录和未来倒计时，然后完全替换为云端数据。建议仅在换新设备或确定以云端为准时使用。")
            },
            confirmButton = {
                Button(onClick = {
                    showOverwriteConfirmDialog = false
                    scope.launch {
                        container.webDavSyncManager.pullAndOverwriteLocal()
                            .onSuccess(onShowMessage)
                            .onFailure { onShowMessage(it.message ?: "拉取覆盖失败") }
                    }
                }) { Text("确认清空并拉取") }
            },
            dismissButton = {
                TextButton(onClick = { showOverwriteConfirmDialog = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun GroupSectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun GroupDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
        thickness = 0.8.dp,
        modifier = Modifier.padding(start = 62.dp, end = 16.dp)
    )
}

@Composable
private fun SettingsIconBox(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    valueText: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            SettingsIconBox(icon)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!valueText.isNullOrBlank()) {
                Text(valueText, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(2.dp))
            }
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            SettingsIconBox(icon)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
