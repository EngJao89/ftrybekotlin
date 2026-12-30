package br.com.ftrybe.core.performance

/** Tracer inerte usado quando o Firebase Performance não está configurado. */
object NoOpPerformanceTracer : PerformanceTracer {
    override fun startTrace(name: String): PerformanceTrace = NoOpTrace

    override fun startHttpMetric(url: String, method: String): HttpMetric = NoOpHttpMetric

    private object NoOpTrace : PerformanceTrace {
        override fun putAttribute(key: String, value: String) = Unit

        override fun stop() = Unit
    }

    private object NoOpHttpMetric : HttpMetric {
        override fun setHttpResponseCode(code: Int) = Unit

        override fun setRequestPayloadSize(bytes: Long) = Unit

        override fun setResponsePayloadSize(bytes: Long) = Unit

        override fun stop() = Unit
    }
}
