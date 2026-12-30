package br.com.ftrybe.core.performance

/**
 * Trace customizado de startup: começa em `FTrybeApplication.onCreate` e termina no primeiro frame
 * da `MainActivity`. O SDK também registra o trace automático `_app_start`.
 */
object AppStartupMonitor {
    @Volatile
    private var trace: PerformanceTrace? = null

    fun start() {
        if (trace != null) return
        trace = PerformanceMonitoring.tracer.startTrace(PerformanceTraces.STARTUP)
    }

    fun onFirstFrame() {
        trace?.stop()
        trace = null
    }
}
