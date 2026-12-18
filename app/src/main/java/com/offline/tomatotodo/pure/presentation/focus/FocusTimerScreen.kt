package com.offline.tomatotodo.pure.presentation.focus

import android.app.Activity
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.os.Build
import android.view.WindowManager
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.offline.tomatotodo.pure.R
import com.offline.tomatotodo.pure.domain.model.AmbientWallpaper
import com.offline.tomatotodo.pure.domain.model.AudioCategory
import com.offline.tomatotodo.pure.domain.model.AudioTrack
import com.offline.tomatotodo.pure.domain.model.ClockFontPreset
import com.offline.tomatotodo.pure.domain.model.ClockStyle
import com.offline.tomatotodo.pure.domain.model.FocusSessionState
import com.offline.tomatotodo.pure.infrastructure.audio.BuiltInAudioCatalog
import com.offline.tomatotodo.pure.infrastructure.importexport.LocalResourceAndBackupManager
import com.offline.tomatotodo.pure.infrastructure.timer.AudioScenePreset
import com.offline.tomatotodo.pure.infrastructure.timer.FocusTimerController
import java.io.File
import kotlin.math.roundToInt

private val CLOCK_COLOR_SWATCHES = listOf(
    0xFFFFFFFF.toInt(), // 纯白
    0xFFFFD54F.toInt(), // 暖金
    0xFF00E5FF.toInt(), // 极光青
    0xFF69F0AE.toInt(), // 薄荷绿
    0xFFFF80AB.toInt(), // 樱花粉
    0xFFFFAB40.toInt(), // 落日橙
    0xFFB388FF.toInt(), // 薰衣草紫
    0xFF263238.toInt()  // 深墨黑
)

private val OFFLINE_MOTTOS = listOf(
    "当你相信自己时，没有什么是不可能的。",
    "种一棵树最好的时间是十年前，其次是现在。",
    "心无旁骛，方得始终。",
    "每一次专注，都在雕刻更好的自己。",
    "流水不争先，争的是滔滔不绝。"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusTimerScreen(
    controller: FocusTimerController,
    resourceManager: LocalResourceAndBackupManager? = null,
    onMinimize: () -> Unit
) {
    val snapshot by controller.snapshot.collectAsState()
    val clockStyle by controller.clockStyle.collectAsState()
    val clockScale by controller.clockScale.collectAsState()
    val clockFontPreset by controller.clockFontPreset.collectAsState()
    val clockColorArgb by controller.clockColorArgb.collectAsState()
    val vibrationEnabled by controller.vibrationEnabled.collectAsState()
    val wallpaper by controller.wallpaper.collectAsState()
    val activeChannels by controller.audioMixer.activeChannels.collectAsState()
    val audioPresets by controller.audioPresets.collectAsState()
    val isMuted by controller.audioMixer.isMuted.collectAsState()

    val importedWallpapers by (resourceManager?.importedWallpapers
        ?: remember { kotlinx.coroutines.flow.MutableStateFlow(emptyList()) }).collectAsState()
    val selectedCustomWp by (resourceManager?.selectedCustomWallpaperPath
        ?: remember { kotlinx.coroutines.flow.MutableStateFlow<String?>(null) }).collectAsState()
    val importedFonts by (resourceManager?.importedFonts
        ?: remember { kotlinx.coroutines.flow.MutableStateFlow(emptyList()) }).collectAsState()
    val selectedCustomFontPath by (resourceManager?.selectedCustomFontPath
        ?: remember { kotlinx.coroutines.flow.MutableStateFlow<String?>(null) }).collectAsState()

    val customFontFamily = remember(selectedCustomFontPath, clockFontPreset) {
        val imported = selectedCustomFontPath?.let { path ->
            runCatching { FontFamily(Typeface.createFromFile(File(path))) }.getOrNull()
        }
        imported ?: when (clockFontPreset) {
            ClockFontPreset.DEFAULT -> null
            ClockFontPreset.DIGI -> FontFamily(Font(R.font.digi))
            ClockFontPreset.ITIM -> FontFamily(Font(R.font.itim_regular))
            ClockFontPreset.NUNITO -> FontFamily(Font(R.font.nunito_bold))
            ClockFontPreset.PTM -> FontFamily(Font(R.font.ptm55ft))
            ClockFontPreset.ROBOTO -> FontFamily(Font(R.font.roboto_bold))
        }
    }
    val clockAccentColor = Color(clockColorArgb)
    val customTracks = remember(importedWallpapers, resourceManager) {
        resourceManager?.customAudioTracks() ?: emptyList()
    }

    var keepScreenOn by remember { mutableStateOf(true) }
    var isLandscape by remember { mutableStateOf(false) }
    var standByMode by remember { mutableStateOf(false) }
    var showAudioSheet by remember { mutableStateOf(false) }
    var showStyleSheet by remember { mutableStateOf(false) }
    var showWallpaperSheet by remember { mutableStateOf(false) }
    var showStopDialog by remember { mutableStateOf(false) }
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var presetNameInput by remember { mutableStateOf("") }
    var abandonReason by remember { mutableStateOf("") }
    var focusNote by remember { mutableStateOf("") }
    var mottoIndex by remember { mutableStateOf((0 until OFFLINE_MOTTOS.size).random()) }

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val configuration = LocalConfiguration.current
    val currentlyLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    var prevSessionState by remember { mutableStateOf(snapshot.state) }
    var celebrationTrigger by remember { mutableStateOf(0) }
    LaunchedEffect(snapshot.state) {
        if (prevSessionState == FocusSessionState.RUNNING && snapshot.state == FocusSessionState.RESTING) {
            celebrationTrigger++
        }
        prevSessionState = snapshot.state
    }

    val moodOverlayColor by animateColorAsState(
        targetValue = if (snapshot.state == FocusSessionState.RESTING) {
            Color(0xFF004D40).copy(alpha = 0.45f)
        } else {
            Color.Black.copy(alpha = 0.36f)
        },
        animationSpec = tween(700),
        label = "mood_tint"
    )

    DisposableEffect(keepScreenOn) {
        val window = (context as? Activity)?.window
        if (keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    DisposableEffect(isLandscape) {
        val activity = context as? Activity
        activity?.requestedOrientation = if (isLandscape) {
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    val view = androidx.compose.ui.platform.LocalView.current
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        if (window != null) {
            WindowCompat.setDecorFitsSystemWindows(window, false)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                window.attributes = window.attributes.apply {
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                window.attributes = window.attributes.apply {
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
            WindowInsetsControllerCompat(window, view).apply {
                hide(WindowInsetsCompat.Type.systemBars())
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        }
        onDispose {
            if (window != null) {
                // Keep edge-to-edge and cutout drawing intact when returning to MainActivity
                WindowCompat.setDecorFitsSystemWindows(window, false)
                WindowInsetsControllerCompat(window, view).show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    val statusLabel = when (snapshot.state) {
        FocusSessionState.RUNNING -> "专注进行中"
        FocusSessionState.PAUSED -> "已暂停"
        FocusSessionState.RESTING -> "休息放松中"
        FocusSessionState.IDLE -> "准备就绪"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        if (vibrationEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        standByMode = !standByMode
                    }
                )
            }
    ) {
        if (selectedCustomWp != null) {
            val customBmp = remember(selectedCustomWp) {
                runCatching { BitmapFactory.decodeFile(selectedCustomWp) }.getOrNull()
            }
            if (customBmp != null) {
                val imgIsLandscape = customBmp.width > customBmp.height
                val orientationMatches = imgIsLandscape == currentlyLandscape
                if (orientationMatches) {
                    Image(
                        bitmap = customBmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    // Different orientation: darkened crop backdrop + sharp full-image fit in center
                    Image(
                        bitmap = customBmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.35f,
                        modifier = Modifier.fillMaxSize()
                    )
                    Image(
                        bitmap = customBmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                AmbientWallpaperBackground(wallpaper = wallpaper, isLandscape = currentlyLandscape)
            }
        } else {
            AmbientWallpaperBackground(wallpaper = wallpaper, isLandscape = currentlyLandscape)
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(moodOverlayColor)
        )
        FocusCompletionBurstOverlay(triggerKey = celebrationTrigger)

        if (standByMode) {
            // Pure fullscreen StandBy clock only (nothing else shown)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(clockScale) {
                        detectTransformGestures { _, _, zoom, _ ->
                            if (zoom != 1f) {
                                controller.selectClockScale((clockScale * zoom).coerceIn(0.6f, 1.6f))
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                val standbyScale = (clockScale * if (currentlyLandscape) 1.28f else 1.12f).coerceIn(0.6f, 1.9f)
                ScaledClockBox(scale = standbyScale) {
                    FocusClockFace(
                        style = clockStyle,
                        displayMillis = snapshot.displayMillis,
                        progress = snapshot.progress,
                        todoName = "",
                        statusLabel = "",
                        customFontFamily = customFontFamily,
                        accentColor = clockAccentColor,
                        minimalMode = true
                    )
                }
            }
        } else if (currentlyLandscape) {
            // Landscape two-pane focus layout
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxHeight()
                        .pointerInput(clockScale) {
                            detectTransformGestures { _, _, zoom, _ ->
                                if (zoom != 1f) {
                                    controller.selectClockScale((clockScale * zoom).coerceIn(0.6f, 1.6f))
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    ScaledClockBox(scale = clockScale) {
                        FocusClockFace(
                            style = clockStyle,
                            displayMillis = snapshot.displayMillis,
                            progress = snapshot.progress,
                            todoName = snapshot.todoName.ifBlank { "专注任务" },
                            statusLabel = statusLabel,
                            customFontFamily = customFontFamily,
                            accentColor = clockAccentColor
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(0.9f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TopToolbarRow(
                        keepScreenOn = keepScreenOn,
                        onMinimize = onMinimize,
                        onToggleOrientation = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            isLandscape = !isLandscape
                        },
                        onOpenStyle = { showStyleSheet = true },
                        onOpenWallpaper = { showWallpaperSheet = true },
                        onToggleKeepScreenOn = { keepScreenOn = !keepScreenOn }
                    )

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "“ ${OFFLINE_MOTTOS[mottoIndex]} ”",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 13.sp,
                            modifier = Modifier
                                .clickable { mottoIndex = (mottoIndex + 1) % OFFLINE_MOTTOS.size }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                        if (snapshot.remainingQueueCount > 0) {
                            Spacer(Modifier.height(6.dp))
                            QueueBadge(snapshot.remainingQueueCount)
                        }
                        if (snapshot.state == FocusSessionState.RESTING) {
                            Spacer(Modifier.height(8.dp))
                            SkipRestButton { controller.skipRest() }
                        }
                    }

                    BottomControlsRow(
                        state = snapshot.state,
                        activeTracksCount = activeChannels.size,
                        onOpenAudio = { showAudioSheet = true },
                        onPause = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            controller.pause()
                        },
                        onResume = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            controller.resume()
                        },
                        onRestart = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            controller.restart()
                        },
                        onStop = { showStopDialog = true }
                    )
                }
            }
        } else {
            // Portrait vertical focus layout
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                AnimatedVisibility(visible = !standByMode, enter = fadeIn(), exit = fadeOut()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        TopToolbarRow(
                            keepScreenOn = keepScreenOn,
                            onMinimize = onMinimize,
                            onToggleOrientation = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                isLandscape = !isLandscape
                            },
                            onOpenStyle = { showStyleSheet = true },
                            onOpenWallpaper = { showWallpaperSheet = true },
                            onToggleKeepScreenOn = { keepScreenOn = !keepScreenOn }
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "“ ${OFFLINE_MOTTOS[mottoIndex]} ”",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 14.sp,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .clickable { mottoIndex = (mottoIndex + 1) % OFFLINE_MOTTOS.size }
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .pointerInput(clockScale) {
                            detectTransformGestures { _, _, zoom, _ ->
                                if (zoom != 1f) {
                                    controller.selectClockScale((clockScale * zoom).coerceIn(0.6f, 1.6f))
                                }
                            }
                        }
                ) {
                    ScaledClockBox(scale = clockScale) {
                        FocusClockFace(
                            style = clockStyle,
                            displayMillis = snapshot.displayMillis,
                            progress = snapshot.progress,
                            todoName = snapshot.todoName.ifBlank { "专注任务" },
                            statusLabel = statusLabel,
                            customFontFamily = customFontFamily,
                            accentColor = clockAccentColor
                        )
                    }
                    if (snapshot.remainingQueueCount > 0) {
                        Spacer(Modifier.height(14.dp))
                        QueueBadge(snapshot.remainingQueueCount)
                    }
                    if (snapshot.state == FocusSessionState.RESTING) {
                        Spacer(Modifier.height(14.dp))
                        SkipRestButton { controller.skipRest() }
                    }
                }

                AnimatedVisibility(visible = !standByMode, enter = fadeIn(), exit = fadeOut()) {
                    BottomControlsRow(
                        state = snapshot.state,
                        activeTracksCount = activeChannels.size,
                        onOpenAudio = { showAudioSheet = true },
                        onPause = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            controller.pause()
                        },
                        onResume = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            controller.resume()
                        },
                        onRestart = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            controller.restart()
                        },
                        onStop = { showStopDialog = true }
                    )
                }
            }
        }
    }

    if (showAudioSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAudioSheet = false },
            sheetState = sheetState,
            sheetMaxWidth = if (currentlyLandscape) Dp.Unspecified else BottomSheetDefaults.SheetMaxWidth
        ) {
            AudioMixerSheetContent(
                activeChannels = activeChannels,
                presets = audioPresets,
                customTracks = customTracks,
                isMuted = isMuted,
                onToggleTrack = { controller.audioMixer.toggleTrack(it) },
                onVolumeChange = { id, v -> controller.audioMixer.setVolume(id, v) },
                onApplyPreset = { controller.applyAudioPreset(it) },
                onRequestSavePreset = { showSavePresetDialog = true },
                onToggleMute = { controller.audioMixer.toggleMute() },
                onStopAll = { controller.audioMixer.stopAll() }
            )
        }
    }

    if (showSavePresetDialog) {
        AlertDialog(
            onDismissRequest = { showSavePresetDialog = false },
            title = { Text("保存白噪音场景预设") },
            text = {
                OutlinedTextField(
                    value = presetNameInput,
                    onValueChange = { presetNameInput = it },
                    label = { Text("预设名称（如：深夜书房）") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    controller.saveCurrentAudioPreset(presetNameInput)
                    presetNameInput = ""
                    showSavePresetDialog = false
                }) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { showSavePresetDialog = false }) { Text("取消") }
            }
        )
    }

    if (showStyleSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showStyleSheet = false },
            sheetState = sheetState,
            sheetMaxWidth = if (currentlyLandscape) Dp.Unspecified else BottomSheetDefaults.SheetMaxWidth
        ) {
            val controlsBlock: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("时钟大小：${String.format("%.1fx", clockScale)}", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        TextButton(onClick = { controller.selectClockScale(1.0f) }) { Text("重置 1.0x") }
                    }
                    Slider(
                        value = clockScale,
                        onValueChange = { controller.selectClockScale(it) },
                        valueRange = 0.6f..1.6f
                    )
                    Text("时钟颜色", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(CLOCK_COLOR_SWATCHES) { argb ->
                            val selected = argb == clockColorArgb
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) Color(0xFF4285F4) else Color.Gray.copy(alpha = 0.4f),
                                        shape = CircleShape
                                    )
                                    .clickable { controller.selectClockColorArgb(argb) }
                            )
                        }
                    }
                    Text("时钟字体", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ClockFontPreset.entries) { fontPreset ->
                            val selected = selectedCustomFontPath == null && clockFontPreset == fontPreset
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    resourceManager?.setSelectedCustomFontPath(null)
                                    controller.selectClockFontPreset(fontPreset)
                                },
                                label = { Text(fontPreset.displayName) }
                            )
                        }
                        items(importedFonts) { fontRes ->
                            FilterChip(
                                selected = selectedCustomFontPath == fontRes.path,
                                onClick = { resourceManager?.setSelectedCustomFontPath(fontRes.path) },
                                label = { Text("自定义: ${fontRes.name}") }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("触觉与完成震动", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("按键反馈与计时结束时震动提醒", fontSize = 12.sp, color = Color.Gray)
                        }
                        Switch(
                            checked = vibrationEnabled,
                            onCheckedChange = { controller.setVibrationEnabled(it) }
                        )
                    }
                }
            }

            val styleGridBlock: @Composable (Modifier) -> Unit = { gridMod ->
                Column(modifier = gridMod) {
                    Text("选择时钟样式（11 款，支持双指捏合缩放）", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.height(8.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(if (currentlyLandscape) 200.dp else 210.dp)
                    ) {
                        items(ClockStyle.entries) { style ->
                            val selected = style == clockStyle
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) Color(0xFF4285F4) else Color(0xFFF1F3F4),
                                modifier = Modifier.clickable {
                                    controller.selectClockStyle(style)
                                    showStyleSheet = false
                                }
                            ) {
                                Text(
                                    text = style.displayName,
                                    color = if (selected) Color.White else Color.Black,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (currentlyLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .safeDrawingPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Box(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                        controlsBlock()
                    }
                    styleGridBlock(Modifier.weight(1f))
                }
            } else {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    controlsBlock()
                    Spacer(Modifier.height(12.dp))
                    styleGridBlock(Modifier.fillMaxWidth())
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    if (showWallpaperSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showWallpaperSheet = false },
            sheetState = sheetState,
            sheetMaxWidth = if (currentlyLandscape) Dp.Unspecified else BottomSheetDefaults.SheetMaxWidth
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("选择氛围壁纸", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Spacer(Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(AmbientWallpaper.entries) { wp ->
                        val selected = selectedCustomWp == null && wp == wallpaper
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) Color(0xFF4285F4) else Color(0xFFF1F3F4),
                            modifier = Modifier.clickable {
                                resourceManager?.setSelectedCustomWallpaperPath(null)
                                controller.selectWallpaper(wp)
                                showWallpaperSheet = false
                            }
                        ) {
                            Text(
                                text = if (wp.isDynamic) "✨ ${wp.displayName}" else wp.displayName,
                                color = if (selected) Color.White else Color.Black,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
                if (importedWallpapers.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    Text("已导入的本地壁纸", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(importedWallpapers) { wpRes ->
                            val selected = selectedCustomWp == wpRes.path
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) Color(0xFF26A69A) else Color(0xFFF1F3F4),
                                modifier = Modifier.clickable {
                                    resourceManager?.setSelectedCustomWallpaperPath(wpRes.path)
                                    showWallpaperSheet = false
                                }
                            ) {
                                Text(
                                    text = "🖼 ${wpRes.name}",
                                    color = if (selected) Color.White else Color.Black,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showStopDialog) {
        AlertDialog(
            onDismissRequest = { showStopDialog = false },
            title = { Text("结束本次专注？") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("若提前结束倒计时，将记为放弃；正向计时可直接完成。")
                    OutlinedTextField(
                        value = focusNote,
                        onValueChange = { focusNote = it },
                        label = { Text("专注心得 / 学习手账（可选）") },
                        singleLine = false,
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = abandonReason,
                        onValueChange = { abandonReason = it },
                        label = { Text("放弃原因（若提前结束，可选）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val reason = abandonReason.trim()
                    val note = focusNote.trim()
                    abandonReason = ""
                    focusNote = ""
                    showStopDialog = false
                    controller.stop(reason, note)
                    onMinimize()
                }) {
                    Text("确定结束")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStopDialog = false }) {
                    Text("继续专注")
                }
            }
        )
    }
}

@Composable
private fun TopToolbarRow(
    keepScreenOn: Boolean,
    onMinimize: () -> Unit,
    onToggleOrientation: () -> Unit,
    onOpenStyle: () -> Unit,
    onOpenWallpaper: () -> Unit,
    onToggleKeepScreenOn: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onMinimize) {
            Icon(Icons.Default.Close, contentDescription = "返回列表", tint = Color.White)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            IconButton(onClick = onToggleOrientation) {
                Icon(Icons.Default.ScreenRotation, contentDescription = "横竖屏切换", tint = Color.White)
            }
            IconButton(onClick = onOpenStyle) {
                Icon(Icons.Default.Style, contentDescription = "时钟样式与大小", tint = Color.White)
            }
            IconButton(onClick = onOpenWallpaper) {
                Icon(Icons.Default.Wallpaper, contentDescription = "氛围壁纸", tint = Color.White)
            }
            IconButton(onClick = onToggleKeepScreenOn) {
                Icon(
                    Icons.Default.WbSunny,
                    contentDescription = "屏幕常亮",
                    tint = if (keepScreenOn) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.5f)
                )
            }
        }
    }
}

@Composable
private fun QueueBadge(remainingCount: Int) {
    Surface(
        color = Color.White.copy(alpha = 0.18f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            text = "待办集队列 · 剩余 $remainingCount 项",
            color = Color.White,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun ScaledClockBox(
    scale: Float,
    content: @Composable () -> Unit
) {
    // Scale visually while also reserving the true scaled bounds so zoomed clocks never overlap adjacent buttons.
    Box(
        modifier = Modifier.layout { measurable, constraints ->
            val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
            val maxScaleW = if (constraints.hasBoundedWidth && placeable.width > 0) {
                constraints.maxWidth.toFloat() / placeable.width
            } else scale
            val maxScaleH = if (constraints.hasBoundedHeight && placeable.height > 0) {
                constraints.maxHeight.toFloat() / placeable.height
            } else scale
            val effectiveScale = minOf(scale, maxScaleW, maxScaleH).coerceAtLeast(0.4f)
            val scaledWidth = (placeable.width * effectiveScale).roundToInt()
            val scaledHeight = (placeable.height * effectiveScale).roundToInt()
            layout(scaledWidth, scaledHeight) {
                val x = (scaledWidth - placeable.width) / 2
                val y = (scaledHeight - placeable.height) / 2
                placeable.placeRelativeWithLayer(x, y) {
                    scaleX = effectiveScale
                    scaleY = effectiveScale
                }
            }
        },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun SkipRestButton(onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.Black.copy(alpha = 0.25f)),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
    ) {
        Icon(Icons.Default.SkipNext, null, tint = Color.White)
        Spacer(Modifier.width(6.dp))
        Text("跳过休息", color = Color.White)
    }
}

@Composable
private fun BottomControlsRow(
    state: FocusSessionState,
    activeTracksCount: Int,
    onOpenAudio: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onStop: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ControlCircleButton(
            icon = {
                Icon(
                    Icons.Default.MusicNote,
                    contentDescription = "白噪音",
                    tint = if (activeTracksCount > 0) Color(0xFF80CBC4) else Color.White
                )
            },
            label = if (activeTracksCount == 0) "白噪音" else "混音($activeTracksCount)",
            onClick = onOpenAudio
        )

        if (state == FocusSessionState.PAUSED) {
            ControlCircleButton(
                icon = { Icon(Icons.Default.PlayArrow, contentDescription = "继续", tint = Color.White) },
                label = "继续",
                large = true,
                onClick = onResume
            )
        } else {
            ControlCircleButton(
                icon = { Icon(Icons.Default.Pause, contentDescription = "暂停", tint = Color.White) },
                label = "暂停",
                large = true,
                onClick = onPause
            )
        }

        ControlCircleButton(
            icon = { Icon(Icons.Default.Refresh, contentDescription = "重来", tint = Color.White) },
            label = "重来",
            onClick = onRestart
        )

        ControlCircleButton(
            icon = { Icon(Icons.Default.Stop, contentDescription = "结束", tint = Color(0xFFFF8A80)) },
            label = "结束",
            onClick = onStop
        )
    }
}

@Composable
private fun ControlCircleButton(
    icon: @Composable () -> Unit,
    label: String,
    large: Boolean = false,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(if (large) 62.dp else 48.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = if (large) 0.24f else 0.14f))
                .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
        Spacer(Modifier.height(4.dp))
        Text(label, color = Color.White.copy(alpha = 0.88f), fontSize = 11.sp)
    }
}

@Composable
private fun AudioMixerSheetContent(
    activeChannels: List<com.offline.tomatotodo.pure.domain.model.MixerChannel>,
    presets: List<AudioScenePreset>,
    customTracks: List<AudioTrack>,
    isMuted: Boolean,
    onToggleTrack: (AudioTrack) -> Unit,
    onVolumeChange: (String, Float) -> Unit,
    onApplyPreset: (AudioScenePreset) -> Unit,
    onRequestSavePreset: () -> Unit,
    onToggleMute: () -> Unit,
    onStopAll: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf(AudioCategory.NATURE) }
    var showImportedTab by remember { mutableStateOf(false) }
    val filteredTracks = remember(selectedCategory, showImportedTab, customTracks) {
        if (showImportedTab) customTracks
        else BuiltInAudioCatalog.tracks.filter { it.category == selectedCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("离线白噪音混音台（最多 3 轨）", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Row {
                if (activeChannels.isNotEmpty()) {
                    IconButton(onClick = onRequestSavePreset) {
                        Icon(Icons.Default.BookmarkAdd, contentDescription = "存为预设")
                    }
                }
                IconButton(onClick = onToggleMute) {
                    Icon(
                        if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                        contentDescription = "静音切换"
                    )
                }
                if (activeChannels.isNotEmpty()) {
                    TextButton(onClick = onStopAll) { Text("全部停止") }
                }
            }
        }

        if (presets.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(presets) { preset ->
                    FilterChip(
                        selected = false,
                        onClick = { onApplyPreset(preset) },
                        label = { Text("🎧 ${preset.name}") }
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        if (activeChannels.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            activeChannels.forEach { ch ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(ch.track.title, modifier = Modifier.width(76.dp), fontSize = 13.sp)
                    Slider(
                        value = ch.volume,
                        onValueChange = { onVolumeChange(ch.track.id, it) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AudioCategory.entries.forEach { cat ->
                FilterChip(
                    selected = !showImportedTab && selectedCategory == cat,
                    onClick = {
                        showImportedTab = false
                        selectedCategory = cat
                    },
                    label = { Text(cat.title) }
                )
            }
            if (customTracks.isNotEmpty()) {
                FilterChip(
                    selected = showImportedTab,
                    onClick = { showImportedTab = true },
                    label = { Text("我的导入(${customTracks.size})") }
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.height(190.dp)
        ) {
            items(filteredTracks) { track ->
                val isActive = activeChannels.any { it.track.id == track.id }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isActive) Color(0xFF26A69A) else Color(0xFFF1F3F4),
                    modifier = Modifier.clickable { onToggleTrack(track) }
                ) {
                    Text(
                        text = track.title,
                        color = if (isActive) Color.White else Color.Black,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AmbientWallpaperBackground(wallpaper: AmbientWallpaper, isLandscape: Boolean = false) {
    when (wallpaper) {
        AmbientWallpaper.AI_TWILIGHT_OCEAN -> StaticWallpaperImage(
            if (isLandscape) R.drawable.bg_twilight_ocean else R.drawable.bg_twilight_ocean_port
        )
        AmbientWallpaper.AI_MOON_LAKE -> StaticWallpaperImage(
            if (isLandscape) R.drawable.bg_moon_lake else R.drawable.bg_moon_lake_port
        )
        AmbientWallpaper.AI_SEA_SALT_DAWN -> if (isLandscape) {
            SeaSaltDawnVectorBackground()
        } else {
            StaticWallpaperImage(R.drawable.bg_sea_salt_dawn_port)
        }
        AmbientWallpaper.AI_STARRY_ALPINE -> StaticWallpaperImage(
            if (isLandscape) R.drawable.bg_starry_alpine else R.drawable.bg_starry_alpine_port
        )
        AmbientWallpaper.MAC_PASTEL_DAWN -> if (isLandscape) {
            StaticWallpaperImage(R.drawable.bg_pastel_clouds)
        } else {
            PastelDawnVectorBackground()
        }
        AmbientWallpaper.MAC_WAVE_FLOW -> MorandiWaveVectorBackground()
        AmbientWallpaper.FLOW_AURORA -> AnimatedAuroraBackground()
        AmbientWallpaper.COSMOS_STARFIELD -> AnimatedCosmosBackground()
        AmbientWallpaper.GINKGO_SKY -> AnimatedGinkgoBackground()
    }
}

@Composable
private fun SeaSaltDawnVectorBackground() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFFF6E7E3), Color(0xFFE6EEF0), Color(0xFFB8DCD8), Color(0xFF81B6B5))
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFFFF4E6).copy(alpha = 0.55f), Color.Transparent)
            ),
            radius = size.maxDimension * 0.5f,
            center = Offset(size.width * 0.5f, size.height * 0.38f)
        )
    }
}

@Composable
private fun MorandiWaveVectorBackground() {
    val infinite = rememberInfiniteTransition(label = "morandi_wave")
    val shift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(11000, easing = LinearEasing), RepeatMode.Reverse),
        label = "wave_shift"
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF1F243D), Color(0xFF393E6F)))
        )
        val layers = listOf(
            0.35f to Color(0xFF565C92),
            0.52f to Color(0xFF7D6B9E),
            0.68f to Color(0xFFB388A8),
            0.84f to Color(0xFFD9A7B0)
        )
        layers.forEachIndexed { idx, (baseY, col) ->
            val y = h * baseY + (shift - 0.5f) * 28f * (idx + 1) * 0.4f
            val path = Path().apply {
                moveTo(0f, y)
                cubicTo(w * 0.3f, y - 90f, w * 0.7f, y + 90f, w, y - 20f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(path = path, color = col.copy(alpha = 0.88f))
        }
    }
}

@Composable
private fun PastelDawnVectorBackground() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF4A5580), Color(0xFF8E7C9F), Color(0xFFD69F9E), Color(0xFFF3C6B6))
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFFFE5D9).copy(alpha = 0.45f), Color.Transparent)
            ),
            radius = size.maxDimension * 0.55f,
            center = Offset(size.width * 0.5f, size.height * 0.65f)
        )
    }
}

@Composable
private fun StaticWallpaperImage(resId: Int) {
    Image(
        painter = painterResource(id = resId),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun AnimatedAuroraBackground() {
    val infinite = rememberInfiniteTransition(label = "aurora")
    val shift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse),
        label = "aurora_shift"
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF0B132B), Color(0xFF1C2541), Color(0xFF3A506B)),
                start = Offset(0f, size.height * shift * 0.3f),
                end = Offset(size.width, size.height)
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFF5BC0BE).copy(alpha = 0.42f), Color.Transparent)
            ),
            radius = size.maxDimension * 0.65f,
            center = Offset(size.width * (0.2f + 0.6f * shift), size.height * 0.3f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFF7B2CBF).copy(alpha = 0.32f), Color.Transparent)
            ),
            radius = size.maxDimension * 0.55f,
            center = Offset(size.width * (0.85f - 0.5f * shift), size.height * 0.72f)
        )
    }
}

@Composable
private fun AnimatedCosmosBackground() {
    val infinite = rememberInfiniteTransition(label = "cosmos")
    val twinkle by infinite.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3800, easing = LinearEasing), RepeatMode.Reverse),
        label = "cosmos_twinkle"
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF070B19), Color(0xFF17113B), Color(0xFF0A192F)))
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFF6366F1).copy(alpha = 0.28f), Color.Transparent)
            ),
            radius = size.maxDimension * 0.55f,
            center = Offset(size.width * 0.3f, size.height * 0.35f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFEC4899).copy(alpha = 0.20f), Color.Transparent)
            ),
            radius = size.maxDimension * 0.5f,
            center = Offset(size.width * 0.75f, size.height * 0.68f)
        )
        for (i in 0 until 60) {
            val x = ((i * 73 + 11) % 100) / 100f * size.width
            val y = ((i * 41 + 19) % 100) / 100f * size.height
            val alpha = if (i % 2 == 0) twinkle else (1.25f - twinkle).coerceIn(0.2f, 0.9f)
            drawCircle(
                color = Color.White.copy(alpha = alpha * 0.75f),
                radius = if (i % 7 == 0) 2.2.dp.toPx() else 1.1.dp.toPx(),
                center = Offset(x, y)
            )
        }
    }
}

@Composable
private fun AnimatedGinkgoBackground() {
    val infinite = rememberInfiniteTransition(label = "ginkgo")
    val shift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(10000, easing = LinearEasing), RepeatMode.Reverse),
        label = "ginkgo_shift"
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.linearGradient(
                listOf(Color(0xFF2D1E2F), Color(0xFF4E2A3A), Color(0xFFB56576), Color(0xFFE56B6F))
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFFFD166).copy(alpha = 0.38f), Color.Transparent)
            ),
            radius = size.maxDimension * 0.6f,
            center = Offset(size.width * (0.3f + 0.4f * shift), size.height * 0.28f)
        )
    }
}

@Composable
private fun FocusCompletionBurstOverlay(triggerKey: Int) {
    if (triggerKey <= 0) return
    val progress = remember(triggerKey) { Animatable(0f) }
    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2000, easing = FastOutSlowInEasing)
        )
    }
    if (progress.value >= 1f) return
    val palette = remember {
        listOf(
            Color(0xFFF39C7E),
            Color(0xFF9AC2B0),
            Color(0xFFE7C98A),
            Color(0xFF9DB4CE),
            Color.White
        )
    }
    val particles = remember(triggerKey) {
        List(28) { idx ->
            val angle = (idx * (360.0 / 28.0) + (idx % 3) * 5.0) * kotlin.math.PI / 180.0
            val speed = 0.28f + (idx % 5) * 0.11f
            val radius = (3 + idx % 4).toFloat()
            Triple(angle, speed, radius to palette[idx % palette.size])
        }
    }
    val t = progress.value
    val alpha = (1f - t).coerceIn(0f, 1f)
    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.46f
            val maxSpread = size.minDimension * 0.55f
            particles.forEach { (angle, speed, style) ->
                val (radDp, color) = style
                val dist = maxSpread * speed * t
                val px = cx + (kotlin.math.cos(angle) * dist).toFloat()
                val py = cy + (kotlin.math.sin(angle) * dist).toFloat() + (60.dp.toPx() * t * t)
                drawCircle(
                    color = color.copy(alpha = alpha * 0.9f),
                    radius = radDp.dp.toPx() * (1f - t * 0.35f),
                    center = Offset(px, py)
                )
            }
        }
    }
}
