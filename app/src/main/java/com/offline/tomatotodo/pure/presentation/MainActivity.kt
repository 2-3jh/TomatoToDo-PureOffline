package com.offline.tomatotodo.pure.presentation

import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.offline.tomatotodo.pure.R
import com.offline.tomatotodo.pure.TomatoPureApp
import com.offline.tomatotodo.pure.domain.model.FocusSessionState
import com.offline.tomatotodo.pure.domain.model.ProgressUnit
import com.offline.tomatotodo.pure.domain.model.TimingMode
import com.offline.tomatotodo.pure.domain.model.TodoCollection
import com.offline.tomatotodo.pure.domain.model.TodoItem
import com.offline.tomatotodo.pure.domain.model.TodoKind
import com.offline.tomatotodo.pure.presentation.focus.FocusTimerScreen
import com.offline.tomatotodo.pure.presentation.profile.ProfileAndToolsScreen
import com.offline.tomatotodo.pure.presentation.stats.StatsAndCheckInScreen
import com.offline.tomatotodo.pure.presentation.theme.PresetSwatchColors
import com.offline.tomatotodo.pure.presentation.theme.TomatoPureTheme
import com.offline.tomatotodo.pure.presentation.todo.AddEditTodoDialog
import com.offline.tomatotodo.pure.presentation.todo.TodoViewModel

class MainActivity : ComponentActivity() {
    private val todoViewModel: TodoViewModel by viewModels {
        TodoViewModel.Factory((application as TomatoPureApp).container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as TomatoPureApp).container
        setContent {
            val themeColor by container.resourceManager.themeColorArgb.collectAsState()
            val darkMode by container.resourceManager.darkMode.collectAsState()
            var showFocusScreen by rememberSaveable { mutableStateOf(false) }
            TomatoPureTheme(
                darkTheme = darkMode,
                primaryColor = Color(themeColor),
                statusBarColor = if (showFocusScreen) Color(0xFF0F2027) else Color(themeColor)
            ) {
                TomatoPureMainScreen(
                    viewModel = todoViewModel,
                    container = container,
                    showFocusScreen = showFocusScreen,
                    onShowFocusScreenChange = { showFocusScreen = it }
                )
            }
        }
    }
}

private val CARD_BG_DRAWABLES = listOf(
    R.drawable.new_card_bg_1,
    R.drawable.new_card_bg_2,
    R.drawable.new_card_bg_3,
    R.drawable.new_card_bg_4,
    R.drawable.new_card_bg_5,
    R.drawable.new_card_bg_6,
    R.drawable.new_card_bg_7,
    R.drawable.new_card_bg_8
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TomatoPureMainScreen(
    viewModel: TodoViewModel,
    container: com.offline.tomatotodo.pure.AppContainer,
    showFocusScreen: Boolean,
    onShowFocusScreenChange: (Boolean) -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showAddTodoDialog by remember { mutableStateOf(false) }
    var editingTodo by remember { mutableStateOf<TodoItem?>(null) }
    var actionCandidate by remember { mutableStateOf<TodoItem?>(null) }
    var showAddCollectionDialog by remember { mutableStateOf(false) }
    var activeCollectionDetail by remember { mutableStateOf<TodoCollection?>(null) }
    var presetCollectionId by remember { mutableStateOf<com.offline.tomatotodo.pure.domain.model.CollectionId?>(null) }
    var deleteCandidate by remember { mutableStateOf<TodoItem?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    val todos by viewModel.inboxTodos.collectAsState()
    val collections by viewModel.collections.collectAsState()
    val errorMsg by viewModel.errorMessage.collectAsState()
    val timerSnapshot by viewModel.timerController.snapshot.collectAsState()
    val mainBgSpec by container.resourceManager.mainBackgroundSpec.collectAsState()
    val darkMode by container.resourceManager.darkMode.collectAsState()

    if (showFocusScreen) {
        FocusTimerScreen(
            controller = viewModel.timerController,
            resourceManager = container.resourceManager,
            onMinimize = { onShowFocusScreenChange(false) }
        )
        return
    }

    LaunchedEffect(errorMsg) {
        errorMsg?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    val tabTitles = listOf("待办", "待办集", "统计数据", "我的")

    Box(modifier = Modifier.fillMaxSize()) {
        if (mainBgSpec != null) {
            val spec = mainBgSpec!!
            if (spec.startsWith("file:")) {
                val bmp = remember(spec) {
                    runCatching { BitmapFactory.decodeFile(spec.removePrefix("file:")) }.getOrNull()
                }
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else if (spec == "res:pastel_dawn") {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF4A5580), Color(0xFF8E7C9F), Color(0xFFD69F9E), Color(0xFFF3C6B6))
                            )
                        )
                )
            } else if (spec == "res:morandi_wave") {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF1F243D), Color(0xFF565C92), Color(0xFF7D6B9E), Color(0xFFD9A7B0))
                            )
                        )
                )
            } else {
                val resId = when (spec) {
                    "res:moon_lake_port" -> R.drawable.bg_moon_lake_port
                    "res:sea_salt_port" -> R.drawable.bg_sea_salt_dawn_port
                    "res:twilight_port" -> R.drawable.bg_twilight_ocean_port
                    else -> R.drawable.bg_twilight_ocean_port
                }
                Image(
                    painter = painterResource(resId),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (darkMode) Color.Black.copy(alpha = 0.55f)
                        else Color.White.copy(alpha = 0.35f)
                    )
            )
        }

        Scaffold(
            containerColor = if (mainBgSpec != null) Color.Transparent else MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                title = {
                    Column {
                        Text(tabTitles[selectedTab], fontWeight = FontWeight.Bold, fontSize = 19.sp)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.2f),
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Text(
                                "纯本地离线版 · 零联网",
                                fontSize = 11.sp,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { selectedTab = 2 }) {
                        Icon(Icons.Default.Schedule, contentDescription = "未来倒计时 / 统计")
                    }
                    IconButton(onClick = {
                        if (selectedTab == 1) showAddCollectionDialog = true else showAddTodoDialog = true
                    }) {
                        Icon(Icons.Default.Add, contentDescription = "新建")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.CheckCircle, null) },
                    label = { Text("待办") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Folder, null) },
                    label = { Text("待办集") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.BarChart, null) },
                    label = { Text("统计") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.Person, null) },
                    label = { Text("我的") }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> TodoListTab(
                    todos = todos,
                    onStartClick = { viewModel.startTodoFocus(it) { onShowFocusScreenChange(true) } },
                    onLongPress = { actionCandidate = it }
                )
                1 -> CollectionListTab(
                    collections = collections,
                    onOpenDetail = { activeCollectionDetail = it },
                    onSerialStart = { viewModel.startCollectionSerial(it) { onShowFocusScreenChange(true) } },
                    onDelete = { viewModel.deleteCollection(it.id) }
                )
                2 -> StatsAndCheckInScreen(
                    viewModel = viewModel,
                    resourceManager = container.resourceManager,
                    onShowMessage = { viewModel.showMessage(it) }
                )
                3 -> ProfileAndToolsScreen(
                    container = container,
                    onShowMessage = { viewModel.showMessage(it) }
                )
            }

            if (timerSnapshot.state != FocusSessionState.IDLE) {
                val sec = (timerSnapshot.displayMillis / 1000L).coerceAtLeast(0L)
                val timeStr = String.format("%02d:%02d", sec / 60L, sec % 60L)
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(24.dp),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp)
                        .clickable { onShowFocusScreenChange(true) }
                ) {
                    Text(
                        text = "⏱ ${timerSnapshot.todoName.ifBlank { "专注中" }} · $timeStr（点击返回）",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
    }

    if (showAddTodoDialog) {
        AddEditTodoDialog(
            collections = collections,
            initialCollectionId = presetCollectionId,
            onDismiss = {
                showAddTodoDialog = false
                presetCollectionId = null
            },
            onConfirm = { name, timing, kind, hideNextDay, colId, estPomos, priority ->
                viewModel.createTodo(name, timing, kind, hideNextDay, colId, estPomos, priority) {
                    showAddTodoDialog = false
                    presetCollectionId = null
                }
            }
        )
    }

    editingTodo?.let { target ->
        AddEditTodoDialog(
            initialTodo = target,
            collections = collections,
            onDismiss = { editingTodo = null },
            onConfirm = { name, timing, kind, hideNextDay, colId, estPomos, priority ->
                viewModel.updateTodo(target, name, timing, kind, hideNextDay, colId, estPomos, priority) {
                    editingTodo = null
                }
            }
        )
    }

    actionCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { actionCandidate = null },
            title = { Text(target.name.value) },
            text = { Text("请选择要执行的操作") },
            confirmButton = {
                TextButton(onClick = {
                    editingTodo = target
                    actionCandidate = null
                }) { Text("编辑待办") }
            },
            dismissButton = {
                TextButton(onClick = {
                    deleteCandidate = target
                    actionCandidate = null
                }) { Text("删除") }
            }
        )
    }

    activeCollectionDetail?.let { col ->
        val colTodos by viewModel.observeTodosInCollection(col.id).collectAsState(initial = emptyList())
        AlertDialog(
            onDismissRequest = { activeCollectionDetail = null },
            title = { Text("待办集 · ${col.name.value}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (colTodos.isEmpty()) {
                        Text("该待办集下暂无待办，点击下方「+ 添加待办」放入任务。", fontSize = 13.sp, color = Color.Gray)
                    } else {
                        colTodos.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        activeCollectionDetail = null
                                        viewModel.startTodoFocus(item) { onShowFocusScreenChange(true) }
                                    }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name.value, fontWeight = FontWeight.Medium)
                                    Text(formatSubtitle(item), fontSize = 11.sp, color = Color.Gray)
                                }
                                TextButton(onClick = {
                                    editingTodo = item
                                    activeCollectionDetail = null
                                }) { Text("编辑") }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    presetCollectionId = col.id
                    activeCollectionDetail = null
                    showAddTodoDialog = true
                }) { Text("+ 添加待办") }
            },
            dismissButton = {
                if (colTodos.isNotEmpty() && col.serialExecution) {
                    TextButton(onClick = {
                        activeCollectionDetail = null
                        viewModel.startCollectionSerial(col) { onShowFocusScreenChange(true) }
                    }) { Text("连续执行") }
                } else {
                    TextButton(onClick = { activeCollectionDetail = null }) { Text("关闭") }
                }
            }
        )
    }

    if (showAddCollectionDialog) {
        AddCollectionDialog(
            onDismiss = { showAddCollectionDialog = false },
            onConfirm = { name, colorArgb ->
                viewModel.createCollection(name, colorArgb, serialExecution = true) {
                    showAddCollectionDialog = false
                }
            }
        )
    }

    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("删除待办") },
            text = { Text("确定删除「${target.name.value}」吗？") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteTodo(target.id)
                    deleteCandidate = null
                }) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("取消") }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TodoListTab(
    todos: List<TodoItem>,
    onStartClick: (TodoItem) -> Unit,
    onLongPress: (TodoItem) -> Unit
) {
    if (todos.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("当前没有待办，点击右上角 + 创建一个吧", color = Color.Gray)
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(todos, key = { it.id.value }) { item ->
            val bgRes = CARD_BG_DRAWABLES[item.cardBgResIndex.coerceIn(0, CARD_BG_DRAWABLES.lastIndex)]
            Card(
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .combinedClickable(
                        onClick = { onStartClick(item) },
                        onLongClick = { onLongPress(item) }
                    )
            ) {
                Box(Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(bgRes),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Black.copy(alpha = 0.45f), Color.Black.copy(alpha = 0.25f))
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.name.value,
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                textDecoration = if (item.isCompletedToday) TextDecoration.LineThrough else TextDecoration.None
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = formatSubtitle(item),
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 12.sp
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White.copy(alpha = 0.25f),
                            modifier = Modifier.clickable { onStartClick(item) }
                        ) {
                            Text(
                                text = if (item.isCompletedToday) "已完成" else "开始",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatSubtitle(item: TodoItem): String {
    val priPrefix = when (item.priority) {
        2 -> "[紧急] "
        1 -> "[重要] "
        else -> ""
    }
    val timeStr = when (val m = item.timingMode) {
        is TimingMode.Countdown -> "${m.minutes}分钟"
        TimingMode.CountUp -> "正向计时"
        TimingMode.NoTimer -> "不计时"
    }
    val pomoStr = if (item.estimatedPomodoros > 1 || item.completedPomodoros > 0) {
        " · ${item.completedPomodoros}/${item.estimatedPomodoros}🍅"
    } else ""
    val kindStr = when (val k = item.kind) {
        is TodoKind.Normal -> ""
        is TodoKind.Goal -> {
            val unit = if (k.unit == ProgressUnit.MINUTES) "分钟" else "次"
            " · 目标 ${k.completedValue}/${k.targetValue} $unit"
        }
        is TodoKind.Habit -> " · 习惯 ${k.completedCount}/${k.targetCount} 次"
    }
    return "$priPrefix$timeStr$pomoStr$kindStr"
}

@Composable
private fun CollectionListTab(
    collections: List<TodoCollection>,
    onOpenDetail: (TodoCollection) -> Unit,
    onSerialStart: (TodoCollection) -> Unit,
    onDelete: (TodoCollection) -> Unit
) {
    if (collections.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("暂无待办集，点击右上角 + 创建待办集", color = Color.Gray)
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(collections, key = { it.id.value }) { col ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(col.colorArgb)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenDetail(col) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(col.name.value, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (col.serialExecution) "连续执行已开启" else "普通分组",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp
                        )
                    }
                    Row {
                        if (col.serialExecution) {
                            TextButton(onClick = { onSerialStart(col) }) {
                                Text("连续执行", color = Color.White)
                            }
                        }
                        TextButton(onClick = { onDelete(col) }) {
                            Text("删除", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddCollectionDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf(PresetSwatchColors.first()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("新建待办集") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("待办集名称") },
                    singleLine = true
                )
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
            TextButton(onClick = { onConfirm(name, selectedColor.toArgb()) }) { Text("创建") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@Composable
private fun PlaceholderMilestoneTab(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, color = Color.Gray, fontSize = 14.sp)
    }
}
