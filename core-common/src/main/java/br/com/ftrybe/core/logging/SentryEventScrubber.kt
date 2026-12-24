package br.com.ftrybe.core.logging

import io.sentry.Breadcrumb
import io.sentry.SentryEvent
import io.sentry.SentryLogEvent
import io.sentry.SentryLogEventAttributeValue

/**
 * Aplica o [LogSanitizer] a tudo que o SDK do Sentry pode enviar (eventos, breadcrumbs e logs),
 * inclusive textos que não passaram pelo [AppLogger], como mensagens de exceção de bibliotecas.
 */
internal object SentryEventScrubber {

    fun scrub(event: SentryEvent): SentryEvent {
        event.message?.let { message ->
            message.message?.let { message.message = LogSanitizer.sanitize(it) }
            message.formatted?.let { message.formatted = LogSanitizer.sanitize(it) }
        }
        event.exceptions?.forEach { exception ->
            exception.value?.let { exception.value = LogSanitizer.sanitize(it) }
        }
        event.breadcrumbs?.forEach { scrub(it) }
        event.tags = event.tags?.mapValues { (key, value) -> LogSanitizer.sanitizeAttribute(key, value) }
        event.extras = event.extras?.mapValues { (key, value) ->
            if (value is String) LogSanitizer.sanitizeAttribute(key, value) else value
        }
        // Defesa em profundidade: nunca enviar identificação do usuário nem dados de requisição.
        event.user = null
        event.request = null
        return event
    }

    fun scrub(breadcrumb: Breadcrumb): Breadcrumb {
        breadcrumb.message?.let { breadcrumb.message = LogSanitizer.sanitize(it) }
        breadcrumb.data.entries.toList().forEach { (key, value) ->
            if (value is String) breadcrumb.setData(key, LogSanitizer.sanitizeAttribute(key, value))
        }
        return breadcrumb
    }

    fun scrub(log: SentryLogEvent): SentryLogEvent {
        log.body?.let { log.body = LogSanitizer.sanitize(it) }
        log.attributes?.forEach { (key, attribute) ->
            val value = attribute.value
            if (value is String) {
                log.setAttribute(
                    key,
                    SentryLogEventAttributeValue(attribute.type, LogSanitizer.sanitizeAttribute(key, value)),
                )
            }
        }
        return log
    }
}
