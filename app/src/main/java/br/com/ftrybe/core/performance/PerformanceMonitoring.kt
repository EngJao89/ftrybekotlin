package br.com.ftrybe.core.performance

/**
 * Ponto único de tracing do app. [install] é chamado em `FTrybeApplication`; o restante do código
 * usa [tracer] sem conhecer o SDK.
 */
object PerformanceMonitoring {
    @Volatile
    private var current: PerformanceTracer = NoOpPerformanceTracer

    val tracer: PerformanceTracer
        get() = current

    fun install(tracer: PerformanceTracer) {
        current = tracer
    }

    fun reset() {
        current = NoOpPerformanceTracer
    }
}
