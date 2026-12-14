package com.offline.tomatotodo.pure.application.stats

import com.offline.tomatotodo.pure.domain.model.FutureEvent
import com.offline.tomatotodo.pure.domain.model.FutureRepeatCycle
import java.util.Calendar
import java.util.TimeZone

/**
 * Pure JVM calendar calculator for one-shot and recurring (weekly/monthly/yearly anniversary)
 * FutureEvents using UTC epochDay arithmetic so DatePicker UTC millis align 1:1.
 */
object FutureEventCalculator {

    private const val DAY_MS = 86_400_000L
    private val utc = TimeZone.getTimeZone("UTC")

    fun nextOccurrenceEpochDay(event: FutureEvent, todayEpochDay: Long): Long {
        val baseDay = event.targetEpochDay
        return when (event.repeatCycle) {
            FutureRepeatCycle.NONE -> baseDay
            FutureRepeatCycle.WEEKLY -> {
                if (baseDay >= todayEpochDay) baseDay
                else {
                    val weeks = (todayEpochDay - baseDay + 6L) / 7L
                    baseDay + weeks * 7L
                }
            }
            FutureRepeatCycle.MONTHLY -> {
                if (baseDay >= todayEpochDay) return baseDay
                val cal = utcCal(baseDay)
                val targetDom = cal.get(Calendar.DAY_OF_MONTH)
                val todayCal = utcCal(todayEpochDay)
                val probe = Calendar.getInstance(utc).apply {
                    clear()
                    set(todayCal.get(Calendar.YEAR), todayCal.get(Calendar.MONTH), 1, 0, 0, 0)
                    val maxDom = getActualMaximum(Calendar.DAY_OF_MONTH)
                    set(Calendar.DAY_OF_MONTH, minOf(targetDom, maxDom))
                }
                if (epochDayOf(probe) < todayEpochDay) {
                    probe.set(Calendar.DAY_OF_MONTH, 1)
                    probe.add(Calendar.MONTH, 1)
                    val maxDom = probe.getActualMaximum(Calendar.DAY_OF_MONTH)
                    probe.set(Calendar.DAY_OF_MONTH, minOf(targetDom, maxDom))
                }
                epochDayOf(probe)
            }
            FutureRepeatCycle.YEARLY -> {
                if (baseDay >= todayEpochDay) return baseDay
                val baseCal = utcCal(baseDay)
                val targetMonth = baseCal.get(Calendar.MONTH)
                val targetDom = baseCal.get(Calendar.DAY_OF_MONTH)
                val todayCal = utcCal(todayEpochDay)
                val probe = Calendar.getInstance(utc).apply {
                    clear()
                    set(todayCal.get(Calendar.YEAR), targetMonth, 1, 0, 0, 0)
                    val maxDom = getActualMaximum(Calendar.DAY_OF_MONTH)
                    set(Calendar.DAY_OF_MONTH, minOf(targetDom, maxDom))
                }
                if (epochDayOf(probe) < todayEpochDay) {
                    probe.add(Calendar.YEAR, 1)
                    probe.set(Calendar.MONTH, targetMonth)
                    probe.set(Calendar.DAY_OF_MONTH, 1)
                    val maxDom = probe.getActualMaximum(Calendar.DAY_OF_MONTH)
                    probe.set(Calendar.DAY_OF_MONTH, minOf(targetDom, maxDom))
                }
                epochDayOf(probe)
            }
        }
    }

    fun formatEpochDay(epochDay: Long): String {
        val cal = utcCal(epochDay)
        return String.format(
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun formatCountdownBadge(event: FutureEvent, todayEpochDay: Long): Pair<String, String> {
        val nextDay = nextOccurrenceEpochDay(event, todayEpochDay)
        val diff = nextDay - todayEpochDay
        val badge = when {
            diff > 0 -> "还有 $diff 天"
            diff == 0L -> "就是今天"
            else -> "已过 ${-diff} 天"
        }
        val dateStr = formatEpochDay(nextDay)
        return badge to dateStr
    }

    fun epochDayFromUtcMillis(utcMillis: Long): Long = utcMillis / DAY_MS

    fun utcMillisFromEpochDay(epochDay: Long): Long = epochDay * DAY_MS

    private fun utcCal(epochDay: Long): Calendar = Calendar.getInstance(utc).apply {
        timeInMillis = epochDay * DAY_MS
    }

    private fun epochDayOf(cal: Calendar): Long = cal.timeInMillis / DAY_MS
}
