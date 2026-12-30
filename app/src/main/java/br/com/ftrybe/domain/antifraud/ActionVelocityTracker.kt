package br.com.ftrybe.domain.antifraud

/**
 * Registra, em memória, o instante das ações sensíveis e calcula o [ActionVelocity]. Nada é persistido:
 * o ritmo é uma característica da sessão atual do app.
 *
 * Thread-safe (as requisições sensíveis chegam de threads do OkHttp). Guarda no máximo [maxEvents]
 * instantes, descartando os que saíram da janela.
 */
class ActionVelocityTracker(
    private val windowMillis: Long = DEFAULT_WINDOW_MILLIS,
    private val maxEvents: Int = DEFAULT_MAX_EVENTS,
) {
    private val timestamps = ArrayDeque<Long>()
    private var lastAction: Long? = null

    /** Registra uma ação em [nowMillis] e devolve a velocidade incluindo-a. */
    @Synchronized
    fun record(nowMillis: Long): ActionVelocity {
        val previous = lastAction
        timestamps.addLast(nowMillis)
        while (timestamps.size > maxEvents) timestamps.removeFirst()
        lastAction = nowMillis
        return snapshot(nowMillis, previous)
    }

    /** Velocidade atual, sem registrar uma nova ação. */
    @Synchronized
    fun snapshot(nowMillis: Long): ActionVelocity = snapshot(nowMillis, lastAction)

    private fun snapshot(nowMillis: Long, previous: Long?): ActionVelocity {
        while (timestamps.isNotEmpty() && nowMillis - timestamps.first() > windowMillis) timestamps.removeFirst()
        return ActionVelocity(
            actionsInWindow = timestamps.size,
            windowSeconds = (windowMillis / MILLIS_PER_SECOND).toInt(),
            millisSincePreviousAction = previous?.let { (nowMillis - it).coerceAtLeast(0) },
        )
    }

    companion object {
        const val DEFAULT_WINDOW_MILLIS = 60_000L
        const val DEFAULT_MAX_EVENTS = 100
        private const val MILLIS_PER_SECOND = 1_000L
    }
}
