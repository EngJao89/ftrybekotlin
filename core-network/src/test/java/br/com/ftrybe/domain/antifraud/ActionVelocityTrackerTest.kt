package br.com.ftrybe.domain.antifraud

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ActionVelocityTrackerTest {

    private val tracker = ActionVelocityTracker(windowMillis = 10_000, maxEvents = 5)

    @Test
    fun `first action counts itself and has no previous action`() {
        val velocity = tracker.record(nowMillis = 1_000)

        assertEquals(1, velocity.actionsInWindow)
        assertEquals(10, velocity.windowSeconds)
        assertNull(velocity.millisSincePreviousAction)
    }

    @Test
    fun `counts actions inside the window and measures time since the previous one`() {
        tracker.record(1_000)
        tracker.record(1_500)
        val velocity = tracker.record(4_500)

        assertEquals(3, velocity.actionsInWindow)
        assertEquals(3_000L, velocity.millisSincePreviousAction)
    }

    @Test
    fun `actions older than the window are forgotten but the previous one is still reported`() {
        tracker.record(1_000)
        tracker.record(2_000)
        val velocity = tracker.record(20_000)

        assertEquals(1, velocity.actionsInWindow)
        assertEquals(18_000L, velocity.millisSincePreviousAction)
    }

    @Test
    fun `keeps at most maxEvents timestamps`() {
        repeat(8) { tracker.record(1_000L + it) }

        assertEquals(5, tracker.snapshot(1_010).actionsInWindow)
    }

    @Test
    fun `snapshot does not record a new action`() {
        tracker.record(1_000)

        assertEquals(1, tracker.snapshot(2_000).actionsInWindow)
        assertEquals(1, tracker.snapshot(2_000).actionsInWindow)
        assertEquals(0, tracker.snapshot(50_000).actionsInWindow)
    }

    @Test
    fun `a clock that goes backwards never yields a negative interval`() {
        tracker.record(5_000)

        assertEquals(0L, tracker.record(4_000).millisSincePreviousAction)
    }
}
