package br.com.ftrybe.data.security

import br.com.ftrybe.domain.security.SecuritySignal

/** Subconjunto de `android.os.Build` usado na detecção (permite testar sem Android). */
data class BuildInfo(
    val fingerprint: String,
    val model: String,
    val manufacturer: String,
    val brand: String,
    val device: String,
    val product: String,
    val hardware: String,
)

class EmulatorDetector(private val build: BuildInfo) : SignalDetector {

    override fun detect(): Set<SecuritySignal> =
        if (looksLikeEmulator()) setOf(SecuritySignal.EMULATOR) else emptySet()

    private fun looksLikeEmulator(): Boolean = with(build) {
        fingerprint.startsWith("generic") ||
            fingerprint.startsWith("unknown") ||
            fingerprint.contains("emulator", ignoreCase = true) ||
            model.contains("Emulator", ignoreCase = true) ||
            model.contains("Android SDK built for", ignoreCase = true) ||
            manufacturer.contains("Genymotion", ignoreCase = true) ||
            (brand.startsWith("generic") && device.startsWith("generic")) ||
            product.contains("sdk_gphone", ignoreCase = true) ||
            (product.contains("sdk", ignoreCase = true) && product.contains("x86", ignoreCase = true)) ||
            hardware.equals("goldfish", ignoreCase = true) ||
            hardware.equals("ranchu", ignoreCase = true)
    }
}
