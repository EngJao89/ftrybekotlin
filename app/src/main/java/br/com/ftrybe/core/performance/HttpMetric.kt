package br.com.ftrybe.core.performance

/** Métrica de uma requisição HTTP. [stop] é idempotente. */
interface HttpMetric {
    fun setHttpResponseCode(code: Int)

    fun setRequestPayloadSize(bytes: Long)

    fun setResponsePayloadSize(bytes: Long)

    fun stop()
}
