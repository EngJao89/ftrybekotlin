package br.com.ftrybe.core.performance

/** Handle de um trace customizado. [stop] é idempotente. */
interface PerformanceTrace {
    fun putAttribute(key: String, value: String)

    fun stop()
}
