package br.com.ftrybe.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import br.com.ftrybe.core.performance.PerformanceMonitoring

/**
 * Mede o tempo até a tela sair de loading (sucesso, vazio ou erro). O trace para ao ficar pronto
 * ou ao sair da composição, o que ocorrer primeiro.
 */
@Composable
fun TraceScreenLoad(traceName: String, ready: Boolean) {
    val trace = remember(traceName) { PerformanceMonitoring.tracer.startTrace(traceName) }
    LaunchedEffect(ready, trace) {
        if (ready) trace.stop()
    }
    DisposableEffect(traceName) {
        onDispose { trace.stop() }
    }
}
