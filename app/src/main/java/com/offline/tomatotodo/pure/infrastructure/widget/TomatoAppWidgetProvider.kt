package com.offline.tomatotodo.pure.infrastructure.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.offline.tomatotodo.pure.R
import com.offline.tomatotodo.pure.TomatoPureApp
import com.offline.tomatotodo.pure.presentation.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Home-screen offline AppWidget showing today's total focus minutes and nearest FutureEvent.
 */
class TomatoAppWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as TomatoPureApp
                val today = app.container.clockProvider.currentEpochDay()
                val todayRecords = app.container.focusRecordRepository.observeRecordsByEpochDay(today).first()
                val todayMins = todayRecords.filter { !it.abandoned }.sumOf { it.durationMinutes }
                val events = app.container.futureEventRepository.observeAll().first()
                val nearest = events.minByOrNull { kotlin.math.abs(it.targetEpochDay - today) }
                val eventText = if (nearest != null) {
                    val diff = nearest.targetEpochDay - today
                    when {
                        diff > 0 -> "${nearest.title} · 还有 $diff 天"
                        diff == 0L -> "${nearest.title} · 就是今天"
                        else -> "${nearest.title} · 已过 ${-diff} 天"
                    }
                } else {
                    "点击打开番茄钟开始专注"
                }

                val clickIntent = Intent(context, MainActivity::class.java)
                val pi = PendingIntent.getActivity(
                    context,
                    0,
                    clickIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                appWidgetIds.forEach { id ->
                    val views = RemoteViews(context.packageName, R.layout.widget_tomato_summary).apply {
                        setTextViewText(R.id.widget_today_minutes, "今日已专注：$todayMins 分钟")
                        setTextViewText(R.id.widget_future_event, eventText)
                        setOnClickPendingIntent(R.id.widget_root, pi)
                    }
                    appWidgetManager.updateAppWidget(id, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
