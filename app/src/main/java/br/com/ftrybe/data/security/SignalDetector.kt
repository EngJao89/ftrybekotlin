package br.com.ftrybe.data.security

import br.com.ftrybe.domain.security.SecuritySignal

/**
 * Detecta um grupo de sinais de risco. Cada detector é puro em relação ao Android: recebe suas
 * dependências por construtor, o que permite testá-lo em JVM. Novos detectores devem ser
 * registrados em `AndroidDeviceIntegrityChecker.create`.
 */
fun interface SignalDetector {
    fun detect(): Set<SecuritySignal>
}
