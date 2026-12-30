package br.com.ftrybe.core.performance

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PerformanceMonitoringTest {

    private class RecordingTrace : PerformanceTrace {
        var stopped = 0
        val attributes = mutableMapOf<String, String>()
        override fun putAttribute(key: String, value: String) {
            attributes[key] = value
        }

        override fun stop() {
            stopped++
        }
    }

    private class RecordingTracer : PerformanceTracer {
        val traces = mutableListOf<Pair<String, RecordingTrace>>()
        override fun startTrace(name: String): PerformanceTrace {
            val trace = RecordingTrace()
            traces += name to trace
            return trace
        }

        override fun startHttpMetric(url: String, method: String): HttpMetric = NoOpPerformanceTracer.startHttpMetric(
            url,
            method,
        )
    }

    @Before
    fun setUp() {
        PerformanceMonitoring.reset()
        AppStartupMonitor.onFirstFrame()
    }

    @After
    fun tearDown() {
        AppStartupMonitor.onFirstFrame()
        PerformanceMonitoring.reset()
    }

    @Test
    fun `defaults to the no-op tracer`() {
        assertSame(NoOpPerformanceTracer, PerformanceMonitoring.tracer)
        NoOpPerformanceTracer.startTrace("startup").stop()
        NoOpPerformanceTracer.startHttpMetric("https://example.com", "GET").stop()
    }

    @Test
    fun `startup trace starts once and stops on first frame`() {
        val tracer = RecordingTracer()
        PerformanceMonitoring.install(tracer)

        AppStartupMonitor.start()
        AppStartupMonitor.start()
        assertEquals(listOf(PerformanceTraces.STARTUP), tracer.traces.map { it.first })

        AppStartupMonitor.onFirstFrame()
        assertEquals(1, tracer.traces.single().second.stopped)
        AppStartupMonitor.onFirstFrame()
        assertEquals(1, tracer.traces.single().second.stopped)
    }

    @Test
    fun `slo constants match the documented dashboard goals`() {
        assertEquals(2_000, PerformanceSlo.STARTUP_P90_MS)
        assertEquals(0.47, PerformanceSlo.ANR_RATE_MAX_PERCENT, 0.0)
        assertEquals(99.5, PerformanceSlo.CRASH_FREE_SESSIONS_MIN_PERCENT, 0.0)
        assertTrue(PerformanceSlo.CRASH_FREE_USERS_MIN_PERCENT >= 99.5)
    }
}
