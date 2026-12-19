package br.com.ftrybe.data.security

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Debug
import br.com.ftrybe.domain.security.DeviceIntegrityChecker
import br.com.ftrybe.domain.security.DeviceIntegrityReport
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** Agrega os sinais de todos os [SignalDetector]s registrados. */
class AndroidDeviceIntegrityChecker(
    private val detectors: List<SignalDetector>,
    private val dispatcher: CoroutineDispatcher,
) : DeviceIntegrityChecker {

    override suspend fun check(): DeviceIntegrityReport = withContext(dispatcher) {
        DeviceIntegrityReport(detectors.flatMapTo(mutableSetOf()) { it.detect() })
    }

    companion object {
        /** Ponto único de registro dos detectores. Novos sinais devem ser adicionados aqui. */
        fun create(
            context: Context,
            expectedSigningSha256: String,
            dispatcher: CoroutineDispatcher,
        ): AndroidDeviceIntegrityChecker {
            val appContext = context.applicationContext
            return AndroidDeviceIntegrityChecker(
                detectors = listOf(
                    RootDetector(
                        fileExists = { File(it).exists() },
                        isPackageInstalled = { appContext.isPackageInstalled(it) },
                        buildTags = Build.TAGS,
                    ),
                    DebugDetector(
                        isDebuggerAttached = { Debug.isDebuggerConnected() || Debug.waitingForDebugger() },
                        isAppDebuggable = {
                            appContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
                        },
                    ),
                    EmulatorDetector(
                        BuildInfo(
                            fingerprint = Build.FINGERPRINT.orEmpty(),
                            model = Build.MODEL.orEmpty(),
                            manufacturer = Build.MANUFACTURER.orEmpty(),
                            brand = Build.BRAND.orEmpty(),
                            device = Build.DEVICE.orEmpty(),
                            product = Build.PRODUCT.orEmpty(),
                            hardware = Build.HARDWARE.orEmpty(),
                        ),
                    ),
                    SignatureDetector(
                        expectedSha256 = SignatureDetector.parseExpected(expectedSigningSha256),
                        currentSha256 = { appContext.signingCertificatesSha256() },
                    ),
                ),
                dispatcher = dispatcher,
            )
        }
    }
}

private fun Context.isPackageInstalled(packageName: String): Boolean =
    try {
        @Suppress("DEPRECATION")
        packageManager.getPackageInfo(packageName, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

/** SHA-256 (hex) dos certificados que assinam o APK instalado; vazio se não for possível ler. */
private fun Context.signingCertificatesSha256(): Set<String> = try {
    val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        packageManager
            .getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            .signingInfo
            ?.apkContentsSigners
    } else {
        @Suppress("DEPRECATION")
        packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNATURES).signatures
    }
    signatures.orEmpty().mapTo(mutableSetOf()) { signature ->
        MessageDigest.getInstance("SHA-256")
            .digest(signature.toByteArray())
            .joinToString(separator = "") { "%02X".format(it) }
    }
} catch (_: Exception) {
    emptySet()
}
