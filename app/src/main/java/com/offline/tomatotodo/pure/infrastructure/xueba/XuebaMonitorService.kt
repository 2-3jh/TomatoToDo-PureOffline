package com.offline.tomatotodo.pure.infrastructure.xueba

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.offline.tomatotodo.pure.TomatoPureApp
import com.offline.tomatotodo.pure.presentation.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground monitor service for Xueba mode. Polls UsageStatsManager every 800ms and
 * displays a blocking SYSTEM_ALERT_WINDOW overlay when a non-whitelisted app enters foreground.
 */
class XuebaMonitorService : Service() {

    companion object {
        const val ACTION_START = "com.offline.tomatotodo.pure.action.XUEBA_START"
        const val ACTION_STOP = "com.offline.tomatotodo.pure.action.XUEBA_STOP"
        private const val CHANNEL_ID = "xueba_monitor_channel"
        private const val NOTIFICATION_ID = 1002
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var monitorJob: Job? = null
    private var overlayView: View? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            removeOverlay()
            monitorJob?.cancel()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        startForeground(NOTIFICATION_ID, buildNotification())
        startMonitoring()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        removeOverlay()
        monitorJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    private fun startMonitoring() {
        if (monitorJob?.isActive == true) return
        val controller = (application as TomatoPureApp).container.xuebaController
        monitorJob = scope.launch {
            while (isActive) {
                if (!controller.isEnabled.value) {
                    removeOverlay()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    break
                }
                val fgPkg = controller.queryForegroundPackage()
                val whitelist = controller.whitelist.value
                if (fgPkg != null && fgPkg !in whitelist && controller.hasOverlayPermission()) {
                    showOverlay(fgPkg)
                } else if (fgPkg != null && fgPkg in whitelist) {
                    removeOverlay()
                }
                delay(800L)
            }
        }
    }

    private fun showOverlay(blockedPkg: String) {
        if (overlayView != null) return
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#E6111827"))
            setPadding(64, 64, 64, 64)

            val title = TextView(context).apply {
                text = "学霸模式已开启"
                textSize = 24f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
            }
            val desc = TextView(context).apply {
                text = "当前应用 ($blockedPkg) 不在白名单中\n请保持专注，远离干扰"
                textSize = 15f
                setTextColor(Color.parseColor("#D1D5DB"))
                gravity = Gravity.CENTER
                setPadding(0, 24, 0, 48)
            }
            val backBtn = Button(context).apply {
                text = "返回番茄专注"
                setOnClickListener {
                    removeOverlay()
                    val back = Intent(context, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }
                    startActivity(back)
                }
            }
            addView(title)
            addView(desc)
            addView(backBtn)
        }

        runCatching {
            wm.addView(container, params)
            overlayView = container
        }
    }

    private fun removeOverlay() {
        val view = overlayView ?: return
        overlayView = null
        runCatching {
            val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
            wm.removeView(view)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val pi = PendingIntent.getActivity(
            this, 0, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle("学霸锁机守护中")
            .setContentText("正在拦截白名单外的应用")
            .setOngoing(true)
            .setContentIntent(pi)
            .build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(CHANNEL_ID, "学霸锁机服务", NotificationManager.IMPORTANCE_LOW)
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(ch)
        }
    }
}
