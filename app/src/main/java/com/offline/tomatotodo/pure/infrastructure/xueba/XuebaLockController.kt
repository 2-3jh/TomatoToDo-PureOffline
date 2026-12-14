package com.offline.tomatotodo.pure.infrastructure.xueba

import android.app.AppOpsManager
import android.app.Application
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private val Context.xuebaDataStore by preferencesDataStore(name = "xueba_lock_store")

data class InstalledAppEntry(
    val packageName: String,
    val label: String
)

/**
 * Controls Xueba (strict focus) app-locking using UsageStatsManager + SYSTEM_ALERT_WINDOW.
 * Strictly offline: inspects only local installed packages and local UsageEvents.
 */
class XuebaLockController(private val app: Application) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private object Keys {
        val ENABLED = booleanPreferencesKey("xueba_enabled")
        val WHITELIST = stringSetPreferencesKey("xueba_whitelist")
    }

    val isEnabled: StateFlow<Boolean> = app.xuebaDataStore.data
        .map { it[Keys.ENABLED] ?: false }
        .stateIn(scope, SharingStarted.Eagerly, false)

    val whitelist: StateFlow<Set<String>> = app.xuebaDataStore.data
        .map { it[Keys.WHITELIST] ?: defaultWhitelist() }
        .stateIn(scope, SharingStarted.Eagerly, defaultWhitelist())

    private val _installedApps = MutableStateFlow<List<InstalledAppEntry>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppEntry>> = _installedApps.asStateFlowCompat()

    private fun <T> MutableStateFlow<T>.asStateFlowCompat(): StateFlow<T> = this

    fun hasUsageStatsPermission(): Boolean {
        val appOps = app.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                app.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                app.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun hasOverlayPermission(): Boolean = Settings.canDrawOverlays(app)

    fun setEnabled(enabled: Boolean) {
        scope.launch {
            app.xuebaDataStore.edit { it[Keys.ENABLED] = enabled }
            val intent = Intent(app, XuebaMonitorService::class.java).apply {
                action = if (enabled) XuebaMonitorService.ACTION_START else XuebaMonitorService.ACTION_STOP
            }
            if (enabled) {
                ContextCompat.startForegroundService(app, intent)
            } else {
                app.startService(intent)
            }
        }
    }

    fun toggleWhitelistPackage(pkg: String) {
        if (pkg == app.packageName) return
        scope.launch {
            app.xuebaDataStore.edit { prefs ->
                val cur = (prefs[Keys.WHITELIST] ?: defaultWhitelist()).toMutableSet()
                if (pkg in cur) cur.remove(pkg) else cur.add(pkg)
                cur.add(app.packageName)
                prefs[Keys.WHITELIST] = cur
            }
        }
    }

    fun refreshInstalledApps() {
        scope.launch(Dispatchers.IO) {
            val pm = app.packageManager
            val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
                .filter { info ->
                    val isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                    val isUpdatedSystem = (info.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                    (!isSystem || isUpdatedSystem) && info.packageName != app.packageName
                }
                .map { info ->
                    InstalledAppEntry(
                        packageName = info.packageName,
                        label = pm.getApplicationLabel(info).toString()
                    )
                }
                .sortedBy { it.label }
            _installedApps.value = apps
        }
    }

    fun queryForegroundPackage(): String? {
        if (!hasUsageStatsPermission()) return null
        val usm = app.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val end = System.currentTimeMillis()
        val begin = end - 10_000L
        val events = usm.queryEvents(begin, end)
        val event = UsageEvents.Event()
        var lastPkg: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && event.eventType == UsageEvents.Event.ACTIVITY_RESUMED)
            ) {
                lastPkg = event.packageName
            }
        }
        return lastPkg
    }

    private fun defaultWhitelist(): Set<String> {
        val set = mutableSetOf(
            app.packageName,
            "com.android.settings",
            "com.android.dialer",
            "com.android.systemui"
        )
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        app.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo?.packageName?.let { set.add(it) }
        return set
    }
}
