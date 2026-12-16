package com.offline.tomatotodo.pure.infrastructure.importexport

import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.offline.tomatotodo.pure.application.importexport.BackupCodec
import com.offline.tomatotodo.pure.application.importexport.BackupPayload
import com.offline.tomatotodo.pure.domain.model.AudioCategory
import com.offline.tomatotodo.pure.domain.model.AudioTrack
import com.offline.tomatotodo.pure.domain.port.CollectionRepository
import com.offline.tomatotodo.pure.domain.port.FocusRecordRepository
import com.offline.tomatotodo.pure.domain.port.FutureEventRepository
import com.offline.tomatotodo.pure.domain.port.TodoRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

private val Context.resourceDataStore by preferencesDataStore(name = "local_resource_hub")

data class ImportedResource(
    val name: String,
    val path: String
)

/**
 * Pure offline SAF resource importer (images, audio, fonts, `.ttpack` theme packs)
 * and `.tdbak` / CSV / Markdown backup & export manager.
 */
class LocalResourceAndBackupManager(
    private val app: Application,
    private val todoRepository: TodoRepository,
    private val collectionRepository: CollectionRepository,
    private val focusRecordRepository: FocusRecordRepository,
    private val futureEventRepository: FutureEventRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private object Keys {
        val THEME_COLOR = intPreferencesKey("custom_theme_color_argb")
        val DARK_MODE = booleanPreferencesKey("custom_dark_mode")
        val WALLPAPERS = stringSetPreferencesKey("imported_wallpapers")
        val AUDIOS = stringSetPreferencesKey("imported_audios")
        val FONTS = stringSetPreferencesKey("imported_fonts")
        val SELECTED_CUSTOM_WP = stringPreferencesKey("selected_custom_wallpaper_path")
        val SELECTED_CUSTOM_FONT = stringPreferencesKey("selected_custom_font_path")
        val MAIN_BG_SPEC = stringPreferencesKey("main_background_spec")
        val USE_PHOTO_TODO_CARDS = booleanPreferencesKey("use_photo_todo_cards")
    }

    val themeColorArgb: StateFlow<Int> = app.resourceDataStore.data
        .map { it[Keys.THEME_COLOR] ?: 0xFF728AA6.toInt() }
        .stateIn(scope, SharingStarted.Eagerly, 0xFF728AA6.toInt())

    val darkMode: StateFlow<Boolean> = app.resourceDataStore.data
        .map { it[Keys.DARK_MODE] ?: false }
        .stateIn(scope, SharingStarted.Eagerly, false)

    val importedWallpapers: StateFlow<List<ImportedResource>> = app.resourceDataStore.data
        .map { parseResourceSet(it[Keys.WALLPAPERS]) }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val importedAudios: StateFlow<List<ImportedResource>> = app.resourceDataStore.data
        .map { parseResourceSet(it[Keys.AUDIOS]) }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val importedFonts: StateFlow<List<ImportedResource>> = app.resourceDataStore.data
        .map { parseResourceSet(it[Keys.FONTS]) }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val selectedCustomWallpaperPath: StateFlow<String?> = app.resourceDataStore.data
        .map { it[Keys.SELECTED_CUSTOM_WP]?.takeIf { p -> p.isNotBlank() && File(p).exists() } }
        .stateIn(scope, SharingStarted.Eagerly, null)

    val selectedCustomFontPath: StateFlow<String?> = app.resourceDataStore.data
        .map { it[Keys.SELECTED_CUSTOM_FONT]?.takeIf { p -> p.isNotBlank() && File(p).exists() } }
        .stateIn(scope, SharingStarted.Eagerly, null)

    val mainBackgroundSpec: StateFlow<String?> = app.resourceDataStore.data
        .map { it[Keys.MAIN_BG_SPEC]?.takeIf { s -> s.isNotBlank() } }
        .stateIn(scope, SharingStarted.Eagerly, null)

    val usePhotoTodoCards: StateFlow<Boolean> = app.resourceDataStore.data
        .map { it[Keys.USE_PHOTO_TODO_CARDS] ?: false }
        .stateIn(scope, SharingStarted.Eagerly, false)

    fun setUsePhotoTodoCards(enabled: Boolean) {
        scope.launch {
            app.resourceDataStore.edit { it[Keys.USE_PHOTO_TODO_CARDS] = enabled }
        }
    }

    fun setMainBackgroundSpec(spec: String?) {
        scope.launch {
            app.resourceDataStore.edit { prefs ->
                if (spec == null) prefs.remove(Keys.MAIN_BG_SPEC) else prefs[Keys.MAIN_BG_SPEC] = spec
            }
        }
    }

    fun setSelectedCustomWallpaperPath(path: String?) {
        scope.launch {
            app.resourceDataStore.edit { prefs ->
                if (path == null) prefs.remove(Keys.SELECTED_CUSTOM_WP) else prefs[Keys.SELECTED_CUSTOM_WP] = path
            }
        }
    }

    fun setSelectedCustomFontPath(path: String?) {
        scope.launch {
            app.resourceDataStore.edit { prefs ->
                if (path == null) prefs.remove(Keys.SELECTED_CUSTOM_FONT) else prefs[Keys.SELECTED_CUSTOM_FONT] = path
            }
        }
    }

    fun setThemeColor(colorArgb: Int) {
        scope.launch {
            app.resourceDataStore.edit { it[Keys.THEME_COLOR] = colorArgb }
        }
    }

    fun setDarkMode(enabled: Boolean) {
        scope.launch {
            app.resourceDataStore.edit { it[Keys.DARK_MODE] = enabled }
        }
    }

    suspend fun importLocalWallpaper(uri: Uri): Result<String> = copyFromUri(uri, "custom_wallpapers", Keys.WALLPAPERS)

    suspend fun importLocalAudio(uri: Uri): Result<String> = copyFromUri(uri, "custom_audio", Keys.AUDIOS)

    suspend fun importLocalFont(uri: Uri): Result<String> = copyFromUri(uri, "custom_fonts", Keys.FONTS)

    fun customAudioTracks(): List<AudioTrack> =
        importedAudios.value.mapIndexed { idx, res ->
            AudioTrack(
                id = "custom_$idx",
                title = res.name.substringBeforeLast('.'),
                category = AudioCategory.AMBIENT,
                rawResName = "file://${res.path}"
            )
        }

    suspend fun importTtPack(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val extractDir = File(app.filesDir, "ttpacks/${System.currentTimeMillis()}").apply { mkdirs() }
            app.contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(input).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory && BackupCodec.isSafeZipEntry(extractDir, entry.name)) {
                            val outFile = File(extractDir, entry.name)
                            outFile.parentFile?.mkdirs()
                            FileOutputStream(outFile).use { fos -> zis.copyTo(fos) }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            } ?: error("无法读取主题包")

            val manifestFile = File(extractDir, "manifest.json")
            if (!manifestFile.exists()) {
                return@runCatching "已解压主题包（未含 manifest.json）"
            }
            val manifest = BackupCodec.parseTtPackManifest(manifestFile.readText())
            manifest.primaryColorArgb?.let { color ->
                app.resourceDataStore.edit { it[Keys.THEME_COLOR] = color }
            }
            manifest.wallpaperEntry?.let { rel ->
                val wpFile = File(extractDir, rel)
                if (wpFile.exists()) {
                    recordResource(Keys.WALLPAPERS, wpFile.name, wpFile.absolutePath)
                }
            }
            manifest.audioEntry?.let { rel ->
                val audioFile = File(extractDir, rel)
                if (audioFile.exists()) {
                    recordResource(Keys.AUDIOS, audioFile.name, audioFile.absolutePath)
                }
            }
            "已导入主题包「${manifest.name}」"
        }
    }

    suspend fun exportTdbak(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = BackupPayload(
                todos = todoRepository.getAllTodos(),
                collections = collectionRepository.observeCollections().first(),
                records = focusRecordRepository.observeAll().first(),
                futureEvents = futureEventRepository.observeAll().first()
            )
            val json = BackupCodec.encodeBackupJson(payload)
            app.contentResolver.openOutputStream(uri)?.use { out ->
                ZipOutputStream(out).use { zos ->
                    zos.putNextEntry(ZipEntry("backup.json"))
                    zos.write(json.toByteArray(Charsets.UTF_8))
                    zos.closeEntry()
                }
            } ?: error("无法写入备份文件")
            "已备份 ${payload.todos.size} 条待办、${payload.records.size} 条专注记录"
        }
    }

    suspend fun importTdbak(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            var jsonText: String? = null
            app.contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(input).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (entry.name == "backup.json") {
                            jsonText = zis.readBytes().toString(Charsets.UTF_8)
                            break
                        }
                        entry = zis.nextEntry
                    }
                }
            } ?: error("无法读取备份文件")

            val payload = BackupCodec.decodeBackupJson(jsonText ?: error("备份中缺少 backup.json"))
            payload.collections.forEach { c ->
                if (!collectionRepository.existsByName(c.name.value)) {
                    collectionRepository.save(c.copy(id = com.offline.tomatotodo.pure.domain.model.CollectionId(0L)))
                }
            }
            payload.todos.forEach { t ->
                if (!todoRepository.existsByName(t.name.value)) {
                    todoRepository.save(
                        t.copy(
                            id = com.offline.tomatotodo.pure.domain.model.TodoId(0L),
                            collectionId = null
                        )
                    )
                }
            }
            if (payload.records.isNotEmpty()) {
                focusRecordRepository.insertAll(payload.records)
            }
            payload.futureEvents.forEach { e ->
                futureEventRepository.save(e.copy(id = 0L))
            }
            "已恢复 ${payload.todos.size} 条待办、${payload.records.size} 条记录"
        }
    }

    suspend fun exportCsvReport(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val records = focusRecordRepository.observeAll().first()
            val csv = BackupCodec.exportCsv(records)
            app.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(csv.toByteArray(Charsets.UTF_8))
            } ?: error("无法写入 CSV")
            "已导出 ${records.size} 条专注记录 (CSV)"
        }
    }

    suspend fun exportMarkdownReport(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val records = focusRecordRepository.observeAll().first()
            val md = BackupCodec.exportMarkdown(records)
            app.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(md.toByteArray(Charsets.UTF_8))
            } ?: error("无法写入 Markdown")
            "已导出 ${records.size} 条专注记录 (Markdown)"
        }
    }

    private suspend fun copyFromUri(
        uri: Uri,
        subDir: String,
        prefKey: androidx.datastore.preferences.core.Preferences.Key<Set<String>>
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val name = queryDisplayName(uri) ?: "imported_${System.currentTimeMillis()}"
            val dir = File(app.filesDir, subDir).apply { mkdirs() }
            val dest = File(dir, "${System.currentTimeMillis()}_$name")
            app.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { out -> input.copyTo(out) }
            } ?: error("无法读取所选文件")
            recordResource(prefKey, name, dest.absolutePath)
            "已导入本地资源：$name"
        }
    }

    private suspend fun recordResource(
        prefKey: androidx.datastore.preferences.core.Preferences.Key<Set<String>>,
        name: String,
        path: String
    ) {
        app.resourceDataStore.edit { prefs ->
            val set = (prefs[prefKey] ?: emptySet()).toMutableSet()
            set.add("$name|$path")
            prefs[prefKey] = set
        }
    }

    private fun parseResourceSet(raw: Set<String>?): List<ImportedResource> =
        (raw ?: emptySet()).mapNotNull { entry ->
            val idx = entry.indexOf('|')
            if (idx <= 0) null else ImportedResource(entry.substring(0, idx), entry.substring(idx + 1))
        }

    private fun queryDisplayName(uri: Uri): String? {
        var result: String? = null
        app.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) result = cursor.getString(idx)
            }
        }
        return result
    }
}
