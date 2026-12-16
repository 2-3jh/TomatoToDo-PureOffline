package com.offline.tomatotodo.pure.presentation.todo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.offline.tomatotodo.pure.domain.model.CollectionId
import com.offline.tomatotodo.pure.domain.model.HabitCycle
import com.offline.tomatotodo.pure.domain.model.ProgressUnit
import com.offline.tomatotodo.pure.domain.model.TimingMode
import com.offline.tomatotodo.pure.domain.model.TodoCollection
import com.offline.tomatotodo.pure.domain.model.TodoItem
import com.offline.tomatotodo.pure.domain.model.TodoKind

@Composable
fun AddEditTodoDialog(
    initialTodo: TodoItem? = null,
    collections: List<TodoCollection> = emptyList(),
    initialCollectionId: CollectionId? = initialTodo?.collectionId,
    onDismiss: () -> Unit,
    onConfirm: (
        name: String,
        timingMode: TimingMode,
        kind: TodoKind,
        hideNextDayAfterComplete: Boolean,
        collectionId: CollectionId?,
        estimatedPomodoros: Int,
        priority: Int
    ) -> Unit
) {
    var name by remember { mutableStateOf(initialTodo?.name?.value ?: "") }
    var selectedType by remember {
        mutableIntStateOf(
            when (initialTodo?.kind) {
                is TodoKind.Goal -> 1
                is TodoKind.Habit -> 2
                else -> 0
            }
        )
    }
    var timingChoice by remember {
        mutableIntStateOf(
            when (initialTodo?.timingMode) {
                TimingMode.CountUp -> 1
                TimingMode.NoTimer -> 2
                else -> 0
            }
        )
    }
    var countdownMinutesText by remember {
        mutableStateOf(
            ((initialTodo?.timingMode as? TimingMode.Countdown)?.minutes ?: 25).toString()
        )
    }
    var customMinutesMode by remember {
        val m = (initialTodo?.timingMode as? TimingMode.Countdown)?.minutes ?: 25
        mutableStateOf(m != 25 && m != 35)
    }

    var goalTargetText by remember {
        mutableStateOf(((initialTodo?.kind as? TodoKind.Goal)?.targetValue ?: 300).toString())
    }
    var goalUnit by remember {
        mutableStateOf((initialTodo?.kind as? TodoKind.Goal)?.unit ?: ProgressUnit.MINUTES)
    }

    var habitCycle by remember {
        mutableStateOf((initialTodo?.kind as? TodoKind.Habit)?.cycle ?: HabitCycle.DAILY)
    }
    var habitTargetText by remember {
        mutableStateOf(((initialTodo?.kind as? TodoKind.Habit)?.targetCount ?: 1).toString())
    }

    var selectedCollectionId by remember { mutableStateOf(initialCollectionId) }
    var estimatedPomosText by remember {
        mutableStateOf(initialTodo?.estimatedPomodoros?.takeIf { it > 0 }?.toString() ?: "")
    }
    var priority by remember { mutableIntStateOf(initialTodo?.priority ?: 0) }
    var showAdvanced by remember { mutableStateOf(false) }
    var hideNextDay by remember { mutableStateOf(initialTodo?.hideNextDayAfterComplete ?: false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "关闭")
                    }
                    Text(if (initialTodo == null) "添加待办" else "编辑待办", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    IconButton(onClick = {
                        val mins = countdownMinutesText.toIntOrNull()?.coerceIn(1, 300) ?: 25
                        val timing = when (timingChoice) {
                            1 -> TimingMode.CountUp
                            2 -> TimingMode.NoTimer
                            else -> TimingMode.Countdown(mins)
                        }
                        val existingGoal = initialTodo?.kind as? TodoKind.Goal
                        val existingHabit = initialTodo?.kind as? TodoKind.Habit
                        val kind = when (selectedType) {
                            1 -> TodoKind.Goal(
                                targetValue = goalTargetText.toIntOrNull()?.coerceAtLeast(1) ?: 100,
                                completedValue = existingGoal?.completedValue ?: 0,
                                unit = goalUnit
                            )
                            2 -> TodoKind.Habit(
                                cycle = habitCycle,
                                targetCount = habitTargetText.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                                completedCount = existingHabit?.completedCount ?: 0,
                                nextResetEpochDay = existingHabit?.nextResetEpochDay ?: 0L
                            )
                            else -> TodoKind.Normal
                        }
                        val estPomos = estimatedPomosText.toIntOrNull()?.coerceIn(1, 30) ?: 0
                        onConfirm(name, timing, kind, hideNextDay, selectedCollectionId, estPomos, priority)
                    }) {
                        Icon(Icons.Default.Check, contentDescription = "确定")
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("请输入待办名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    listOf("普通番茄钟", "定目标", "养习惯").forEachIndexed { idx, label ->
                        FilterChip(
                            selected = selectedType == idx,
                            onClick = { selectedType = idx },
                            label = { Text(label, fontSize = 13.sp) }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Timing Mode Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    listOf("倒计时", "正向计时", "不计时").forEachIndexed { idx, label ->
                        FilterChip(
                            selected = timingChoice == idx,
                            onClick = { timingChoice = idx },
                            label = { Text(label, fontSize = 12.sp) }
                        )
                    }
                }

                if (timingChoice == 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        FilterChip(
                            selected = !customMinutesMode && countdownMinutesText == "25",
                            onClick = { customMinutesMode = false; countdownMinutesText = "25" },
                            label = { Text("25分钟") }
                        )
                        FilterChip(
                            selected = !customMinutesMode && countdownMinutesText == "35",
                            onClick = { customMinutesMode = false; countdownMinutesText = "35" },
                            label = { Text("35分钟") }
                        )
                        FilterChip(
                            selected = customMinutesMode,
                            onClick = { customMinutesMode = true },
                            label = { Text("自定义") }
                        )
                    }
                    if (customMinutesMode) {
                        OutlinedTextField(
                            value = countdownMinutesText,
                            onValueChange = { countdownMinutesText = it.filter(Char::isDigit).take(3) },
                            label = { Text("分钟数 (1-300)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (selectedType == 1) {
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = goalTargetText,
                        onValueChange = { goalTargetText = it.filter(Char::isDigit) },
                        label = { Text(if (goalUnit == ProgressUnit.MINUTES) "目标总分钟数" else "目标总次数") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = goalUnit == ProgressUnit.MINUTES,
                            onClick = { goalUnit = ProgressUnit.MINUTES },
                            label = { Text("按分钟") }
                        )
                        FilterChip(
                            selected = goalUnit == ProgressUnit.TIMES,
                            onClick = { goalUnit = ProgressUnit.TIMES },
                            label = { Text("按次数") }
                        )
                    }
                } else if (selectedType == 2) {
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            HabitCycle.DAILY to "每天",
                            HabitCycle.WEEKLY to "每周",
                            HabitCycle.MONTHLY to "每月"
                        ).forEach { (cycle, label) ->
                            FilterChip(
                                selected = habitCycle == cycle,
                                onClick = { habitCycle = cycle },
                                label = { Text(label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = habitTargetText,
                        onValueChange = { habitTargetText = it.filter(Char::isDigit) },
                        label = { Text("周期目标次数") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                TextButton(
                    onClick = { showAdvanced = !showAdvanced },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(if (showAdvanced) "收起高级设置" else "展开更多高级设置")
                }

                if (collections.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text("所属待办集", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCollectionId == null,
                                onClick = { selectedCollectionId = null },
                                label = { Text("收件箱") }
                            )
                        }
                        items(collections, key = { it.id.value }) { col ->
                            FilterChip(
                                selected = selectedCollectionId == col.id,
                                onClick = { selectedCollectionId = col.id },
                                label = { Text(col.name.value) }
                            )
                        }
                    }
                }

                if (showAdvanced) {
                    Spacer(Modifier.height(6.dp))
                    Text("优先级", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0 to "普通", 1 to "重要", 2 to "重要紧急").forEach { (p, label) ->
                            FilterChip(
                                selected = priority == p,
                                onClick = { priority = p },
                                label = { Text(label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = estimatedPomosText,
                        onValueChange = { estimatedPomosText = it.filter(Char::isDigit) },
                        label = { Text("预计番茄钟数 (留空不设)") },
                        placeholder = { Text("默认不设 (可选 1-30)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("完成后第二天不显示", fontSize = 13.sp)
                        Switch(checked = hideNextDay, onCheckedChange = { hideNextDay = it })
                    }
                }
            }
        }
    }
}
