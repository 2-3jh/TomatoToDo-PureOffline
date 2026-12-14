package com.offline.tomatotodo.pure

import com.offline.tomatotodo.pure.application.focus.FocusTimerStateMachine
import com.offline.tomatotodo.pure.domain.model.FocusSessionState
import com.offline.tomatotodo.pure.domain.model.TimingMode
import com.offline.tomatotodo.pure.domain.model.TodoId
import com.offline.tomatotodo.pure.domain.model.TodoItem
import com.offline.tomatotodo.pure.domain.model.TodoName
import com.offline.tomatotodo.pure.domain.port.ClockProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusTimerStateMachineTest {

    private class FakeElapsedClock(var elapsed: Long = 10_000L) : ClockProvider {
        override fun nowMillis(): Long = 1_000_000L + elapsed
        override fun elapsedRealtimeMillis(): Long = elapsed
        override fun currentEpochDay(): Long = 0L
        override fun epochDayOf(epochMillis: Long): Long = 0L
        override fun nextMidnightMillisAfter(epochMillis: Long): Long = 86_400_000L
    }

    @Test
    fun countdown_pauseResumePreservesExactRemainingMillisWithoutDrift() {
        val clock = FakeElapsedClock(10_000L)
        val sm = FocusTimerStateMachine(clock)
        val item = TodoItem(
            id = TodoId(1L),
            name = TodoName.create("高数").getOrThrow(),
            timingMode = TimingMode.Countdown(25)
        )

        sm.start(item)
        clock.elapsed += 5 * 60_000L // 5 min passed
        val (snap1, done1) = sm.tick()
        assertFalse(done1)
        assertEquals(20 * 60_000L, snap1.displayMillis)

        sm.pause()
        clock.elapsed += 10 * 60_000L // paused for 10 min
        val (snapPaused, _) = sm.tick()
        assertEquals(FocusSessionState.PAUSED, snapPaused.state)
        assertEquals(20 * 60_000L, snapPaused.displayMillis)

        sm.resume()
        clock.elapsed += 20 * 60_000L // finish remaining 20 min
        val (snapDone, done2) = sm.tick()
        assertTrue(done2)
        assertEquals(0L, snapDone.displayMillis)
    }

    @Test
    fun countUp_tracksElapsedAcrossPauseAndResume() {
        val clock = FakeElapsedClock(0L)
        val sm = FocusTimerStateMachine(clock)
        val item = TodoItem(
            id = TodoId(2L),
            name = TodoName.create("阅读").getOrThrow(),
            timingMode = TimingMode.CountUp
        )

        sm.start(item)
        clock.elapsed += 120_000L
        sm.pause()
        clock.elapsed += 600_000L // paused 10 min should not count
        sm.resume()
        clock.elapsed += 60_000L
        val (snap, done) = sm.tick()
        assertFalse(done)
        assertEquals(180_000L, snap.displayMillis)
    }
}
