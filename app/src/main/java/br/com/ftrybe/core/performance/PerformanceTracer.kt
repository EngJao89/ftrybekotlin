package br.com.ftrybe.core.performance

/**
 * Fachada de tracing/métricas (FTR-48). O restante do app não importa o SDK do Firebase.
 * Sem configuração, [PerformanceMonitoring] usa [NoOpPerformanceTracer].
 */
interface PerformanceTracer {
    fun startTrace(name: String): PerformanceTrace

    fun startHttpMetric(url: String, method: String): HttpMetric
}
