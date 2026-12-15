package com.offline.tomatotodo.pure.presentation.stats

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.offline.tomatotodo.pure.application.stats.AchievementBadge
import com.offline.tomatotodo.pure.application.stats.DailyTrendPoint
import com.offline.tomatotodo.pure.application.stats.FocusStatsCalculator
import com.offline.tomatotodo.pure.application.stats.FutureEventCalculator
import com.offline.tomatotodo.pure.application.stats.PieSlice
import com.offline.tomatotodo.pure.application.stats.StatsPeriod
import com.offline.tomatotodo.pure.domain.model.FutureEvent
import com.offline.tomatotodo.pure.domain.model.FutureRepeatCycle
import com.offline.tomatotodo.pure.infrastructure.export.LocalCheckInPosterGenerator
import com.offline.tomatotodo.pure.infrastructure.importexport.LocalResourceAndBackupManager
import com.offline.tomatotodo.pure.presentation.theme.PresetSwatchColors
import com.offline.tomatotodo.pure.presentation.todo.TodoViewModel
import kotlin.math.max

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatsAndCheckInScreen(
    viewModel: TodoViewModel,
    resourceManager: LocalResourceAndBackupManager? = null,
    onShowMessage: (String) -> Unit
) {
    val allRecords by viewModel.allFocusRecords.collectAsState()
    val futureEvents by viewModel.futureEvents.collectAsState()
    val todayEpochDay = remember(allRecords) { viewModel.currentEpochDay() }
    val selectedCustomWp by (resourceManager?.selectedCustomWallpaperPath
        ?: remember { kotlinx.coroutines.flow.MutableStateFlow<String?>(null) }).collectAsState()

    var period by remember { mutableStateOf(StatsPeriod.TODAY) }
    var showAddEventDialog by remember { mutableStateOf(false) }
    var posterBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val summary = remember(allRecords, period, todayEpochDay) {
        FocusStatsCalculator.compute(allRecords, period, todayEpochDay)
    }
    val todaySummary = remember(allRecords, todayEpochDay) {
        FocusStatsCalculator.compute(allRecords, StatsPeriod.TODAY, todayEpochDay)
    }
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Period Filter
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatsPeriod.entries.forEach { p ->
                    FilterChip(
                        selected = period == p,
                        onClick = { period = p },
                        label = { Text(p.title) }
                    )
                }
            }
        }

        // KPI Summary Card
        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    KpiCell("专注时长", "${summary.totalMinutes}m")
                    KpiCell("完成次数", "${summary.completedCount}")
                    KpiCell("连续天数", "${summary.streakDays}天")
                    KpiCell("总天数", "${summary.totalFocusDays}天")
                }
            }
        }

        // Local Check-In Poster Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("本地专注打卡海报", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            "连续 ${todaySummary.streakDays} 天 · 今日 ${todaySummary.totalMinutes} 分钟",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    Button(onClick = {
                        posterBitmap = LocalCheckInPosterGenerator.renderPosterBitmap(
                            todayMinutes = todaySummary.totalMinutes,
                            streakDays = todaySummary.streakDays,
                            totalDays = todaySummary.totalFocusDays,
                            quote = "心无旁骛，方得始终。",
                            customBgPath = selectedCustomWp
                        )
                    }) {
                        Icon(Icons.Default.PhotoCamera, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("生成海报")
                    }
                }
            }
        }

        // GitHub-style 140-Day Heatmap & Achievement Badges
        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("坚持轨迹热力图（近 20 周）", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.height(10.dp))
                    GitHubHeatmapGrid(summary.heatmap140)
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    val unlockedCount = summary.achievements.count { it.unlocked }
                    Text("本地成就徽章（$unlockedCount/${summary.achievements.size}）", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        summary.achievements.forEach { badge ->
                            AchievementChip(badge)
                        }
                    }
                }
            }
        }

        // Pie Chart
        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("专注分布（按待办）", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.height(12.dp))
                    FocusPieChart(summary.pieSlices)
                }
            }
        }

        // 30-Day Line Chart
        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("近 30 天专注趋势（分钟）", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.height(12.dp))
                    DailyTrendLineChart(summary.dailyTrend30)
                }
            }
        }

        // Weekly Heatmap + 24h Distribution
        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("星期专注热力分布", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.height(10.dp))
                    WeekdayHeatmapRow(summary.weekdayMinutes)
                    Spacer(Modifier.height(16.dp))
                    Text("24 小时专注分布", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.height(10.dp))
                    HourlyBarChart(summary.hourlyMinutes)
                }
            }
        }

        // Future Countdown Events
        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("未来倒计时", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        IconButton(onClick = { showAddEventDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = "添加未来倒计时")
                        }
                    }
                    if (futureEvents.isEmpty()) {
                        Text("暂无目标日，点击右上角 + 添加考研/考试/旅行倒计时", fontSize = 13.sp, color = Color.Gray)
                    } else {
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            futureEvents.forEach { ev ->
                                FutureEventRow(
                                    event = ev,
                                    todayEpochDay = todayEpochDay,
                                    onDelete = { viewModel.deleteFutureEvent(ev.id) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Focus Notes Timeline (Study Journal)
        item {
            val notedRecords = remember(allRecords) {
                allRecords.filter { it.note.isNotBlank() || !it.abandoned }.take(15)
            }
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("专注心得时间轴（学习手账）", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.height(8.dp))
                    if (notedRecords.isEmpty()) {
                        Text("完成专注并写下一句心得后，将在这里形成学习手账时间轴。", fontSize = 13.sp, color = Color.Gray)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            notedRecords.forEach { rec ->
                                val timeText = remember(rec.endedAtMillis) {
                                    java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.CHINA)
                                        .format(java.util.Date(rec.endedAtMillis))
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(rec.todoNameSnapshot, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                            Text("$timeText · ${rec.durationMinutes}m", fontSize = 11.sp, color = Color.Gray)
                                        }
                                        if (rec.note.isNotBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(rec.note, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddEventDialog) {
        AddFutureEventDialog(
            todayEpochDay = todayEpochDay,
            onDismiss = { showAddEventDialog = false },
            onConfirm = { title, targetEpochDay, colorArgb, repeatCycle ->
                viewModel.createFutureEvent(title, targetEpochDay, colorArgb, repeatCycle) {
                    showAddEventDialog = false
                }
            }
        )
    }

    posterBitmap?.let { bmp ->
        AlertDialog(
            onDismissRequest = { posterBitmap = null },
            title = { Text("打卡海报预览") },
            text = {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "打卡海报",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val res = LocalCheckInPosterGenerator.saveBitmapToGallery(context, bmp)
                    posterBitmap = null
                    res.onSuccess { path -> onShowMessage("已保存打卡海报：$path") }
                        .onFailure { err -> onShowMessage("保存失败：${err.message}") }
                }) {
                    Text("保存到相册")
                }
            },
            dismissButton = {
                TextButton(onClick = { posterBitmap = null }) { Text("关闭") }
            }
        )
    }
}

@Composable
private fun KpiCell(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(2.dp))
        Text(label, fontSize = 12.sp, color = Color.Gray)
    }
}

@Composable
private fun FocusPieChart(slices: List<PieSlice>) {
    if (slices.isEmpty()) {
        Text("当前时段暂无已完成专注记录", fontSize = 13.sp, color = Color.Gray)
        return
    }
    val total = max(1, slices.sumOf { it.minutes })
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Canvas(modifier = Modifier.size(130.dp)) {
            var startAngle = -90f
            slices.forEach { s ->
                val sweep = 360f * (s.minutes.toFloat() / total)
                drawArc(
                    color = Color(s.colorArgb),
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    style = Stroke(width = 24.dp.toPx(), cap = StrokeCap.Butt)
                )
                startAngle += sweep
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
            slices.forEach { s ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(s.colorArgb))
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("${s.label} (${s.minutes}m)", fontSize = 12.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun DailyTrendLineChart(points: List<DailyTrendPoint>) {
    val maxVal = max(10, points.maxOfOrNull { it.minutes } ?: 10)
    val lineColor = MaterialTheme.colorScheme.primary
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
    ) {
        if (points.size < 2) return@Canvas
        val stepX = size.width / (points.size - 1)
        val path = Path()
        points.forEachIndexed { idx, pt ->
            val x = idx * stepX
            val y = size.height - (pt.minutes.toFloat() / maxVal) * (size.height - 16f) - 8f
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            if (pt.minutes > 0) {
                drawCircle(color = lineColor, radius = 3.5.dp.toPx(), center = Offset(x, y))
            }
        }
        drawPath(path = path, color = lineColor, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
private fun WeekdayHeatmapRow(weekdayMinutes: List<Int>) {
    val labels = listOf("一", "二", "三", "四", "五", "六", "日")
    val maxVal = max(1, weekdayMinutes.maxOrNull() ?: 1)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        labels.forEachIndexed { idx, dayLabel ->
            val mins = weekdayMinutes.getOrElse(idx) { 0 }
            val ratio = (mins.toFloat() / maxVal).coerceIn(0f, 1f)
            val cellColor = if (mins == 0) Color(0xFFEEEEEE) else Color(0xFF4285F4).copy(alpha = 0.25f + 0.75f * ratio)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(cellColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text("${mins}m", fontSize = 10.sp, color = if (ratio > 0.5f) Color.White else Color.DarkGray)
                }
                Spacer(Modifier.height(4.dp))
                Text("周$dayLabel", fontSize = 11.sp, color = Color.Gray)
            }
        }
    }
}

@Composable
private fun HourlyBarChart(hourlyMinutes: List<Int>) {
    val maxVal = max(1, hourlyMinutes.maxOrNull() ?: 1)
    val barColor = MaterialTheme.colorScheme.secondary
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
    ) {
        val barWidth = size.width / 24f
        hourlyMinutes.forEachIndexed { hr, mins ->
            val h = (mins.toFloat() / maxVal) * (size.height - 8f)
            drawRect(
                color = if (mins > 0) barColor else Color(0xFFEEEEEE),
                topLeft = Offset(hr * barWidth + 2f, size.height - max(4f, h)),
                size = Size((barWidth - 4f).coerceAtLeast(2f), max(4f, h))
            )
        }
    }
}

@Composable
private fun FutureEventRow(
    event: FutureEvent,
    todayEpochDay: Long,
    onDelete: () -> Unit
) {
    val (badge, dateStr) = remember(event, todayEpochDay) {
        FutureEventCalculator.formatCountdownBadge(event, todayEpochDay)
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(event.colorArgb).copy(alpha = 0.14f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                val cycleLabel = if (event.repeatCycle == FutureRepeatCycle.NONE) "" else " · ${event.repeatCycle.displayName}"
                Text("${event.title}$cycleLabel", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text("$badge · $dateStr", fontSize = 13.sp, color = Color(event.colorArgb), fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "删除", tint = Color.Gray)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddFutureEventDialog(
    todayEpochDay: Long,
    onDismiss: () -> Unit,
    onConfirm: (String, Long, Int, FutureRepeatCycle) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var targetEpochDay by remember { mutableStateOf(todayEpochDay + 30L) }
    var repeatCycle by remember { mutableStateOf(FutureRepeatCycle.NONE) }
    var selectedColor by remember { mutableStateOf(PresetSwatchColors.first()) }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("新建未来倒计时") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("事件名称（如：期末考试 / 纪念日）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("目标日期：${FutureEventCalculator.formatEpochDay(targetEpochDay)}（点击选择）")
                }
                Text("重复周期", fontSize = 12.sp, color = Color.Gray)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FutureRepeatCycle.entries.forEach { cycle ->
                        FilterChip(
                            selected = repeatCycle == cycle,
                            onClick = { repeatCycle = cycle },
                            label = { Text(cycle.displayName) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PresetSwatchColors.take(5).forEach { color ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(color)
                                .clickable { selectedColor = color }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val clean = title.trim()
                if (clean.isNotEmpty()) {
                    onConfirm(clean, targetEpochDay, selectedColor.toArgb(), repeatCycle)
                }
            }) { Text("创建") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = FutureEventCalculator.utcMillisFromEpochDay(targetEpochDay)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        targetEpochDay = FutureEventCalculator.epochDayFromUtcMillis(millis)
                    }
                    showDatePicker = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("取消") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}


@Composable
private fun GitHubHeatmapGrid(cells: List<DailyTrendPoint>) {
    val weeks = remember(cells) { cells.chunked(7) }
    val maxMins = max(25, cells.maxOfOrNull { it.minutes } ?: 25)
    val listState = rememberLazyListState()
    LaunchedEffect(weeks.size) {
        if (weeks.isNotEmpty()) {
            listState.scrollToItem(weeks.lastIndex)
        }
    }
    LazyRow(
        state = listState,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items(weeks) { week ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                week.forEach { pt ->
                    val ratio = (pt.minutes.toFloat() / maxMins).coerceIn(0f, 1f)
                    val color = when {
                        pt.minutes <= 0 -> Color(0xFFEBEDF0)
                        ratio < 0.25f -> Color(0xFF9BE9A8)
                        ratio < 0.55f -> Color(0xFF40C463)
                        ratio < 0.8f -> Color(0xFF30A14E)
                        else -> Color(0xFF216E39)
                    }
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(color)
                    )
                }
            }
        }
    }
}

@Composable
private fun AchievementChip(badge: AchievementBadge) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (badge.unlocked) Color(0xFFFFF8E1) else Color(0xFFF3F4F6)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = if (badge.unlocked) "🏆 ${badge.title}" else "🔒 ${badge.title}",
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = if (badge.unlocked) Color(0xFFE65100) else Color.Gray
            )
            Text(
                text = badge.description,
                fontSize = 11.sp,
                color = if (badge.unlocked) Color(0xFF6D4C41) else Color.Gray.copy(alpha = 0.7f)
            )
        }
    }
}
