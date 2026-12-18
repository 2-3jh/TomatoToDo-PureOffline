package com.offline.tomatotodo.pure.application.importexport

import com.offline.tomatotodo.pure.domain.model.CollectionId
import com.offline.tomatotodo.pure.domain.model.FocusRecord
import com.offline.tomatotodo.pure.domain.model.FutureEvent
import com.offline.tomatotodo.pure.domain.model.FutureRepeatCycle
import com.offline.tomatotodo.pure.domain.model.HabitCycle
import com.offline.tomatotodo.pure.domain.model.ProgressUnit
import com.offline.tomatotodo.pure.domain.model.TimingMode
import com.offline.tomatotodo.pure.domain.model.TodoCollection
import com.offline.tomatotodo.pure.domain.model.TodoId
import com.offline.tomatotodo.pure.domain.model.TodoItem
import com.offline.tomatotodo.pure.domain.model.TodoKind
import com.offline.tomatotodo.pure.domain.model.TodoName
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class BackupPayload(
    val todos: List<TodoItem>,
    val collections: List<TodoCollection>,
    val records: List<FocusRecord>,
    val futureEvents: List<FutureEvent>,
    val deletedTodos: Map<String, Long> = emptyMap(),
    val deletedCollections: Map<String, Long> = emptyMap(),
    val deletedEvents: Map<String, Long> = emptyMap()
)

data class TtPackManifest(
    val name: String,
    val primaryColorArgb: Int?,
    val wallpaperEntry: String?,
    val audioEntry: String?
)

/**
 * Pure Kotlin JSON codec for `.tdbak` backups, `.ttpack` manifests, CSV/Markdown export,
 * and Zip-Slip path traversal guard.
 */
object BackupCodec {

    fun isSafeZipEntry(targetDir: File, entryName: String): Boolean {
        val destFile = File(targetDir, entryName)
        val canonicalDir = targetDir.canonicalPath
        val canonicalDest = destFile.canonicalPath
        return canonicalDest.startsWith(canonicalDir + File.separator)
    }

    fun parseTtPackManifest(jsonText: String): TtPackManifest {
        val obj = JSONObject(jsonText)
        val name = obj.optString("name", "自定义主题包")
        val colorStr = obj.optString("primaryColor", "").trim()
        val colorArgb = if (colorStr.startsWith("#") && (colorStr.length == 7 || colorStr.length == 9)) {
            runCatching {
                val hex = colorStr.removePrefix("#")
                val parsed = hex.toLong(16)
                if (hex.length == 6) (0xFF000000L or parsed).toInt() else parsed.toInt()
            }.getOrNull()
        } else null
        return TtPackManifest(
            name = name,
            primaryColorArgb = colorArgb,
            wallpaperEntry = obj.optString("wallpaper", "").takeIf { it.isNotBlank() },
            audioEntry = obj.optString("audio", "").takeIf { it.isNotBlank() }
        )
    }

    fun encodeBackupJson(payload: BackupPayload): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAtMillis", System.currentTimeMillis())

        val colsArr = JSONArray()
        payload.collections.forEach { c ->
            colsArr.put(JSONObject().apply {
                put("id", c.id.value)
                put("name", c.name.value)
                put("colorArgb", c.colorArgb)
                put("serialExecution", c.serialExecution)
                put("isPinned", c.isPinned)
                put("sortOrder", c.sortOrder)
            })
        }
        root.put("collections", colsArr)

        val todosArr = JSONArray()
        payload.todos.forEach { t ->
            todosArr.put(JSONObject().apply {
                put("id", t.id.value)
                put("name", t.name.value)
                put("timingType", when (t.timingMode) {
                    is TimingMode.Countdown -> "COUNTDOWN"
                    TimingMode.CountUp -> "COUNTUP"
                    TimingMode.NoTimer -> "NOTIMER"
                })
                put("timingMinutes", (t.timingMode as? TimingMode.Countdown)?.minutes ?: 0)
                when (val k = t.kind) {
                    TodoKind.Normal -> put("kindType", "NORMAL")
                    is TodoKind.Goal -> {
                        put("kindType", "GOAL")
                        put("targetValue", k.targetValue)
                        put("completedValue", k.completedValue)
                        put("progressUnit", k.unit.name)
                    }
                    is TodoKind.Habit -> {
                        put("kindType", "HABIT")
                        put("habitCycle", k.cycle.name)
                        put("targetCount", k.targetCount)
                        put("completedCount", k.completedCount)
                        put("nextResetEpochDay", k.nextResetEpochDay)
                    }
                }
                put("collectionId", t.collectionId?.value ?: JSONObject.NULL)
                put("hideNextDayAfterComplete", t.hideNextDayAfterComplete)
                put("isCompletedToday", t.isCompletedToday)
                put("cardBgResIndex", t.cardBgResIndex)
                put("createdAtMillis", t.createdAtMillis)
                put("estimatedPomodoros", t.estimatedPomodoros)
                put("completedPomodoros", t.completedPomodoros)
                put("priority", t.priority)
            })
        }
        root.put("todos", todosArr)

        val recArr = JSONArray()
        payload.records.forEach { r ->
            recArr.put(JSONObject().apply {
                put("todoId", r.todoId)
                put("todoNameSnapshot", r.todoNameSnapshot)
                put("durationMinutes", r.durationMinutes)
                put("startedAtMillis", r.startedAtMillis)
                put("endedAtMillis", r.endedAtMillis)
                put("epochDay", r.epochDay)
                put("abandoned", r.abandoned)
                put("abandonReason", r.abandonReason)
                put("note", r.note)
            })
        }
        root.put("records", recArr)

        val evArr = JSONArray()
        payload.futureEvents.forEach { e ->
            evArr.put(JSONObject().apply {
                put("title", e.title)
                put("description", e.description)
                put("targetEpochDay", e.targetEpochDay)
                put("colorArgb", e.colorArgb)
                put("isPinned", e.isPinned)
                put("repeatCycle", e.repeatCycle.name)
            })
        }
        root.put("futureEvents", evArr)

        if (payload.deletedTodos.isNotEmpty() || payload.deletedCollections.isNotEmpty() || payload.deletedEvents.isNotEmpty()) {
            root.put("tombstones", JSONObject().apply {
                put("todos", encodeLongMap(payload.deletedTodos))
                put("collections", encodeLongMap(payload.deletedCollections))
                put("events", encodeLongMap(payload.deletedEvents))
            })
        }

        return root.toString(2)
    }

    private fun encodeLongMap(map: Map<String, Long>): JSONObject =
        JSONObject().apply {
            map.forEach { (k, v) -> put(k, v) }
        }

    private fun decodeLongMap(obj: JSONObject?): Map<String, Long> {
        if (obj == null) return emptyMap()
        val result = linkedMapOf<String, Long>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = obj.optLong(k, 0L)
            if (k.isNotBlank() && v > 0L) {
                result[k] = v
            }
        }
        return result
    }

    fun decodeBackupJson(jsonText: String): BackupPayload {
        val root = JSONObject(jsonText)

        val collections = mutableListOf<TodoCollection>()
        val colsArr = root.optJSONArray("collections") ?: JSONArray()
        for (i in 0 until colsArr.length()) {
            val o = colsArr.getJSONObject(i)
            val name = TodoName.create(o.getString("name")).getOrNull() ?: continue
            collections.add(
                TodoCollection(
                    id = CollectionId(o.optLong("id", 0L)),
                    name = name,
                    colorArgb = o.optInt("colorArgb", 0xFF4285F4.toInt()),
                    serialExecution = o.optBoolean("serialExecution", false),
                    isPinned = o.optBoolean("isPinned", false),
                    sortOrder = o.optInt("sortOrder", 0)
                )
            )
        }

        val todos = mutableListOf<TodoItem>()
        val todosArr = root.optJSONArray("todos") ?: JSONArray()
        for (i in 0 until todosArr.length()) {
            val o = todosArr.getJSONObject(i)
            val name = TodoName.create(o.getString("name")).getOrNull() ?: continue
            val timing = when (o.optString("timingType")) {
                "COUNTUP" -> TimingMode.CountUp
                "NOTIMER" -> TimingMode.NoTimer
                else -> TimingMode.Countdown(o.optInt("timingMinutes", 25).coerceAtLeast(1))
            }
            val kind = when (o.optString("kindType")) {
                "GOAL" -> TodoKind.Goal(
                    targetValue = o.optInt("targetValue", 60).coerceAtLeast(1),
                    completedValue = o.optInt("completedValue", 0).coerceAtLeast(0),
                    unit = runCatching { ProgressUnit.valueOf(o.optString("progressUnit")) }
                        .getOrDefault(ProgressUnit.MINUTES)
                )
                "HABIT" -> TodoKind.Habit(
                    cycle = runCatching { HabitCycle.valueOf(o.optString("habitCycle")) }
                        .getOrDefault(HabitCycle.DAILY),
                    targetCount = o.optInt("targetCount", 1).coerceAtLeast(1),
                    completedCount = o.optInt("completedCount", 0).coerceAtLeast(0),
                    nextResetEpochDay = o.optLong("nextResetEpochDay", 0L)
                )
                else -> TodoKind.Normal
            }
            val colId = if (o.isNull("collectionId")) null else CollectionId(o.getLong("collectionId"))
            todos.add(
                TodoItem(
                    id = TodoId(o.optLong("id", 0L)),
                    name = name,
                    timingMode = timing,
                    kind = kind,
                    collectionId = colId,
                    hideNextDayAfterComplete = o.optBoolean("hideNextDayAfterComplete", false),
                    isCompletedToday = o.optBoolean("isCompletedToday", false),
                    cardBgResIndex = o.optInt("cardBgResIndex", 0),
                    createdAtMillis = o.optLong("createdAtMillis", 0L),
                    estimatedPomodoros = o.optInt("estimatedPomodoros", 0),
                    completedPomodoros = o.optInt("completedPomodoros", 0),
                    priority = o.optInt("priority", 0)
                )
            )
        }

        val records = mutableListOf<FocusRecord>()
        val recArr = root.optJSONArray("records") ?: JSONArray()
        for (i in 0 until recArr.length()) {
            val o = recArr.getJSONObject(i)
            records.add(
                FocusRecord(
                    todoId = o.optLong("todoId", 0L),
                    todoNameSnapshot = o.optString("todoNameSnapshot", ""),
                    durationMinutes = o.optInt("durationMinutes", 0),
                    startedAtMillis = o.optLong("startedAtMillis", 0L),
                    endedAtMillis = o.optLong("endedAtMillis", 0L),
                    epochDay = o.optLong("epochDay", 0L),
                    abandoned = o.optBoolean("abandoned", false),
                    abandonReason = o.optString("abandonReason", ""),
                    note = o.optString("note", "")
                )
            )
        }

        val events = mutableListOf<FutureEvent>()
        val evArr = root.optJSONArray("futureEvents") ?: JSONArray()
        for (i in 0 until evArr.length()) {
            val o = evArr.getJSONObject(i)
            events.add(
                FutureEvent(
                    title = o.optString("title", "目标日"),
                    description = o.optString("description", ""),
                    targetEpochDay = o.optLong("targetEpochDay", 0L),
                    colorArgb = o.optInt("colorArgb", 0xFF4285F4.toInt()),
                    isPinned = o.optBoolean("isPinned", false),
                    repeatCycle = runCatching {
                        FutureRepeatCycle.valueOf(o.optString("repeatCycle", "NONE"))
                    }.getOrDefault(FutureRepeatCycle.NONE)
                )
            )
        }

        val tombstonesObj = root.optJSONObject("tombstones")
        return BackupPayload(
            todos = todos,
            collections = collections,
            records = records,
            futureEvents = events,
            deletedTodos = decodeLongMap(tombstonesObj?.optJSONObject("todos")),
            deletedCollections = decodeLongMap(tombstonesObj?.optJSONObject("collections")),
            deletedEvents = decodeLongMap(tombstonesObj?.optJSONObject("events"))
        )
    }

    fun exportCsv(records: List<FocusRecord>): String {
        val sb = StringBuilder("\uFEFF")
        sb.appendLine("待办名称,时长(分钟),EpochDay,状态,放弃原因,备注")
        records.forEach { r ->
            val name = r.todoNameSnapshot.replace("\"", "\"\"")
            val reason = r.abandonReason.replace("\"", "\"\"")
            val note = r.note.replace("\"", "\"\"")
            val status = if (r.abandoned) "已放弃" else "已完成"
            sb.appendLine("\"$name\",${r.durationMinutes},${r.epochDay},$status,\"$reason\",\"$note\"")
        }
        return sb.toString()
    }

    fun exportMarkdown(records: List<FocusRecord>): String {
        val completed = records.filter { !it.abandoned }
        val totalMin = completed.sumOf { it.durationMinutes }
        val sb = StringBuilder()
        sb.appendLine("# 番茄ToDo 纯离线专注报表")
        sb.appendLine()
        sb.appendLine("- 完成专注次数：**${completed.size}**")
        sb.appendLine("- 累计专注时长：**${totalMin} 分钟**")
        sb.appendLine()
        sb.appendLine("| 待办名称 | 时长(分钟) | 状态 | 备注 |")
        sb.appendLine("|---|---:|---|---|")
        records.forEach { r ->
            val status = if (r.abandoned) "已放弃" else "已完成"
            sb.appendLine("| ${r.todoNameSnapshot} | ${r.durationMinutes} | $status | ${r.note.ifBlank { r.abandonReason }} |")
        }
        return sb.toString()
    }
}
