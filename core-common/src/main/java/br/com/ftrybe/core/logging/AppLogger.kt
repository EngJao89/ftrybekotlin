package br.com.ftrybe.core.logging

import android.util.Log

/**
 * Ponto único de logging do app (garantido por `SecurityHardeningRulesTest`): único autorizado a usar
 * `android.util.Log` e único que alimenta o destino remoto ([RemoteLogSink], hoje o Sentry).
 *
 * Em release os logs locais ficam desativados por duas camadas independentes:
 * 1. em runtime, [enabled] só é `true` em builds debuggable;
 * 2. no R8, `rules.keep` remove as chamadas a `Log.*` do bytecode.
 *
 * Logs estruturados (FTR-47): além da mensagem, aceite `attributes` (chave/valor) com o contexto do
 * evento, por exemplo `mapOf("feature" to "profile", "state" to "loading")`. Eles são pesquisáveis no
 * Sentry. Níveis `i`/`w`/`e` são enviados ao destino remoto, `d` nunca; `e` com `throwable` também
 * vira um evento (issue). Tudo que sai do aparelho passa por [LogSanitizer], mas isso não é licença
 * para registrar dados pessoais, tokens ou credenciais: nunca os registre, nem mesmo em debug.
 */
object AppLogger {

    @Volatile
    var enabled: Boolean = false
        private set

    @Volatile
    private var remote: RemoteLogSink? = null

    fun init(isDebuggable: Boolean) {
        enabled = isDebuggable
    }

    /** Define (ou remove, com `null`) o destino remoto. Chamado uma vez em `FTrybeApplication`. */
    fun installRemote(sink: RemoteLogSink?) {
        remote = sink
    }

    fun d(tag: String, message: String) {
        if (enabled) Log.d(tag, message)
    }

    fun i(tag: String, message: String, attributes: Map<String, String> = emptyMap()) {
        if (enabled) Log.i(tag, message)
        forward(LogLevel.INFO, tag, message, attributes)
    }

    fun w(
        tag: String,
        message: String,
        throwable: Throwable? = null,
        attributes: Map<String, String> = emptyMap(),
    ) {
        if (enabled) Log.w(tag, message, throwable)
        forward(LogLevel.WARN, tag, message, attributes)
    }

    fun e(
        tag: String,
        message: String,
        throwable: Throwable? = null,
        attributes: Map<String, String> = emptyMap(),
    ) {
        if (enabled) Log.e(tag, message, throwable)
        forward(LogLevel.ERROR, tag, message, attributes, throwable)
    }

    private fun forward(
        level: LogLevel,
        tag: String,
        message: String,
        attributes: Map<String, String>,
        throwable: Throwable? = null,
    ) {
        val sink = remote ?: return
        // O destino remoto nunca pode derrubar o app nem alterar o fluxo de quem registrou o log.
        runCatching {
            val safeMessage = LogSanitizer.sanitize(message)
            val safeAttributes = LogSanitizer.sanitizeAttributes(attributes)
            sink.log(level, tag, safeMessage, safeAttributes)
            if (throwable != null) sink.captureException(tag, safeMessage, throwable, safeAttributes)
        }
    }
}
