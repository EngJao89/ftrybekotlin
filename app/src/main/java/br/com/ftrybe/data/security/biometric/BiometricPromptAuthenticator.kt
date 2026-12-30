package br.com.ftrybe.data.security.biometric

import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import br.com.ftrybe.domain.auth.AuthPrompt
import br.com.ftrybe.domain.auth.BiometricAvailability
import javax.crypto.Cipher
import kotlin.coroutines.resume
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/** Autenticadores aceitos pela chave e pelo diálogo. Mantenha alinhado a [KeystoreAuthKeyStore]. */
internal object BiometricConfig {
    /**
     * Android 11+: biometria forte **ou** PIN/padrão/senha (fallback). Antes disso o sistema não aceita
     * credencial do aparelho junto de um `CryptoObject`, então só biometria forte.
     */
    val allowedAuthenticators: Int
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        } else {
            BiometricManager.Authenticators.BIOMETRIC_STRONG
        }

    val allowsDeviceCredential: Boolean
        get() = allowedAuthenticators and BiometricManager.Authenticators.DEVICE_CREDENTIAL != 0
}

/** O aparelho consegue autenticar o usuário com os autenticadores de [BiometricConfig]? */
fun interface BiometricAvailabilityChecker {
    fun check(): BiometricAvailability
}

class AndroidBiometricAvailabilityChecker(context: Context) : BiometricAvailabilityChecker {
    private val appContext = context.applicationContext

    override fun check(): BiometricAvailability =
        when (BiometricManager.from(appContext).canAuthenticate(BiometricConfig.allowedAuthenticators)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.AVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NOT_ENROLLED
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> BiometricAvailability.NO_HARDWARE
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> BiometricAvailability.TEMPORARILY_UNAVAILABLE
            else -> BiometricAvailability.UNSUPPORTED
        }
}

/**
 * [CipherAuthenticator] com o `BiometricPrompt` do AndroidX: o `Cipher` entra num `CryptoObject` e só sai
 * autorizado se o usuário passar na biometria (ou PIN, quando permitido). O diálogo é exibido sobre a
 * Activity visível ([CurrentActivityProvider]); sem Activity visível o resultado é [CipherAuthResult.Failed].
 */
class BiometricPromptAuthenticator(
    private val activities: CurrentActivityProvider,
    private val mainDispatcher: CoroutineDispatcher,
) : CipherAuthenticator {

    override suspend fun authenticate(cipher: Cipher, prompt: AuthPrompt): CipherAuthResult =
        withContext(mainDispatcher) {
            val activity = activities.current() ?: return@withContext CipherAuthResult.Failed
            suspendCancellableCoroutine<CipherAuthResult> { continuation ->
                val callback = object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        val authorized = result.cryptoObject?.cipher
                        continuation.resume(
                            if (authorized != null) CipherAuthResult.Success(authorized) else CipherAuthResult.Failed,
                        )
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        continuation.resume(errorCode.toResult())
                    }

                    // `onAuthenticationFailed` (digital não reconhecida) não encerra o diálogo: o usuário tenta de novo.
                }
                val biometricPrompt = BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), callback)
                continuation.invokeOnCancellation { biometricPrompt.cancelAuthentication() }
                biometricPrompt.authenticate(prompt.toPromptInfo(), BiometricPrompt.CryptoObject(cipher))
            }
        }

    private fun AuthPrompt.toPromptInfo(): BiometricPrompt.PromptInfo = BiometricPrompt.PromptInfo.Builder()
        .setTitle(title)
        .apply { subtitle?.let(::setSubtitle) }
        .setAllowedAuthenticators(BiometricConfig.allowedAuthenticators)
        // O botão de cancelar só existe quando não há credencial do aparelho como alternativa.
        .apply { if (!BiometricConfig.allowsDeviceCredential) setNegativeButtonText(cancelLabel) }
        .build()

    private fun Int.toResult(): CipherAuthResult = when (this) {
        BiometricPrompt.ERROR_USER_CANCELED,
        BiometricPrompt.ERROR_NEGATIVE_BUTTON,
        BiometricPrompt.ERROR_CANCELED,
        -> CipherAuthResult.Cancelled

        BiometricPrompt.ERROR_LOCKOUT,
        BiometricPrompt.ERROR_LOCKOUT_PERMANENT,
        -> CipherAuthResult.LockedOut

        BiometricPrompt.ERROR_NO_BIOMETRICS,
        BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL,
        -> CipherAuthResult.Unavailable(BiometricAvailability.NOT_ENROLLED)

        BiometricPrompt.ERROR_HW_NOT_PRESENT -> CipherAuthResult.Unavailable(BiometricAvailability.NO_HARDWARE)

        BiometricPrompt.ERROR_HW_UNAVAILABLE,
        BiometricPrompt.ERROR_UNABLE_TO_PROCESS,
        BiometricPrompt.ERROR_TIMEOUT,
        -> CipherAuthResult.Unavailable(BiometricAvailability.TEMPORARILY_UNAVAILABLE)

        else -> CipherAuthResult.Failed
    }
}
