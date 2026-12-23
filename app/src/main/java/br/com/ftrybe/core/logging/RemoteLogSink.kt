package br.com.ftrybe.core.logging

enum class LogLevel { INFO, WARN, ERROR }

/**
 * Destino remoto (crash reporting / logs estruturados) do [AppLogger].
 *
 * Contrato: o [AppLogger] já entrega `message` e `attributes` sanitizados por [LogSanitizer].
 * Implementações não devem lançar exceções nem bloquear a thread chamadora.
 */
interface RemoteLogSink {
    /** Registra um log estruturado (`tag` vira o atributo `logger`). */
    fun log(level: LogLevel, tag: String, message: String, attributes: Map<String, String>)

    /** Registra uma exceção tratada como evento (issue) com contexto adicional. */
    fun captureException(tag: String, message: String, throwable: Throwable, attributes: Map<String, String>)
}
