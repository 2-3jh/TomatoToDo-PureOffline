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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.offline.tomatotodo.pure.AppContainer
import com.offline.tomatotodo.pure.presentation.theme.PresetSwatchColors
import kotlinx.coroutines.launch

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

    var showWhitelistDialog by remember { mutableStateOf(false) }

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
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Theme Color Picker + Dark Mode Toggle
        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
        item {
            val presets = listOf(
                null to "纯色默认",
                "res:twilight_port" to "暮色灯塔",
                "res:spring" to "春日樱林",
                "res:summer" to "盛夏海风",
                "res:autumn" to "秋枫晚照",
                "res:winter" to "冬雪静谧",
                "res:anime" to "漫画星空",
                "res:minimal" to "极简留白"
            )
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("主界面背景壁纸", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(presets) { (spec, label) ->
                            FilterChip(
                                selected = mainBgSpec == spec,
                                onClick = { container.resourceManager.setMainBackgroundSpec(spec) },
                                label = { Text(label) }
                            )
                        }
                        items(importedWallpapers) { wp ->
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
        item {
            val hasUsage = container.xuebaController.hasUsageStatsPermission()
            val hasOverlay = container.xuebaController.hasOverlayPermission()
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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

        // Main Screen Background Wallpaper
        item {
            val presets = listOf(
                null to "纯色默认",
                "res:twilight_port" to "暮色灯塔",
                "res:spring" to "春日樱林",
                "res:summer" to "盛夏海风",
                "res:autumn" to "秋枫晚照",
                "res:winter" to "冬雪静谧",
                "res:anime" to "漫画星空",
                "res:minimal" to "极简留白"
            )
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("主界面背景壁纸", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(presets) { (spec, label) ->
                            FilterChip(
                                selected = mainBgSpec == spec,
                                onClick = { container.resourceManager.setMainBackgroundSpec(spec) },
                                label = { Text(label) }
                            )
                        }
                        items(importedWallpapers) { wp ->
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

        // Local Resource Hub (SAF)
        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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

        // Main Screen Background Wallpaper
        item {
            val presets = listOf(
                null to "纯色默认",
                "res:twilight_port" to "暮色灯塔",
                "res:spring" to "春日樱林",
                "res:summer" to "盛夏海风",
                "res:autumn" to "秋枫晚照",
                "res:winter" to "冬雪静谧",
                "res:anime" to "漫画星空",
                "res:minimal" to "极简留白"
            )
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("主界面背景壁纸", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(presets) { (spec, label) ->
                            FilterChip(
                                selected = mainBgSpec == spec,
                                onClick = { container.resourceManager.setMainBackgroundSpec(spec) },
                                label = { Text(label) }
                            )
                        }
                        items(importedWallpapers) { wp ->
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

        // Backup & Export (.tdbak / CSV / Markdown)
        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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

        // Main Screen Background Wallpaper
        item {
            val presets = listOf(
                null to "纯色默认",
                "res:twilight_port" to "暮色灯塔",
                "res:spring" to "春日樱林",
                "res:summer" to "盛夏海风",
                "res:autumn" to "秋枫晚照",
                "res:winter" to "冬雪静谧",
                "res:anime" to "漫画星空",
                "res:minimal" to "极简留白"
            )
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("主界面背景壁纸", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(presets) { (spec, label) ->
                            FilterChip(
                                selected = mainBgSpec == spec,
                                onClick = { container.resourceManager.setMainBackgroundSpec(spec) },
                                label = { Text(label) }
                            )
                        }
                        items(importedWallpapers) { wp ->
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
}
