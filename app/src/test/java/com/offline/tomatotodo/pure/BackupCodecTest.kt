package com.offline.tomatotodo.pure

import com.offline.tomatotodo.pure.application.importexport.BackupCodec
import com.offline.tomatotodo.pure.application.importexport.BackupPayload
import com.offline.tomatotodo.pure.domain.model.CollectionId
import com.offline.tomatotodo.pure.domain.model.FocusRecord
import com.offline.tomatotodo.pure.domain.model.FutureEvent
import com.offline.tomatotodo.pure.domain.model.TimingMode
import com.offline.tomatotodo.pure.domain.model.TodoCollection
import com.offline.tomatotodo.pure.domain.model.TodoId
import com.offline.tomatotodo.pure.domain.model.TodoItem
import com.offline.tomatotodo.pure.domain.model.TodoKind
import com.offline.tomatotodo.pure.domain.model.TodoName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BackupCodecTest {

    @Test
    fun `tdbak JSON round-trip preserves todos, collections, records, and events`() {
        val payload = BackupPayload(
            todos = listOf(
                TodoItem(
                    id = TodoId(1L),
                    name = TodoName.create("高数刷题").getOrThrow(),
                    timingMode = TimingMode.Countdown(45),
                    kind = TodoKind.Normal,
                    estimatedPomodoros = 3,
                    completedPomodoros = 1,
                    priority = 2
                )
            ),
            collections = listOf(
                TodoCollection(
                    id = CollectionId(2L),
                    name = TodoName.create("考研冲刺").getOrThrow(),
                    colorArgb = 0xFF4285F4.toInt(),
                    serialExecution = true
                )
            ),
            records = listOf(
                FocusRecord(1L, 1L, "高数刷题", 45, 1000L, 2000L, 20000L)
            ),
            futureEvents = listOf(
                FutureEvent(1L, "初试", "", 20100L, 0xFFE91E63.toInt())
            ),
            deletedTodos = mapOf("atom" to 1797565000000L),
            deletedCollections = mapOf("旧分组" to 1797564000000L),
            deletedEvents = mapOf("旧日程|20000|NONE" to 1797563000000L)
        )

        val json = BackupCodec.encodeBackupJson(payload)
        val decoded = BackupCodec.decodeBackupJson(json)
        assertEquals(1, decoded.todos.size)
        assertEquals("高数刷题", decoded.todos[0].name.value)
        assertEquals(3, decoded.todos[0].estimatedPomodoros)
        assertEquals(1, decoded.todos[0].completedPomodoros)
        assertEquals(2, decoded.todos[0].priority)
        assertEquals(1, decoded.collections.size)
        assertEquals("考研冲刺", decoded.collections[0].name.value)
        assertEquals(1, decoded.records.size)
        assertEquals(1, decoded.futureEvents.size)
        assertEquals(1797565000000L, decoded.deletedTodos["atom"])
        assertEquals(1797564000000L, decoded.deletedCollections["旧分组"])
        assertEquals(1797563000000L, decoded.deletedEvents["旧日程|20000|NONE"])
    }

    @Test
    fun `decodes legacy tdbak without tombstones cleanly`() {
        val legacyJson = """{"version":1,"collections":[],"todos":[],"records":[],"futureEvents":[]}"""
        val decoded = BackupCodec.decodeBackupJson(legacyJson)
        assertTrue(decoded.deletedTodos.isEmpty())
        assertTrue(decoded.deletedCollections.isEmpty())
        assertTrue(decoded.deletedEvents.isEmpty())
    }

    @Test
    fun `rejects zip-slip path traversal`() {
        val dir = File("/tmp/ttpack_test")
        assertTrue(BackupCodec.isSafeZipEntry(dir, "manifest.json"))
        assertTrue(BackupCodec.isSafeZipEntry(dir, "assets/bg.png"))
        assertFalse(BackupCodec.isSafeZipEntry(dir, "../../evil.sh"))
    }
}
