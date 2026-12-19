package br.com.ftrybe.core.logging

import android.util.Log

/**
 * Único ponto autorizado a usar `android.util.Log` (garantido por `SecurityHardeningRulesTest`).
 *
 * Em release os logs ficam desativados por duas camadas independentes:
 * 1. em runtime, [enabled] só é `true` em builds debuggable;
 * 2. no R8, `rules.keep` remove as chamadas a `Log.*` do bytecode.
 *
 * Nunca registre dados pessoais, tokens ou credenciais, nem mesmo em debug.
 */
object AppLogger {

    @Volatile
    var enabled: Boolean = false
        private set

    fun init(isDebuggable: Boolean) {
        enabled = isDebuggable
    }

    fun d(tag: String, message: String) {
        if (enabled) Log.d(tag, message)
    }

    fun i(tag: String, message: String) {
        if (enabled) Log.i(tag, message)
    }

    fun w(tag: String, message: String, throwable: Throwable? = null) {
        if (enabled) Log.w(tag, message, throwable)
    }

    fun e(tag: String, message: String, throwable: Throwable? = null) {
        if (enabled) Log.e(tag, message, throwable)
    }
}
