package com.offline.tomatotodo.pure

import com.offline.tomatotodo.pure.application.stats.FutureEventCalculator
import com.offline.tomatotodo.pure.domain.model.FutureEvent
import com.offline.tomatotodo.pure.domain.model.FutureRepeatCycle
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class FutureEventCalculatorTest {

    private fun day(year: Int, month: Int, dom: Int): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month - 1, dom, 0, 0, 0)
        }
        return cal.timeInMillis / 86_400_000L
    }

    @Test
    fun `yearly anniversary rolls forward to next year when passed`() {
        val anniversary = FutureEvent(
            title = "结婚纪念日",
            targetEpochDay = day(2024, 5, 20),
            colorArgb = 0,
            repeatCycle = FutureRepeatCycle.YEARLY
        )
        val today = day(2026, 6, 1)
        val next = FutureEventCalculator.nextOccurrenceEpochDay(anniversary, today)
        assertEquals("2027-05-20", FutureEventCalculator.formatEpochDay(next))
    }

    @Test
    fun `monthly event clamps end-of-month dates safely`() {
        val payday = FutureEvent(
            title = "月末复盘",
            targetEpochDay = day(2026, 1, 31),
            colorArgb = 0,
            repeatCycle = FutureRepeatCycle.MONTHLY
        )
        val today = day(2026, 2, 10)
        val next = FutureEventCalculator.nextOccurrenceEpochDay(payday, today)
        assertEquals("2026-02-28", FutureEventCalculator.formatEpochDay(next))
    }
}
