package com.offline.tomatotodo.pure.infrastructure.sync

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.offline.tomatotodo.pure.application.importexport.BackupCodec
import com.offline.tomatotodo.pure.application.importexport.BackupPayload
import com.offline.tomatotodo.pure.domain.model.CollectionId
import com.offline.tomatotodo.pure.domain.model.TodoId
import com.offline.tomatotodo.pure.domain.port.CollectionRepository
import com.offline.tomatotodo.pure.domain.port.FocusRecordRepository
import com.offline.tomatotodo.pure.domain.port.FutureEventRepository
import com.offline.tomatotodo.pure.domain.port.TodoRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

private val Context.webDavDataStore by preferencesDataStore(name = "webdav_sync_prefs")

data class WebDavConfig(
    val serverUrl: String = DEFAULT_JIANGUOYUN_URL,
    val username: String = "",
    val password: String = "",
    val remoteFolder: String = "TomatoToDo",
    val autoSyncAfterFocus: Boolean = false,
    val lastSyncMillis: Long = 0L,
    val lastSyncStatus: String = ""
) {
    val isConfigured: Boolean
        get() = serverUrl.isNotBlank() && username.isNotBlank() && password.isNotBlank()

    companion object {
        const val DEFAULT_JIANGUOYUN_URL = "https://dav.jianguoyun.com/dav/"
    }
}

/**
 * Pure Kotlin + HttpURLConnection WebDAV sync client (compatible with Nutstore/坚果云,
 * Nextcloud, Alist, Synology NAS, etc.) using `.tdbak` ZIP/JSON snapshots with deduplicating merge.
 */
class WebDavSyncManager(
    private val app: Application,
    private val todoRepository: TodoRepository,
    private val collectionRepository: CollectionRepository,
    private val focusRecordRepository: FocusRecordRepository,
    private val futureEventRepository: FutureEventRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private object Keys {
        val SERVER_URL = stringPreferencesKey("webdav_server_url")
        val USERNAME = stringPreferencesKey("webdav_username")
        val PASSWORD = stringPreferencesKey("webdav_password")
        val REMOTE_FOLDER = stringPreferencesKey("webdav_remote_folder")
        val AUTO_SYNC = booleanPreferencesKey("webdav_auto_sync")
        val LAST_SYNC_MILLIS = longPreferencesKey("webdav_last_sync_millis")
        val LAST_SYNC_STATUS = stringPreferencesKey("webdav_last_sync_status")
    }

    val config: StateFlow<WebDavConfig> = app.webDavDataStore.data
        .map { prefs ->
            WebDavConfig(
                serverUrl = prefs[Keys.SERVER_URL] ?: WebDavConfig.DEFAULT_JIANGUOYUN_URL,
                username = prefs[Keys.USERNAME] ?: "",
                password = prefs[Keys.PASSWORD] ?: "",
                remoteFolder = prefs[Keys.REMOTE_FOLDER]?.ifBlank { "TomatoToDo" } ?: "TomatoToDo",
                autoSyncAfterFocus = prefs[Keys.AUTO_SYNC] ?: false,
                lastSyncMillis = prefs[Keys.LAST_SYNC_MILLIS] ?: 0L,
                lastSyncStatus = prefs[Keys.LAST_SYNC_STATUS] ?: ""
            )
        }
        .stateIn(scope, SharingStarted.Eagerly, WebDavConfig())

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    fun saveConfig(
        serverUrl: String,
        username: String,
        password: String,
        remoteFolder: String
    ) {
        scope.launch {
            app.webDavDataStore.edit { prefs ->
                prefs[Keys.SERVER_URL] = normalizeBaseUrl(serverUrl)
                prefs[Keys.USERNAME] = username.trim()
                prefs[Keys.PASSWORD] = password.trim()
                prefs[Keys.REMOTE_FOLDER] = remoteFolder.trim().trim('/').ifBlank { "TomatoToDo" }
            }
        }
    }

    fun setAutoSyncAfterFocus(enabled: Boolean) {
        scope.launch {
            app.webDavDataStore.edit { prefs ->
                prefs[Keys.AUTO_SYNC] = enabled
            }
        }
    }

    suspend fun testConnection(
        serverUrl: String = config.value.serverUrl,
        username: String = config.value.username,
        password: String = config.value.password
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeBaseUrl(serverUrl)
            require(base.startsWith("http://") || base.startsWith("https://")) {
                "服务器地址需以 https:// 或 http:// 开头"
            }
            require(username.isNotBlank() && password.isNotBlank()) {
                "请先填写账号与应用密码"
            }
            val auth = Credentials.basic(username.trim(), password.trim(), Charsets.UTF_8)
            val req = Request.Builder()
                .url(base)
                .method("PROPFIND", ByteArray(0).toRequestBody(null))
                .header("Authorization", auth)
                .header("Depth", "0")
                .header("User-Agent", "TomatoToDo-PureOffline/1.0")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val code = resp.code
                when (code) {
                    200, 204, 207 -> "连接成功（HTTP $code）"
                    401, 403 -> error("认证失败（HTTP $code）：请检查账号或第三方应用密码")
                    404 -> error("路径不存在（HTTP 404）：请检查 WebDAV 服务器地址")
                    else -> error("服务器返回异常状态：HTTP $code")
                }
            }
        }
    }

    suspend fun twoWaySync(): Result<String> = withSyncLock {
        val cfg = config.value
        require(cfg.isConfigured) { "请先配置 WebDAV 账号信息" }
        val auth = basicAuthHeader(cfg.username, cfg.password)
        ensureFolder(cfg, auth)

        val remoteUrl = remoteFileUrl(cfg)
        val pullSummary = when (val downloaded = downloadRemoteBytes(remoteUrl, auth)) {
            null -> "云端暂无旧备份，直接上传本地数据"
            else -> {
                val payload = decodeZipPayload(downloaded)
                mergePayloadIntoLocal(payload)
            }
        }

        val uploadCounts = uploadLocalPayload(remoteUrl, auth)
        val msg = "双向同步成功（$pullSummary；已同步 $uploadCounts）"
        recordSyncOutcome(msg)
        msg
    }

    suspend fun uploadOnly(): Result<String> = withSyncLock {
        val cfg = config.value
        require(cfg.isConfigured) { "请先配置 WebDAV 账号信息" }
        val auth = basicAuthHeader(cfg.username, cfg.password)
        ensureFolder(cfg, auth)
        val counts = uploadLocalPayload(remoteFileUrl(cfg), auth)
        val msg = "已上传到云端（$counts）"
        recordSyncOutcome(msg)
        msg
    }

    suspend fun pullAndMergeOnly(): Result<String> = withSyncLock {
        val cfg = config.value
        require(cfg.isConfigured) { "请先配置 WebDAV 账号信息" }
        val auth = basicAuthHeader(cfg.username, cfg.password)
        val downloaded = downloadRemoteBytes(remoteFileUrl(cfg), auth)
            ?: error("云端暂无备份文件（${cfg.remoteFolder}/tomato_sync.tdbak），请先上传")
        val payload = decodeZipPayload(downloaded)
        val summary = mergePayloadIntoLocal(payload)
        val msg = "已拉取并合并（$summary）"
        recordSyncOutcome(msg)
        msg
    }

    suspend fun pullAndOverwriteLocal(): Result<String> = withSyncLock {
        val cfg = config.value
        require(cfg.isConfigured) { "请先配置 WebDAV 账号信息" }
        val auth = basicAuthHeader(cfg.username, cfg.password)
        val downloaded = downloadRemoteBytes(remoteFileUrl(cfg), auth)
            ?: error("云端暂无备份文件（${cfg.remoteFolder}/tomato_sync.tdbak），无法覆盖本地")
        val payload = decodeZipPayload(downloaded)
        val summary = overwriteLocalWithPayload(payload)
        val msg = "已清空本地并同步为云端数据（$summary）"
        recordSyncOutcome(msg)
        msg
    }

    fun triggerAutoSyncIfEnabled() {
        val cfg = config.value
        if (!cfg.autoSyncAfterFocus || !cfg.isConfigured) return
        scope.launch {
            twoWaySync()
        }
    }

    private suspend fun withSyncLock(block: suspend () -> String): Result<String> {
        if (_isSyncing.value) return Result.failure(IllegalStateException("正在同步中，请稍候"))
        _isSyncing.value = true
        return try {
            withContext(Dispatchers.IO) {
                runCatching { block() }
            }.onFailure { err ->
                recordSyncOutcome("同步失败：${err.message ?: "未知错误"}")
            }
        } finally {
            _isSyncing.value = false
        }
    }

    private suspend fun uploadLocalPayload(remoteUrl: String, auth: String): String {
        val payload = BackupPayload(
            todos = todoRepository.getAllTodos(),
            collections = collectionRepository.observeCollections().first(),
            records = focusRecordRepository.observeAll().first(),
            futureEvents = futureEventRepository.observeAll().first()
        )
        val json = BackupCodec.encodeBackupJson(payload)
        val zipBytes = ByteArrayOutputStream().use { baos ->
            ZipOutputStream(baos).use { zos ->
                zos.putNextEntry(ZipEntry("backup.json"))
                zos.write(json.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            baos.toByteArray()
        }
        val req = Request.Builder()
            .url(remoteUrl)
            .put(zipBytes.toRequestBody("application/octet-stream".toMediaType()))
            .header("Authorization", auth)
            .header("User-Agent", "TomatoToDo-PureOffline/1.0")
            .build()
        httpClient.newCall(req).execute().use { resp ->
            val code = resp.code
            if (code !in 200..299) {
                if (code == 401 || code == 403) {
                    error("认证失败（HTTP $code），请检查应用密码")
                }
                error("上传失败（HTTP $code）")
            }
        }
        return "${payload.todos.size} 条待办 · ${payload.records.size} 条记录"
    }

    private fun downloadRemoteBytes(remoteUrl: String, auth: String): ByteArray? {
        val req = Request.Builder()
            .url(remoteUrl)
            .get()
            .header("Authorization", auth)
            .header("User-Agent", "TomatoToDo-PureOffline/1.0")
            .build()
        httpClient.newCall(req).execute().use { resp ->
            return when (val code = resp.code) {
                200 -> resp.body?.bytes()
                404 -> null
                401, 403 -> error("认证失败（HTTP $code），请检查账号或应用密码")
                else -> error("下载失败（HTTP $code）")
            }
        }
    }

    private fun ensureFolder(cfg: WebDavConfig, auth: String) {
        val folderUrl = "${normalizeBaseUrl(cfg.serverUrl)}${cfg.remoteFolder}/"
        val req = Request.Builder()
            .url(folderUrl)
            .method("MKCOL", ByteArray(0).toRequestBody(null))
            .header("Authorization", auth)
            .header("User-Agent", "TomatoToDo-PureOffline/1.0")
            .build()
        httpClient.newCall(req).execute().use { resp ->
            val code = resp.code
            if (code == 401 || code == 403) {
                error("认证失败（HTTP $code），请检查账号或应用密码")
            }
        }
    }

    private fun decodeZipPayload(zipBytes: ByteArray): BackupPayload {
        var jsonText: String? = null
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name == "backup.json") {
                    jsonText = zis.readBytes().toString(Charsets.UTF_8)
                    break
                }
                entry = zis.nextEntry
            }
        }
        return BackupCodec.decodeBackupJson(jsonText ?: error("云端备份格式无效（缺少 backup.json）"))
    }

    private suspend fun mergePayloadIntoLocal(payload: BackupPayload): String {
        var addedCollections = 0
        payload.collections.forEach { c ->
            if (!collectionRepository.existsByName(c.name.value)) {
                collectionRepository.save(c.copy(id = CollectionId(0L)))
                addedCollections++
            }
        }

        var addedTodos = 0
        payload.todos.forEach { t ->
            if (!todoRepository.existsByName(t.name.value)) {
                todoRepository.save(
                    t.copy(
                        id = TodoId(0L),
                        collectionId = null
                    )
                )
                addedTodos++
            }
        }

        val existingRecordKeys = focusRecordRepository.observeAll().first()
            .map { Triple(it.startedAtMillis, it.endedAtMillis, it.todoNameSnapshot) }
            .toHashSet()
        val newRecords = payload.records.filter {
            Triple(it.startedAtMillis, it.endedAtMillis, it.todoNameSnapshot) !in existingRecordKeys
        }
        if (newRecords.isNotEmpty()) {
            focusRecordRepository.insertAll(newRecords)
        }

        val existingEventKeys = futureEventRepository.observeAll().first()
            .map { Triple(it.title, it.targetEpochDay, it.repeatCycle) }
            .toHashSet()
        var addedEvents = 0
        payload.futureEvents.forEach { e ->
            if (Triple(e.title, e.targetEpochDay, e.repeatCycle) !in existingEventKeys) {
                futureEventRepository.save(e.copy(id = 0L))
                addedEvents++
            }
        }

        return "新增 $addedTodos 条待办、${newRecords.size} 条专注记录"
    }

    private suspend fun overwriteLocalWithPayload(payload: BackupPayload): String {
        todoRepository.clearAll()
        collectionRepository.clearAll()
        focusRecordRepository.clearAll()
        futureEventRepository.clearAll()

        val collectionIdMap = mutableMapOf<Long, CollectionId>()
        payload.collections.forEach { c ->
            val oldId = c.id.value
            val newId = collectionRepository.save(c.copy(id = CollectionId(0L)))
            if (oldId > 0L) {
                collectionIdMap[oldId] = newId
            }
        }

        payload.todos.forEach { t ->
            val mappedColId = t.collectionId?.value?.let { collectionIdMap[it] }
            todoRepository.save(
                t.copy(
                    id = TodoId(0L),
                    collectionId = mappedColId
                )
            )
        }

        if (payload.records.isNotEmpty()) {
            focusRecordRepository.insertAll(payload.records)
        }

        payload.futureEvents.forEach { e ->
            futureEventRepository.save(e.copy(id = 0L))
        }

        return "${payload.todos.size} 条待办 · ${payload.records.size} 条记录"
    }

    private suspend fun recordSyncOutcome(status: String) {
        app.webDavDataStore.edit { prefs ->
            prefs[Keys.LAST_SYNC_MILLIS] = System.currentTimeMillis()
            prefs[Keys.LAST_SYNC_STATUS] = status
        }
    }

    private fun normalizeBaseUrl(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.endsWith("/")) trimmed else "$trimmed/"
    }

    private fun remoteFileUrl(cfg: WebDavConfig): String =
        "${normalizeBaseUrl(cfg.serverUrl)}${cfg.remoteFolder}/tomato_sync.tdbak"

    private fun basicAuthHeader(username: String, password: String): String =
        Credentials.basic(username, password, Charsets.UTF_8)
}
