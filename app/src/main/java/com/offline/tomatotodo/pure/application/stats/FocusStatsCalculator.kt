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

data class AchievementBadge(
    val title: String,
    val description: String,
    val unlocked: Boolean
)

data class FocusStatsSummary(
    val totalMinutes: Int,
    val completedCount: Int,
    val abandonedCount: Int,
    val streakDays: Int,
    val totalFocusDays: Int,
    val pieSlices: List<PieSlice>,
    val dailyTrend30: List<DailyTrendPoint>,
    val heatmap140: List<DailyTrendPoint>,
    val weekdayMinutes: List<Int>,
    val hourlyMinutes: List<Int>,
    val achievements: List<AchievementBadge>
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
        val heatmap140 = (139 downTo 0).map { offset ->
            val day = todayEpochDay - offset
            DailyTrendPoint(day, dayMinutesMap[day] ?: 0)
        }

        val allCompletedCount = completedAll.size
        val allTotalMinutes = completedAll.sumOf { it.durationMinutes }
        val hasEarlyMorning = completedAll.any { hourOfMillis(it.startedAtMillis) in 5..8 }
        val achievements = listOf(
            AchievementBadge("初试锋芒", "完成第 1 次离线专注", allCompletedCount >= 1),
            AchievementBadge("渐入佳境", "累计完成 10 次专注", allCompletedCount >= 10),
            AchievementBadge("百炼成钢", "累计专注满 300 分钟", allTotalMinutes >= 300),
            AchievementBadge("千分钟大师", "累计专注满 1000 分钟", allTotalMinutes >= 1000),
            AchievementBadge("七日习惯", "连续专注 7 天", streakDays >= 7),
            AchievementBadge("清晨打卡人", "在早间 5:00-9:00 完成专注", hasEarlyMorning)
        )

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
            heatmap140 = heatmap140,
            weekdayMinutes = weekdayMinutes.toList(),
            hourlyMinutes = hourlyMinutes.toList(),
            achievements = achievements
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
