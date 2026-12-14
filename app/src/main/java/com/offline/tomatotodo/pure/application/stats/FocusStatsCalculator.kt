package com.offline.tomatotodo.pure.application.stats

import com.offline.tomatotodo.pure.domain.model.FocusRecord
import java.util.Calendar

enum class StatsPeriod(val title: String) {
    TODAY("今日"),
    WEEK("本周"),
    MONTH("本月"),
    ALL("全部")
}

data class PieSlice(
    val label: String,
    val minutes: Int,
    val colorArgb: Long
)

data class DailyTrendPoint(
    val epochDay: Long,
    val minutes: Int
)

data class FocusStatsSummary(
    val totalMinutes: Int,
    val completedCount: Int,
    val abandonedCount: Int,
    val streakDays: Int,
    val totalFocusDays: Int,
    val pieSlices: List<PieSlice>,
    val dailyTrend30: List<DailyTrendPoint>,
    val weekdayMinutes: List<Int>,
    val hourlyMinutes: List<Int>
)

/**
 * Pure Kotlin statistics aggregator for offline focus records.
 * Computes period totals, task distribution pie slices, 30-day trend,
 * weekday heatmap (Mon..Sun), 24-hour distribution, and focus streaks.
 */
object FocusStatsCalculator {

    private val SLICE_COLORS = listOf(
        0xFF4285F4L,
        0xFF34A853L,
        0xFFFBBC05L,
        0xFFEA4335L,
        0xFFAB47BCL,
        0xFF26A69AL
    )

    fun compute(
        allRecords: List<FocusRecord>,
        period: StatsPeriod,
        todayEpochDay: Long,
        hourOfMillis: (Long) -> Int = { millis ->
            Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.HOUR_OF_DAY)
        }
    ): FocusStatsSummary {
        val completedAll = allRecords.filter { !it.abandoned }
        val activeDays = completedAll.filter { it.durationMinutes > 0 }.map { it.epochDay }.toSet()
        val streakDays = computeStreak(activeDays, todayEpochDay)

        val filtered = when (period) {
            StatsPeriod.TODAY -> allRecords.filter { it.epochDay == todayEpochDay }
            StatsPeriod.WEEK -> allRecords.filter { it.epochDay in (todayEpochDay - 6L)..todayEpochDay }
            StatsPeriod.MONTH -> allRecords.filter { it.epochDay in (todayEpochDay - 29L)..todayEpochDay }
            StatsPeriod.ALL -> allRecords
        }

        val completed = filtered.filter { !it.abandoned }
        val abandoned = filtered.filter { it.abandoned }
        val totalMinutes = completed.sumOf { it.durationMinutes }

        val groupedByTask = completed
            .groupBy { it.todoNameSnapshot.ifBlank { "未命名任务" } }
            .mapValues { (_, list) -> list.sumOf { it.durationMinutes } }
            .entries
            .filter { it.value > 0 }
            .sortedByDescending { it.value }

        val topSlices = groupedByTask.take(5).mapIndexed { idx, entry ->
            PieSlice(entry.key, entry.value, SLICE_COLORS[idx % SLICE_COLORS.size])
        }.toMutableList()
        val otherMinutes = groupedByTask.drop(5).sumOf { it.value }
        if (otherMinutes > 0) {
            topSlices.add(PieSlice("其他", otherMinutes, 0xFF90A4AEL))
        }

        val dayMinutesMap = completedAll.groupBy { it.epochDay }
            .mapValues { (_, list) -> list.sumOf { it.durationMinutes } }
        val dailyTrend30 = (29 downTo 0).map { offset ->
            val day = todayEpochDay - offset
            DailyTrendPoint(day, dayMinutesMap[day] ?: 0)
        }

        // EpochDay 0 = 1970-01-01 (Thursday, index 3 if Mon=0..Sun=6)
        val weekdayMinutes = IntArray(7)
        completed.forEach { rec ->
            val dow = (((rec.epochDay + 3L) % 7L + 7L) % 7L).toInt()
            weekdayMinutes[dow] += rec.durationMinutes
        }

        val hourlyMinutes = IntArray(24)
        completed.forEach { rec ->
            val hr = hourOfMillis(rec.startedAtMillis).coerceIn(0, 23)
            hourlyMinutes[hr] += rec.durationMinutes
        }

        return FocusStatsSummary(
            totalMinutes = totalMinutes,
            completedCount = completed.size,
            abandonedCount = abandoned.size,
            streakDays = streakDays,
            totalFocusDays = activeDays.size,
            pieSlices = topSlices,
            dailyTrend30 = dailyTrend30,
            weekdayMinutes = weekdayMinutes.toList(),
            hourlyMinutes = hourlyMinutes.toList()
        )
    }

    private fun computeStreak(activeDays: Set<Long>, todayEpochDay: Long): Int {
        if (activeDays.isEmpty()) return 0
        var cursor = if (todayEpochDay in activeDays) todayEpochDay else todayEpochDay - 1L
        var streak = 0
        while (cursor in activeDays) {
            streak++
            cursor--
        }
        return streak
    }
}
