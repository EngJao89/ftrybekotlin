package br.com.ftrybe.testing

import br.com.ftrybe.domain.security.DeviceIntegrityChecker
import br.com.ftrybe.domain.security.DeviceIntegrityReport

/** Devolve [report] ou, se [error] estiver definido, lança-o (simula falha na detecção). Conta as chamadas. */
class FakeDeviceIntegrityChecker(
    var report: DeviceIntegrityReport = DeviceIntegrityReport.Clean,
    var error: Exception? = null,
) : DeviceIntegrityChecker {
    var calls = 0
        private set

    override suspend fun check(): DeviceIntegrityReport {
        calls++
        return error?.let { throw it } ?: report
    }
}
