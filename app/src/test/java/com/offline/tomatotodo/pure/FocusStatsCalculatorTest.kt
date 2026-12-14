package com.offline.tomatotodo.pure

import com.offline.tomatotodo.pure.application.stats.FocusStatsCalculator
import com.offline.tomatotodo.pure.application.stats.StatsPeriod
import com.offline.tomatotodo.pure.domain.model.FocusRecord
import org.junit.Assert.assertEquals
import org.junit.Test

class FocusStatsCalculatorTest {

    @Test
    fun `computes today totals, streak, and excludes abandoned minutes`() {
        val today = 20_000L
        val records = listOf(
            FocusRecord(1, 1L, "高数复习", 25, 0L, 1_500_000L, today, abandoned = false),
            FocusRecord(2, 2L, "英语阅读", 15, 0L, 900_000L, today, abandoned = false),
            FocusRecord(3, 1L, "高数复习", 10, 0L, 600_000L, today, abandoned = true),
            FocusRecord(4, 1L, "高数复习", 30, 0L, 1_800_000L, today - 1L, abandoned = false),
            FocusRecord(5, 1L, "高数复习", 20, 0L, 1_200_000L, today - 3L, abandoned = false)
        )

        val todaySummary = FocusStatsCalculator.compute(records, StatsPeriod.TODAY, today) { 9 }
        assertEquals(40, todaySummary.totalMinutes)
        assertEquals(2, todaySummary.completedCount)
        assertEquals(1, todaySummary.abandonedCount)
        assertEquals(2, todaySummary.streakDays)
        assertEquals(3, todaySummary.totalFocusDays)
        assertEquals(2, todaySummary.pieSlices.size)
        assertEquals("高数复习", todaySummary.pieSlices[0].label)
        assertEquals(25, todaySummary.pieSlices[0].minutes)
        assertEquals(40, todaySummary.hourlyMinutes[9])

        val weekSummary = FocusStatsCalculator.compute(records, StatsPeriod.WEEK, today) { 14 }
        assertEquals(90, weekSummary.totalMinutes)
        assertEquals(4, weekSummary.completedCount)
    }
}
