package com.offline.tomatotodo.pure.infrastructure.timer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.offline.tomatotodo.pure.TomatoPureApp
import com.offline.tomatotodo.pure.domain.model.FocusSessionState
import com.offline.tomatotodo.pure.domain.model.TimerUiSnapshot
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
 * Foreground service keeping the focus timer alive with a persistent notification
 * and 250ms tick cadence backed by SystemClock.elapsedRealtime() in [FocusTimerController].
 */
class TimerForegroundService : Service() {

    companion object {
        const val ACTION_START = "com.offline.tomatotodo.pure.action.TIMER_START"
        const val ACTION_STOP = "com.offline.tomatotodo.pure.action.TIMER_STOP"
        private const val CHANNEL_ID = "focus_timer_channel"
        private const val NOTIFICATION_ID = 1001
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickJob: Job? = null
    private var lastNotifiedSecond = -1L

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            tickJob?.cancel()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val controller = (application as TomatoPureApp).container.timerController
        val initialSnap = controller.snapshot.value
        startForeground(NOTIFICATION_ID, buildNotification(initialSnap))
        startTickLoop(controller)
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        tickJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startTickLoop(controller: FocusTimerController) {
        if (tickJob?.isActive == true) return
        tickJob = serviceScope.launch {
            while (isActive) {
                val (snap, didFinish) = controller.onServiceTick()
                if (snap.state == FocusSessionState.IDLE || snap.state == FocusSessionState.PAUSED) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    break
                }

                val currentSec = snap.displayMillis / 1000L
                if (currentSec != lastNotifiedSecond) {
                    lastNotifiedSecond = currentSec
                    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.notify(NOTIFICATION_ID, buildNotification(snap))
                }

                if (didFinish) {
                    if (controller.vibrationEnabled.value) {
                        vibrateOnce()
                    }
                    controller.handleCompletionTransition()
                }
                delay(250L)
            }
        }
    }

    private fun buildNotification(snap: TimerUiSnapshot): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val totalSec = (snap.displayMillis / 1000L).coerceAtLeast(0L)
        val mm = totalSec / 60L
        val ss = totalSec % 60L
        val formatted = String.format("%02d:%02d", mm, ss)
        val title = if (snap.state == FocusSessionState.RESTING) {
            "休息中 · $formatted"
        } else {
            "${snap.todoName.ifBlank { "专注中" }} · $formatted"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText("离线专注计时运行中")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "专注计时器",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "保持番茄专注计时在后台准确运行"
                setShowBadge(false)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    private fun vibrateOnce() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.vibrate(
                    VibrationEffect.createOneShot(450L, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val v = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v.vibrate(VibrationEffect.createOneShot(450L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(450L)
                }
            }
        }
    }
}
