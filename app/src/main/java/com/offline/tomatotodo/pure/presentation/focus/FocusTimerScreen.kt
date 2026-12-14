package com.offline.tomatotodo.pure.presentation.focus

import android.app.Activity
import android.view.WindowManager
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.offline.tomatotodo.pure.R
import com.offline.tomatotodo.pure.domain.model.AmbientWallpaper
import com.offline.tomatotodo.pure.domain.model.AudioCategory
import com.offline.tomatotodo.pure.domain.model.ClockStyle
import com.offline.tomatotodo.pure.domain.model.FocusSessionState
import com.offline.tomatotodo.pure.infrastructure.audio.BuiltInAudioCatalog
import com.offline.tomatotodo.pure.infrastructure.timer.FocusTimerController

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
    onMinimize: () -> Unit
) {
    val snapshot by controller.snapshot.collectAsState()
    val clockStyle by controller.clockStyle.collectAsState()
    val wallpaper by controller.wallpaper.collectAsState()
    val activeChannels by controller.audioMixer.activeChannels.collectAsState()
    val isMuted by controller.audioMixer.isMuted.collectAsState()

    var keepScreenOn by remember { mutableStateOf(true) }
    var showAudioSheet by remember { mutableStateOf(false) }
    var showStyleSheet by remember { mutableStateOf(false) }
    var showWallpaperSheet by remember { mutableStateOf(false) }
    var showStopDialog by remember { mutableStateOf(false) }
    var abandonReason by remember { mutableStateOf("") }
    var mottoIndex by remember { mutableStateOf((0 until OFFLINE_MOTTOS.size).random()) }

    val context = LocalContext.current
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

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientWallpaperBackground(wallpaper = wallpaper)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.36f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Toolbar + Motto
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onMinimize) {
                        Icon(Icons.Default.Close, contentDescription = "返回列表", tint = Color.White)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = { showStyleSheet = true }) {
                            Icon(Icons.Default.Style, contentDescription = "时钟样式", tint = Color.White)
                        }
                        IconButton(onClick = { showWallpaperSheet = true }) {
                            Icon(Icons.Default.Wallpaper, contentDescription = "氛围壁纸", tint = Color.White)
                        }
                        IconButton(onClick = { keepScreenOn = !keepScreenOn }) {
                            Icon(
                                Icons.Default.WbSunny,
                                contentDescription = "屏幕常亮",
                                tint = if (keepScreenOn) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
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

            // Center Clock Face
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val statusLabel = when (snapshot.state) {
                    FocusSessionState.RUNNING -> "专注进行中"
                    FocusSessionState.PAUSED -> "已暂停"
                    FocusSessionState.RESTING -> "休息放松中"
                    FocusSessionState.IDLE -> "准备就绪"
                }
                FocusClockFace(
                    style = clockStyle,
                    displayMillis = snapshot.displayMillis,
                    progress = snapshot.progress,
                    todoName = snapshot.todoName.ifBlank { "专注任务" },
                    statusLabel = statusLabel
                )
                if (snapshot.remainingQueueCount > 0) {
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        color = Color.White.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "待办集队列 · 剩余 ${snapshot.remainingQueueCount} 项",
                            color = Color.White,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
                if (snapshot.state == FocusSessionState.RESTING) {
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(onClick = { controller.skipRest() }) {
                        Icon(Icons.Default.SkipNext, null, tint = Color.White)
                        Spacer(Modifier.width(6.dp))
                        Text("跳过休息", color = Color.White)
                    }
                }
            }

            // Bottom Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ControlCircleButton(
                    icon = {
                        Icon(
                            Icons.Default.MusicNote,
                            contentDescription = "白噪音",
                            tint = if (activeChannels.isNotEmpty()) Color(0xFF80CBC4) else Color.White
                        )
                    },
                    label = if (activeChannels.isEmpty()) "白噪音" else "混音(${activeChannels.size})",
                    onClick = { showAudioSheet = true }
                )

                if (snapshot.state == FocusSessionState.PAUSED) {
                    ControlCircleButton(
                        icon = { Icon(Icons.Default.PlayArrow, contentDescription = "继续", tint = Color.White) },
                        label = "继续",
                        large = true,
                        onClick = { controller.resume() }
                    )
                } else {
                    ControlCircleButton(
                        icon = { Icon(Icons.Default.Pause, contentDescription = "暂停", tint = Color.White) },
                        label = "暂停",
                        large = true,
                        onClick = { controller.pause() }
                    )
                }

                ControlCircleButton(
                    icon = { Icon(Icons.Default.Refresh, contentDescription = "重来", tint = Color.White) },
                    label = "重来",
                    onClick = { controller.restart() }
                )

                ControlCircleButton(
                    icon = { Icon(Icons.Default.Stop, contentDescription = "结束", tint = Color(0xFFFF8A80)) },
                    label = "结束",
                    onClick = { showStopDialog = true }
                )
            }
        }
    }

    if (showAudioSheet) {
        ModalBottomSheet(onDismissRequest = { showAudioSheet = false }) {
            AudioMixerSheetContent(
                activeChannels = activeChannels,
                isMuted = isMuted,
                onToggleTrack = { controller.audioMixer.toggleTrack(it) },
                onVolumeChange = { id, v -> controller.audioMixer.setVolume(id, v) },
                onToggleMute = { controller.audioMixer.toggleMute() },
                onStopAll = { controller.audioMixer.stopAll() }
            )
        }
    }

    if (showStyleSheet) {
        ModalBottomSheet(onDismissRequest = { showStyleSheet = false }) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("选择时钟样式（11 款）", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Spacer(Modifier.height(12.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(260.dp)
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
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showWallpaperSheet) {
        ModalBottomSheet(onDismissRequest = { showWallpaperSheet = false }) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("选择氛围壁纸", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Spacer(Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(AmbientWallpaper.entries) { wp ->
                        val selected = wp == wallpaper
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) Color(0xFF4285F4) else Color(0xFFF1F3F4),
                            modifier = Modifier.clickable {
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
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showStopDialog) {
        AlertDialog(
            onDismissRequest = { showStopDialog = false },
            title = { Text("结束本次专注？") },
            text = {
                Column {
                    Text("若提前结束倒计时，将记为放弃；正向计时可直接完成。")
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = abandonReason,
                        onValueChange = { abandonReason = it },
                        label = { Text("备注/放弃原因（可选）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val reason = abandonReason.trim()
                    abandonReason = ""
                    showStopDialog = false
                    controller.stop(reason)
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
    isMuted: Boolean,
    onToggleTrack: (com.offline.tomatotodo.pure.domain.model.AudioTrack) -> Unit,
    onVolumeChange: (String, Float) -> Unit,
    onToggleMute: () -> Unit,
    onStopAll: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf(AudioCategory.NATURE) }
    val filteredTracks = remember(selectedCategory) {
        BuiltInAudioCatalog.tracks.filter { it.category == selectedCategory }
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

        if (activeChannels.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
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
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat.title) }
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
private fun AmbientWallpaperBackground(wallpaper: AmbientWallpaper) {
    when (wallpaper) {
        AmbientWallpaper.FLOW_AURORA -> AnimatedAuroraBackground()
        AmbientWallpaper.COSMOS_STARFIELD -> AnimatedCosmosBackground()
        AmbientWallpaper.GINKGO_SKY -> AnimatedGinkgoBackground()
        AmbientWallpaper.CARD_1 -> StaticWallpaperImage(R.drawable.new_card_bg_1)
        AmbientWallpaper.CARD_2 -> StaticWallpaperImage(R.drawable.new_card_bg_2)
        AmbientWallpaper.CARD_3 -> StaticWallpaperImage(R.drawable.new_card_bg_3)
        AmbientWallpaper.CARD_4 -> StaticWallpaperImage(R.drawable.new_card_bg_4)
        AmbientWallpaper.CARD_5 -> StaticWallpaperImage(R.drawable.new_card_bg_5)
        AmbientWallpaper.SEASON_1 -> StaticWallpaperImage(R.drawable.season_card_card1)
        AmbientWallpaper.SEASON_2 -> StaticWallpaperImage(R.drawable.season_card_card2)
        AmbientWallpaper.SEASON_3 -> StaticWallpaperImage(R.drawable.season_card_card3)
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
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Reverse),
        label = "aurora_shift"
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF0F2027), Color(0xFF203A43), Color(0xFF2C5364)),
                start = Offset(0f, size.height * shift * 0.4f),
                end = Offset(size.width, size.height)
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFF00BFA5).copy(alpha = 0.28f), Color.Transparent)
            ),
            radius = size.maxDimension * 0.55f,
            center = Offset(size.width * (0.25f + 0.5f * shift), size.height * 0.35f)
        )
    }
}

@Composable
private fun AnimatedCosmosBackground() {
    val infinite = rememberInfiniteTransition(label = "cosmos")
    val twinkle by infinite.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Reverse),
        label = "cosmos_twinkle"
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF080A1A), Color(0xFF1A1446), Color(0xFF0E1B3A)))
        )
        for (i in 0 until 45) {
            val x = ((i * 73) % 100) / 100f * size.width
            val y = ((i * 41) % 100) / 100f * size.height
            val alpha = if (i % 2 == 0) twinkle else (1.3f - twinkle).coerceIn(0.2f, 1f)
            drawCircle(
                color = Color.White.copy(alpha = alpha * 0.75f),
                radius = ((i % 3) + 1).dp.toPx(),
                center = Offset(x, y)
            )
        }
    }
}

@Composable
private fun AnimatedGinkgoBackground() {
    val infinite = rememberInfiniteTransition(label = "ginkgo")
    val fall by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "ginkgo_fall"
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF283593), Color(0xFF5C6BC0), Color(0xFFFFCA28).copy(alpha = 0.35f)))
        )
        for (i in 0 until 14) {
            val x = (((i * 29) % 100) / 100f) * size.width
            val y = ((fall + i * 0.08f) % 1f) * size.height
            drawCircle(
                color = Color(0xFFFFD54F).copy(alpha = 0.55f),
                radius = 7.dp.toPx(),
                center = Offset(x, y)
            )
        }
    }
}
