package br.com.ftrybe.data.network

import br.com.ftrybe.core.performance.HttpMetric
import br.com.ftrybe.core.performance.PerformanceMonitoring
import java.io.IOException
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Instrumenta as chamadas do [okhttp3.OkHttpClient] do app (FTR-48). A URL é sanitizada no tracer
 * (sem query/fragmento). Falhas de tracing nunca alteram a resposta.
 */
class PerformanceHttpInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val metric = startMetric(request.url.toString(), request.method)
        ignoreTracingFailure {
            request.body?.contentLength()?.takeIf { it >= 0 }?.let { metric?.setRequestPayloadSize(it) }
        }
        return try {
            val response = chain.proceed(request)
            ignoreTracingFailure {
                metric?.setHttpResponseCode(response.code)
                response.body.contentLength().takeIf { it >= 0 }?.let { metric?.setResponsePayloadSize(it) }
                metric?.stop()
            }
            response
        } catch (error: IOException) {
            ignoreTracingFailure { metric?.stop() }
            throw error
        }
    }

    private fun startMetric(url: String, method: String): HttpMetric? = try {
        PerformanceMonitoring.tracer.startHttpMetric(url, method)
    } catch (_: Exception) {
        null
    }

    private inline fun ignoreTracingFailure(block: () -> Unit) {
        try {
            block()
        } catch (_: Exception) {
            // Tracing nunca pode derrubar a chamada HTTP.
        }
    }
}
