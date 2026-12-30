package br.com.ftrybe.core.logging

import android.content.Context
import io.sentry.SentryOptions
import io.sentry.android.core.SentryAndroid

/**
 * Inicializa o Sentry (crash reporting + logs estruturados, FTR-47) e liga-o ao [AppLogger].
 *
 * Privacidade: `sendDefaultPii` permanece `false` (padrão; não ative), sem usuário, sem screenshot/hierarquia de views/Session Replay (o app
 * tem telas protegidas com `FLAG_SECURE`) e com todo texto sanitizado por [LogSanitizer] em
 * `beforeSend`, `beforeBreadcrumb` e `logs.beforeSend`.
 *
 * Sem DSN (`SENTRY_DSN` / `-Pftrybe.sentry.dsn`) o reporter fica desativado e o app funciona normalmente.
 * A inicialização automática do SDK está desligada no manifesto (`io.sentry.auto-init`).
 * `environment` é `debug` em builds debuggable e `production` no release, para separar eventos de teste.
 */
object SentryCrashReporter {

    private const val RELEASE_TRACES_SAMPLE_RATE = 0.1
    private const val DEBUG_TRACES_SAMPLE_RATE = 1.0

    /** @return `true` se o Sentry foi inicializado (DSN presente). */
    fun init(
        context: Context,
        dsn: String,
        applicationId: String,
        versionName: String,
        versionCode: Int,
        isDebuggable: Boolean,
    ): Boolean {
        if (dsn.isBlank()) return false

        SentryAndroid.init(context) { options ->
            options.dsn = dsn
            options.environment = if (isDebuggable) "debug" else "production"
            options.release = "$applicationId@$versionName+$versionCode"
            options.dataCollection.userInfo = false
            options.isAttachScreenshot = false
            options.isAttachViewHierarchy = false
            options.isEnableUserInteractionBreadcrumbs = false
            options.tracesSampleRate = if (isDebuggable) DEBUG_TRACES_SAMPLE_RATE else RELEASE_TRACES_SAMPLE_RATE
            options.logs.isEnabled = true

            options.setBeforeSend { event, _ -> SentryEventScrubber.scrub(event) }
            options.setBeforeBreadcrumb { breadcrumb, _ -> SentryEventScrubber.scrub(breadcrumb) }
            options.logs.beforeSend = SentryOptions.Logs.BeforeSendLogCallback { log ->
                SentryEventScrubber.scrub(log)
            }
        }
        AppLogger.installRemote(SentryLogSink())
        return true
    }
}
