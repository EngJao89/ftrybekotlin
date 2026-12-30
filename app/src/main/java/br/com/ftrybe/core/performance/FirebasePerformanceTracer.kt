package br.com.ftrybe.core.performance

import br.com.ftrybe.core.logging.LogSanitizer
import com.google.firebase.perf.FirebasePerformance
import com.google.firebase.perf.metrics.HttpMetric as FirebaseHttpMetric
import com.google.firebase.perf.metrics.Trace

/** Implementação de [PerformanceTracer] sobre o Firebase Performance. Isolada neste pacote. */
internal class FirebasePerformanceTracer(
    private val performance: FirebasePerformance = FirebasePerformance.getInstance(),
) : PerformanceTracer {

    override fun startTrace(name: String): PerformanceTrace {
        val trace = performance.newTrace(name)
        trace.start()
        return FirebaseTraceHandle(trace)
    }

    override fun startHttpMetric(url: String, method: String): HttpMetric {
        val sanitized = NetworkUrlSanitizer.sanitize(url) ?: return NoOpPerformanceTracer.startHttpMetric(url, method)
        val metric = performance.newHttpMetric(sanitized, method)
        metric.start()
        return FirebaseHttpMetricHandle(metric)
    }

    private class FirebaseTraceHandle(private val trace: Trace) : PerformanceTrace {
        @Volatile
        private var stopped = false

        override fun putAttribute(key: String, value: String) {
            if (stopped) return
            trace.putAttribute(key, LogSanitizer.sanitizeAttribute(key, value))
        }

        override fun stop() {
            if (stopped) return
            stopped = true
            trace.stop()
        }
    }

    private class FirebaseHttpMetricHandle(private val metric: FirebaseHttpMetric) : HttpMetric {
        @Volatile
        private var stopped = false

        override fun setHttpResponseCode(code: Int) {
            if (!stopped) metric.setHttpResponseCode(code)
        }

        override fun setRequestPayloadSize(bytes: Long) {
            if (!stopped) metric.setRequestPayloadSize(bytes)
        }

        override fun setResponsePayloadSize(bytes: Long) {
            if (!stopped) metric.setResponsePayloadSize(bytes)
        }

        override fun stop() {
            if (stopped) return
            stopped = true
            metric.stop()
        }
    }
}
