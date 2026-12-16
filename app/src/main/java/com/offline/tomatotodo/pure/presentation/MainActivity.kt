package com.offline.tomatotodo.pure.presentation

import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.core.view.WindowCompat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.offline.tomatotodo.pure.presentation.theme.MorandiClay
import com.offline.tomatotodo.pure.presentation.theme.MorandiMistBlue
import com.offline.tomatotodo.pure.presentation.theme.MorandiOat
import com.offline.tomatotodo.pure.presentation.theme.MorandiSage
import com.offline.tomatotodo.pure.presentation.theme.PresetSwatchColors
import com.offline.tomatotodo.pure.presentation.theme.TomatoPureTheme
import com.offline.tomatotodo.pure.presentation.todo.AddEditTodoDialog
import com.offline.tomatotodo.pure.presentation.todo.TodoViewModel

class MainActivity : ComponentActivity() {
    private val todoViewModel: TodoViewModel by viewModels {
        TodoViewModel.Factory((application as TomatoPureApp).container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val container = (application as TomatoPureApp).container
        setContent {
            val themeColor by container.resourceManager.themeColorArgb.collectAsState()
            val darkMode by container.resourceManager.darkMode.collectAsState()
            var showFocusScreen by rememberSaveable { mutableStateOf(false) }
            TomatoPureTheme(
                darkTheme = darkMode,
                primaryColor = Color(themeColor),
                statusBarColor = if (showFocusScreen) Color(0xFF0F2027) else null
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
    val usePhotoTodoCards by container.resourceManager.usePhotoTodoCards.collectAsState()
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

    val tabTitles = listOf("待办", "待办集", "统计", "我的")
    val pendingCount = remember(todos) { todos.count { !it.isCompletedToday } }
    val tabSubtitles = listOf(
        if (pendingCount > 0) "今日 $pendingCount 项待专注" else "今日清单已清零",
        "共 ${collections.size} 个专注分组",
        "专注数据与坚持轨迹",
        "外观、同步与本地工具"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        if (mainBgSpec != null) {
            Box(modifier = Modifier.fillMaxSize().graphicsLayer {}) {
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
                    "res:starry_alpine_port" -> R.drawable.bg_starry_alpine_port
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
                        if (darkMode) Color.Black.copy(alpha = 0.50f)
                        else Color.White.copy(alpha = 0.28f)
                    )
            )
            // Soft top mist readability gradient under status bar & header
            val topScrimBase = if (darkMode) Color(0xFF0E131E) else Color(0xFFF4F2EE)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                topScrimBase.copy(alpha = 0.82f),
                                topScrimBase.copy(alpha = 0.45f),
                                Color.Transparent
                            )
                        )
                    )
            )
            }
        }

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = if (mainBgSpec != null) Color.Transparent else MaterialTheme.colorScheme.background,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = 86.dp)
                )
            },
            topBar = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tabTitles[selectedTab],
                            fontWeight = FontWeight.Bold,
                            fontSize = 26.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = tabSubtitles[selectedTab],
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.68f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = if (mainBgSpec != null) {
                                if (darkMode) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
                            },
                            border = if (mainBgSpec != null) {
                                BorderStroke(1.dp, Color.White.copy(alpha = if (darkMode) 0.22f else 0.8f))
                            } else null,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable { selectedTab = 2 }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Schedule,
                                    contentDescription = "统计与倒计时",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable {
                                    if (selectedTab == 1) showAddCollectionDialog = true else showAddTodoDialog = true
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Add,
                                    contentDescription = "新建",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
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
                        usePhotoCards = usePhotoTodoCards,
                        hasWallpaper = mainBgSpec != null,
                        darkMode = darkMode,
                        onStartClick = { viewModel.startTodoFocus(it) { onShowFocusScreenChange(true) } },
                        onCompleteSwipe = { item ->
                            viewModel.toggleTodoCompletion(item) { nowCompleted ->
                                viewModel.showMessage(
                                    if (nowCompleted) "已完成「${item.name.value}」" else "已恢复未完成「${item.name.value}」"
                                )
                            }
                        },
                        onDeleteSwipe = { deleteCandidate = it },
                        onLongPress = { actionCandidate = it }
                    )
                    1 -> CollectionListTab(
                        collections = collections,
                        hasWallpaper = mainBgSpec != null,
                        darkMode = darkMode,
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
                            .navigationBarsPadding()
                            .padding(bottom = 92.dp)
                            .clickable { onShowFocusScreenChange(true) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${timerSnapshot.todoName.ifBlank { "专注中" }} · $timeStr（点击返回）",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Floating Liquid Glass Pill Navigation Bar
                val navShape = RoundedCornerShape(34.dp)
                val navGlassFill = if (darkMode) {
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF232B3B).copy(alpha = if (mainBgSpec != null) 0.78f else 0.94f),
                            Color(0xFF151A26).copy(alpha = if (mainBgSpec != null) 0.68f else 0.88f)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (mainBgSpec != null) 0.74f else 0.96f),
                            Color.White.copy(alpha = if (mainBgSpec != null) 0.54f else 0.88f)
                        )
                    )
                }
                val navGlassRim = when {
                    darkMode -> Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.30f),
                            Color.White.copy(alpha = 0.09f),
                            Color.White.copy(alpha = 0.22f)
                        )
                    )
                    mainBgSpec != null -> Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.92f),
                            Color.White.copy(alpha = 0.32f),
                            Color.White.copy(alpha = 0.74f)
                        )
                    )
                    else -> Brush.linearGradient(
                        listOf(
                            Color(0xFFDCDFE6),
                            Color(0xFFE7E9EE),
                            Color(0xFFDCDFE6)
                        )
                    )
                }
                // Pure clipped Box avoids Surface shadowElevation bleeding through translucent glass
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                        .fillMaxWidth()
                        .clip(navShape)
                        .background(navGlassFill)
                        .border(1.1.dp, navGlassRim, navShape)
                ) {
                    val navItems = listOf(
                        Triple("待办", Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle),
                        Triple("待办集", Icons.Rounded.Folder, Icons.Outlined.Folder),
                        Triple("统计", Icons.Rounded.BarChart, Icons.Outlined.BarChart),
                        Triple("我的", Icons.Rounded.Person, Icons.Outlined.Person)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        navItems.forEachIndexed { index, (label, activeIcon, inactiveIcon) ->
                            val selected = selectedTab == index
                            val tint = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else if (darkMode) {
                                Color(0xFFE0E5F0)
                            } else {
                                Color(0xFF2D333C)
                            }
                            val activePillFill = when {
                                darkMode -> Color.White.copy(alpha = 0.18f)
                                mainBgSpec != null -> Color.White.copy(alpha = 0.86f)
                                else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            }
                            val activePillBorder = when {
                                darkMode -> Color.White.copy(alpha = 0.30f)
                                mainBgSpec != null -> Color.White.copy(alpha = 0.95f)
                                else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                            }
                            val pillShape = RoundedCornerShape(24.dp)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(pillShape)
                                    .then(
                                        if (selected) {
                                            Modifier
                                                .background(activePillFill)
                                                .border(0.8.dp, activePillBorder, pillShape)
                                        } else Modifier
                                    )
                                    .clickable { selectedTab = index }
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = if (selected) activeIcon else inactiveIcon,
                                        contentDescription = label,
                                        tint = tint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = tint
                                    )
                                }
                            }
                        }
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

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun TodoListTab(
    todos: List<TodoItem>,
    usePhotoCards: Boolean,
    hasWallpaper: Boolean,
    darkMode: Boolean,
    onStartClick: (TodoItem) -> Unit,
    onCompleteSwipe: (TodoItem) -> Unit,
    onDeleteSwipe: (TodoItem) -> Unit,
    onLongPress: (TodoItem) -> Unit
) {
    if (todos.isEmpty()) {
        EmptyStateGlassCard(
            icon = Icons.Outlined.CheckCircle,
            title = "当前没有待办",
            subtitle = "点击右上角 + 创建一个吧",
            hasWallpaper = hasWallpaper,
            darkMode = darkMode
        )
        return
    }
    val cardShape = remember { RoundedCornerShape(22.dp) }
    val photoShape = remember { RoundedCornerShape(16.dp) }
    val cardScrimBrush = remember {
        Brush.horizontalGradient(
            listOf(Color.Black.copy(alpha = 0.45f), Color.Black.copy(alpha = 0.25f))
        )
    }
    val liquidGlassFill = remember(hasWallpaper, darkMode) {
        if (darkMode) {
            Brush.verticalGradient(
                listOf(
                    Color(0xFF283248).copy(alpha = if (hasWallpaper) 0.74f else 0.92f),
                    Color(0xFF182032).copy(alpha = if (hasWallpaper) 0.58f else 0.84f)
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = if (hasWallpaper) 0.62f else 0.94f),
                    Color.White.copy(alpha = if (hasWallpaper) 0.36f else 0.82f)
                )
            )
        }
    }
    val liquidGlassRim = remember(darkMode) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = if (darkMode) 0.36f else 0.96f),
                Color.White.copy(alpha = if (darkMode) 0.08f else 0.26f),
                Color.White.copy(alpha = if (darkMode) 0.24f else 0.72f)
            )
        )
    }
    val barPalette = remember { listOf(MorandiMistBlue, MorandiSage, MorandiClay, MorandiOat) }

    LazyColumn(
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(todos, key = { it.id.value }, contentType = { if (usePhotoCards) "photo_card" else "liquid_card" }) { item ->
            val dismissState = rememberSwipeToDismissBoxState(
                confirmValueChange = { value ->
                    when (value) {
                        SwipeToDismissBoxValue.StartToEnd -> {
                            onCompleteSwipe(item)
                            false
                        }
                        SwipeToDismissBoxValue.EndToStart -> {
                            onDeleteSwipe(item)
                            false
                        }
                        SwipeToDismissBoxValue.Settled -> false
                    }
                }
            )
            val accentColor = when (item.priority) {
                2 -> MorandiClay
                1 -> MorandiOat
                else -> barPalette[(item.cardBgResIndex.coerceAtLeast(0)) % barPalette.size]
            }

            SwipeToDismissBox(
                state = dismissState,
                backgroundContent = {
                    val dir = dismissState.dismissDirection
                    val rightColor = if (item.isCompletedToday) MorandiOat else MorandiSage
                    val bgColor = when (dir) {
                        SwipeToDismissBoxValue.StartToEnd -> rightColor.copy(alpha = 0.24f)
                        SwipeToDismissBoxValue.EndToStart -> MorandiClay.copy(alpha = 0.24f)
                        else -> Color.Transparent
                    }
                    Surface(
                        shape = if (usePhotoCards) photoShape else cardShape,
                        color = bgColor,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = if (dir == SwipeToDismissBoxValue.StartToEnd) Arrangement.Start else Arrangement.End
                        ) {
                            if (dir == SwipeToDismissBoxValue.StartToEnd) {
                                Icon(
                                    imageVector = if (item.isCompletedToday) Icons.Rounded.Refresh else Icons.Rounded.Check,
                                    contentDescription = if (item.isCompletedToday) "恢复未完成" else "完成",
                                    tint = rightColor
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (item.isCompletedToday) "恢复未完成" else "标记完成",
                                    color = rightColor,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            } else if (dir == SwipeToDismissBoxValue.EndToStart) {
                                Text("删除", color = MorandiClay, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除", tint = MorandiClay)
                            }
                        }
                    }
                }
            ) {
                if (usePhotoCards) {
                    val bgRes = CARD_BG_DRAWABLES[item.cardBgResIndex.coerceIn(0, CARD_BG_DRAWABLES.lastIndex)]
                    Card(
                        shape = photoShape,
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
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
                            Box(modifier = Modifier.fillMaxSize().background(cardScrimBrush))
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
                } else {
                    Surface(
                        shape = cardShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.2.dp, liquidGlassRim),
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .background(liquidGlassFill)
                            .drawBehind {
                                drawRoundRect(
                                    color = Color.White.copy(alpha = if (darkMode) 0.12f else 0.55f),
                                    topLeft = Offset(size.width * 0.05f, 1.dp.toPx()),
                                    size = androidx.compose.ui.geometry.Size(size.width * 0.90f, 1.5.dp.toPx()),
                                    cornerRadius = CornerRadius(4f, 4f)
                                )
                            }
                            .combinedClickable(
                                onClick = { onStartClick(item) },
                                onLongClick = { onLongPress(item) }
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (item.isCompletedToday) MorandiSage.copy(alpha = 0.65f) else accentColor)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.name.value,
                                    color = if (item.isCompletedToday) {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.52f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textDecoration = if (item.isCompletedToday) TextDecoration.LineThrough else TextDecoration.None
                                )
                                Spacer(Modifier.height(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (darkMode) {
                                        Color.White.copy(alpha = 0.12f)
                                    } else {
                                        Color.White.copy(alpha = if (hasWallpaper) 0.55f else 0.72f)
                                    },
                                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = if (darkMode) 0.16f else 0.75f))
                                ) {
                                    Text(
                                        text = formatSubtitle(item),
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (item.isCompletedToday) {
                                    MorandiSage.copy(alpha = if (darkMode) 0.28f else 0.22f)
                                } else if (darkMode) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                                } else {
                                    Color.White.copy(alpha = if (hasWallpaper) 0.68f else 0.90f)
                                },
                                border = BorderStroke(
                                    0.8.dp,
                                    if (item.isCompletedToday) MorandiSage.copy(alpha = 0.45f)
                                    else Color.White.copy(alpha = if (darkMode) 0.25f else 0.85f)
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onStartClick(item) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    if (!item.isCompletedToday) {
                                        Icon(
                                            Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Text(
                                        text = if (item.isCompletedToday) "已完成" else "开始",
                                        color = if (item.isCompletedToday) {
                                            if (darkMode) Color(0xFFB3DBC7) else Color(0xFF3E6F59)
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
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
    val pomoStr = when {
        item.estimatedPomodoros > 0 -> " · ${item.completedPomodoros}/${item.estimatedPomodoros} 番茄"
        item.completedPomodoros > 0 -> " · ${item.completedPomodoros} 番茄"
        else -> ""
    }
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
private fun EmptyStateGlassCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    hasWallpaper: Boolean,
    darkMode: Boolean
) {
    val cardShape = RoundedCornerShape(24.dp)
    val fillBrush = if (darkMode) {
        Brush.verticalGradient(
            listOf(
                Color(0xFF232B3B).copy(alpha = if (hasWallpaper) 0.76f else 0.92f),
                Color(0xFF161B27).copy(alpha = if (hasWallpaper) 0.64f else 0.86f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (hasWallpaper) 0.78f else 0.96f),
                Color.White.copy(alpha = if (hasWallpaper) 0.60f else 0.88f)
            )
        )
    }
    val borderBrush = if (darkMode) {
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.12f)))
    } else {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = if (hasWallpaper) 0.92f else 0.95f),
                if (hasWallpaper) Color.White.copy(alpha = 0.45f) else Color(0xFFDCDFE6)
            )
        )
    }
    val titleColor = if (darkMode) Color(0xFFF1F4F9) else Color(0xFF1F242D)
    val subtitleColor = if (darkMode) Color(0xFFC2CAD8) else Color(0xFF525A66)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 24.dp)
            .padding(bottom = 84.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .clip(cardShape)
                .background(fillBrush)
                .border(1.1.dp, borderBrush, cardShape)
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = title,
                color = titleColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                color = subtitleColor,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CollectionListTab(
    collections: List<TodoCollection>,
    hasWallpaper: Boolean,
    darkMode: Boolean,
    onOpenDetail: (TodoCollection) -> Unit,
    onSerialStart: (TodoCollection) -> Unit,
    onDelete: (TodoCollection) -> Unit
) {
    if (collections.isEmpty()) {
        EmptyStateGlassCard(
            icon = Icons.Outlined.Folder,
            title = "暂无待办集",
            subtitle = "点击右上角 + 创建待办集",
            hasWallpaper = hasWallpaper,
            darkMode = darkMode
        )
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(collections, key = { it.id.value }, contentType = { "collection_card" }) { col ->
            val accent = Color(col.colorArgb)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenDetail(col) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Folder, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(col.name.value, color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (col.serialExecution) "连续执行已开启" else "普通分组",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (col.serialExecution) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSerialStart(col) }
                            ) {
                                Text(
                                    "连续执行",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                        IconButton(onClick = { onDelete(col) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除", tint = MaterialTheme.colorScheme.onSurfaceVariant)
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
