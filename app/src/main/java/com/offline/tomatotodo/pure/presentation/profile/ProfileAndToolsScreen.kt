package com.offline.tomatotodo.pure.presentation.profile

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.offline.tomatotodo.pure.AppContainer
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
    val importedWallpapers by container.resourceManager.importedWallpapers.collectAsState()
    val importedAudios by container.resourceManager.importedAudios.collectAsState()
    val importedFonts by container.resourceManager.importedFonts.collectAsState()
    val webDavConfig by container.webDavSyncManager.config.collectAsState()
    val isSyncing by container.webDavSyncManager.isSyncing.collectAsState()

    var showWhitelistDialog by remember { mutableStateOf(false) }
    var showWebDavDialog by remember { mutableStateOf(false) }
    var showOverwriteConfirmDialog by remember { mutableStateOf(false) }

    // Cache permission IPC checks and only refresh on ON_RESUME to keep scroll composition jank-free.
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

    val cardShape = remember { RoundedCornerShape(14.dp) }
    val cardColors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f))
    val cardElevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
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
    val backupExporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Theme Color Picker + Dark Mode Toggle
        item(key = "theme", contentType = "theme_card") {
            Card(shape = cardShape, colors = cardColors, elevation = cardElevation, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("本地主题配色", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text(if (darkMode) "当前：深色外观" else "当前：浅色外观", fontSize = 12.sp, color = Color.Gray)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("深色模式", fontSize = 12.sp, color = Color.Gray)
                            Spacer(Modifier.width(6.dp))
                            Switch(
                                checked = darkMode,
                                onCheckedChange = { container.resourceManager.setDarkMode(it) }
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PresetSwatchColors.forEach { color ->
                            val argb = color.toArgb()
                            val selected = argb == themeColorArgb
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (selected) 3.dp else 0.dp,
                                        color = if (selected) Color.White else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { container.resourceManager.setThemeColor(argb) }
                            )
                        }
                    }
                }
            }
        }

        // Main Screen Background Wallpaper
        item(key = "main_bg", contentType = "bg_card") {
            Card(shape = cardShape, colors = cardColors, elevation = cardElevation, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("主界面背景壁纸", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(bgPresets, key = { it.first ?: "solid" }) { (spec, label) ->
                            FilterChip(
                                selected = mainBgSpec == spec,
                                onClick = { container.resourceManager.setMainBackgroundSpec(spec) },
                                label = { Text(label) }
                            )
                        }
                        items(importedWallpapers, key = { it.path }) { wp ->
                            val spec = "file:${wp.path}"
                            FilterChip(
                                selected = mainBgSpec == spec,
                                onClick = { container.resourceManager.setMainBackgroundSpec(spec) },
                                label = { Text("🖼 ${wp.name}") }
                            )
                        }
                    }
                }
            }
        }

        // Xueba App-Lock
        item(key = "xueba", contentType = "xueba_card") {
            Card(shape = cardShape, colors = cardColors, elevation = cardElevation, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("学霸锁机模式", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("拦截白名单外应用（纯本地 UsageStats）", fontSize = 12.sp, color = Color.Gray)
                        }
                        Switch(
                            checked = xuebaEnabled,
                            onCheckedChange = { enable ->
                                if (enable && (!hasUsage || !hasOverlay)) {
                                    onShowMessage("请先授予「使用情况访问」与「悬浮窗」权限")
                                } else {
                                    container.xuebaController.setEnabled(enable)
                                }
                            }
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(onClick = {
                            context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                        }) {
                            Text(if (hasUsage) "使用记录 ✓" else "授权使用记录", fontSize = 12.sp, maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(onClick = {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                )
                            )
                        }) {
                            Text(if (hasOverlay) "悬浮窗 ✓" else "授权悬浮窗", fontSize = 12.sp, maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(onClick = {
                            container.xuebaController.refreshInstalledApps()
                            showWhitelistDialog = true
                        }) {
                            Text("白名单 (${whitelist.size})", fontSize = 12.sp, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        // Local Resource Hub (SAF)
        item(key = "saf_hub", contentType = "saf_card") {
            Card(shape = cardShape, colors = cardColors, elevation = cardElevation, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("本地资源导入中心（SAF）", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(
                        "已导入：壁纸 ${importedWallpapers.size} · 音频 ${importedAudios.size} · 字体 ${importedFonts.size}",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { imagePicker.launch(arrayOf("image/*")) },
                            modifier = Modifier.weight(1f)
                        ) { Text("导入壁纸", fontSize = 12.sp) }
                        Button(
                            onClick = { audioPicker.launch(arrayOf("audio/*")) },
                            modifier = Modifier.weight(1f)
                        ) { Text("导入音频", fontSize = 12.sp) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { fontPicker.launch(arrayOf("*/*")) },
                            modifier = Modifier.weight(1f)
                        ) { Text("导入字体", fontSize = 12.sp) }
                        OutlinedButton(
                            onClick = { ttpackPicker.launch(arrayOf("application/zip", "*/*")) },
                            modifier = Modifier.weight(1f)
                        ) { Text("导入 .ttpack", fontSize = 12.sp) }
                    }
                }
            }
        }

        // Backup & Export (.tdbak / CSV / Markdown)
        item(key = "backup_export", contentType = "backup_card") {
            Card(shape = cardShape, colors = cardColors, elevation = cardElevation, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("离线备份与数据导出", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { backupExporter.launch("tomato_backup_${System.currentTimeMillis()}.tdbak") },
                            modifier = Modifier.weight(1f)
                        ) { Text("导出 .tdbak", fontSize = 12.sp) }
                        OutlinedButton(
                            onClick = { backupImporter.launch(arrayOf("*/*")) },
                            modifier = Modifier.weight(1f)
                        ) { Text("恢复 .tdbak", fontSize = 12.sp) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { csvExporter.launch("tomato_focus_${System.currentTimeMillis()}.csv") },
                            modifier = Modifier.weight(1f)
                        ) { Text("导出 CSV", fontSize = 12.sp) }
                        OutlinedButton(
                            onClick = { mdExporter.launch("tomato_focus_${System.currentTimeMillis()}.md") },
                            modifier = Modifier.weight(1f)
                        ) { Text("导出 Markdown", fontSize = 12.sp) }
                    }
                }
            }
        }

        // WebDAV Cloud Sync (Nutstore / Nextcloud / Alist)
        item(key = "webdav_sync", contentType = "webdav_card") {
            Card(shape = cardShape, colors = cardColors, elevation = cardElevation, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("WebDAV 云端同步", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text(
                                text = if (webDavConfig.isConfigured) {
                                    "已配置：${webDavConfig.username} · 目录 /${webDavConfig.remoteFolder}"
                                } else {
                                    "支持坚果云免费版 / Nextcloud / Alist 等"
                                },
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                        OutlinedButton(onClick = { showWebDavDialog = true }) {
                            Text(if (webDavConfig.isConfigured) "修改配置" else "配置", fontSize = 12.sp)
                        }
                    }

                    if (webDavConfig.lastSyncStatus.isNotBlank()) {
                        val timeStr = if (webDavConfig.lastSyncMillis > 0L) {
                            syncTimeFormatter.format(Date(webDavConfig.lastSyncMillis))
                        } else ""
                        Text(
                            text = if (timeStr.isNotBlank()) "$timeStr · ${webDavConfig.lastSyncStatus}" else webDavConfig.lastSyncStatus,
                            fontSize = 11.sp,
                            color = Color.Gray
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("专注完成后自动双向同步", fontSize = 13.sp)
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

                    Button(
                        enabled = !isSyncing,
                        onClick = {
                            if (!webDavConfig.isConfigured) {
                                showWebDavDialog = true
                            } else {
                                scope.launch {
                                    container.webDavSyncManager.twoWaySync()
                                        .onSuccess(onShowMessage)
                                        .onFailure { onShowMessage(it.message ?: "同步失败") }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("正在同步...", fontSize = 13.sp)
                        } else {
                            Text("立即双向同步（合并并上传）", fontSize = 13.sp)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            enabled = !isSyncing,
                            onClick = {
                                if (!webDavConfig.isConfigured) {
                                    showWebDavDialog = true
                                } else {
                                    scope.launch {
                                        container.webDavSyncManager.uploadOnly()
                                            .onSuccess(onShowMessage)
                                            .onFailure { onShowMessage(it.message ?: "上传失败") }
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("仅上传到云端", fontSize = 12.sp) }
                        OutlinedButton(
                            enabled = !isSyncing,
                            onClick = {
                                if (!webDavConfig.isConfigured) {
                                    showWebDavDialog = true
                                } else {
                                    scope.launch {
                                        container.webDavSyncManager.pullAndMergeOnly()
                                            .onSuccess(onShowMessage)
                                            .onFailure { onShowMessage(it.message ?: "拉取失败") }
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("仅拉取合并", fontSize = 12.sp) }
                    }
                    OutlinedButton(
                        enabled = !isSyncing,
                        onClick = {
                            if (!webDavConfig.isConfigured) {
                                showWebDavDialog = true
                            } else {
                                showOverwriteConfirmDialog = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "仅拉取（清空本地并覆盖为云端数据）",
                            fontSize = 12.sp,
                            color = Color(0xFFD32F2F)
                        )
                    }
                }
            }
        }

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
                                Text(app.packageName, fontSize = 11.sp, color = Color.Gray)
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
                        "以坚果云为例：服务器填 https://dav.jianguoyun.com/dav/ ，密码请使用网页端「安全选项 -> 第三方应用管理」生成的应用密码。",
                        fontSize = 11.sp,
                        color = Color.Gray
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
                                color = if (testStatus?.startsWith("连接成功") == true) Color(0xFF2E7D32) else Color(0xFFD32F2F),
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
