package br.com.ftrybe.core.performance

/**
 * Metas de qualidade (FTR-48). Os dashboards e alertas no Firebase, Sentry e Play Console
 * usam estes limiares; ver `docs/observability/PERFORMANCE.md`.
 */
object PerformanceSlo {
    /** Cold start P90 (`_app_start` / trace `startup`), em milissegundos. */
    const val STARTUP_P90_MS = 2_000

    /** Taxa máxima de ANR percebido pelo usuário (limiar de mau comportamento do Play). */
    const val ANR_RATE_MAX_PERCENT = 0.47

    /** Mínimo de sessões sem crash. */
    const val CRASH_FREE_SESSIONS_MIN_PERCENT = 99.5

    /** Mínimo de usuários sem crash. */
    const val CRASH_FREE_USERS_MIN_PERCENT = 99.5
}
