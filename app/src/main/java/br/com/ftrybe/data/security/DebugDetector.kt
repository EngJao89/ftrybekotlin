package br.com.ftrybe.data.security

import br.com.ftrybe.domain.security.SecuritySignal

class DebugDetector(
    private val isDebuggerAttached: () -> Boolean,
    private val isAppDebuggable: () -> Boolean,
) : SignalDetector {

    override fun detect(): Set<SecuritySignal> = buildSet {
        if (isDebuggerAttached()) add(SecuritySignal.DEBUGGER_ATTACHED)
        if (isAppDebuggable()) add(SecuritySignal.APP_DEBUGGABLE)
    }
}
