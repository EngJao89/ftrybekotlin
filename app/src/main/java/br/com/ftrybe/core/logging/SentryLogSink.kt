package br.com.ftrybe.core.logging

import io.sentry.Breadcrumb
import io.sentry.Sentry
import io.sentry.SentryAttributes
import io.sentry.SentryLevel
import io.sentry.SentryLogLevel
import io.sentry.logger.SentryLogParameters

/** Implementação de [RemoteLogSink] sobre o Sentry: logs estruturados, breadcrumbs e eventos. */
internal class SentryLogSink : RemoteLogSink {

    override fun log(level: LogLevel, tag: String, message: String, attributes: Map<String, String>) {
        val logAttributes = HashMap<String, Any>(attributes).apply { put(ATTR_LOGGER, tag) }
        val parameters = SentryLogParameters.create(SentryAttributes.fromMap(logAttributes)).apply {
            // `message` já é o texto final: evita que `%` seja interpretado como formato.
            isMessageAlreadyFormatted = true
        }
        Sentry.logger().log(level.toSentryLogLevel(), parameters, message)

        // Rastro (breadcrumb) para explicar o que aconteceu antes de um crash.
        val breadcrumb = Breadcrumb().apply {
            this.category = tag
            this.message = message
            this.level = level.toSentryLevel()
            attributes.forEach { (key, value) -> setData(key, value) }
        }
        Sentry.addBreadcrumb(breadcrumb)
    }

    override fun captureException(
        tag: String,
        message: String,
        throwable: Throwable,
        attributes: Map<String, String>,
    ) {
        Sentry.captureException(throwable) { scope ->
            scope.setTag(ATTR_LOGGER, tag)
            scope.setExtra(EXTRA_LOG_MESSAGE, message)
            attributes.forEach { (key, value) -> scope.setExtra(key, value) }
        }
    }

    private fun LogLevel.toSentryLogLevel() = when (this) {
        LogLevel.INFO -> SentryLogLevel.INFO
        LogLevel.WARN -> SentryLogLevel.WARN
        LogLevel.ERROR -> SentryLogLevel.ERROR
    }

    private fun LogLevel.toSentryLevel() = when (this) {
        LogLevel.INFO -> SentryLevel.INFO
        LogLevel.WARN -> SentryLevel.WARNING
        LogLevel.ERROR -> SentryLevel.ERROR
    }

    private companion object {
        const val ATTR_LOGGER = "logger"
        const val EXTRA_LOG_MESSAGE = "log_message"
    }
}
