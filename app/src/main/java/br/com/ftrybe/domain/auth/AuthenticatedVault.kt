package br.com.ftrybe.domain.auth

/** Textos do diálogo de autenticação. Vêm da UI (strings.xml); o domain não conhece recursos Android. */
data class AuthPrompt(
    val title: String,
    val subtitle: String? = null,
    /** Rótulo do botão de cancelar, usado quando o diálogo não oferece PIN/padrão/senha como alternativa. */
    val cancelLabel: String,
)

/** Capacidade do aparelho para autenticar o usuário de forma criptograficamente vinculada à chave. */
enum class BiometricAvailability {
    AVAILABLE,

    /** Sem biometria cadastrada e (quando o PIN é aceito) sem bloqueio de tela seguro configurado. */
    NOT_ENROLLED,
    NO_HARDWARE,

    /** Sensor ocupado ou bloqueado temporariamente; tente de novo mais tarde. */
    TEMPORARILY_UNAVAILABLE,

    /** Aparelho ou versão do sistema sem suporte (ou que exige atualização de segurança). */
    UNSUPPORTED,
}

/** Resultado de uma operação que exige o usuário presente. Nunca contém dados do usuário além de [Success]. */
sealed interface VaultResult<out T> {
    data class Success<T>(val value: T) : VaultResult<T>

    /** O usuário fechou o diálogo ou tocou em cancelar. Não é erro: nada foi lido nem gravado. */
    data object Cancelled : VaultResult<Nothing>

    /** Tentativas demais: biometria bloqueada (temporária ou permanentemente) pelo sistema. */
    data object LockedOut : VaultResult<Nothing>

    data class Unavailable(val reason: BiometricAvailability) : VaultResult<Nothing>

    /**
     * A biometria cadastrada mudou (ou o bloqueio de tela foi removido) e o sistema invalidou a chave. Os
     * segredos protegidos foram descartados e precisam ser recriados (ex.: novo login).
     */
    data object KeyInvalidated : VaultResult<Nothing>

    /** Não há segredo guardado com esse nome (o diálogo nem chega a ser exibido). */
    data object NotFound : VaultResult<Nothing>

    data object Failed : VaultResult<Nothing>
}

/**
 * Cofre de segredos protegido por autenticação do usuário (FTR-41). A chave que cifra os segredos vive no
 * Android Keystore, não é exportável e só é liberada **a cada uso** depois que o usuário se autentica
 * (biometria forte; PIN/padrão/senha como alternativa no Android 11+).
 */
interface AuthenticatedVault {
    suspend fun availability(): BiometricAvailability

    /** Exige autenticação do usuário e não guarda nada. Use para confirmar operações sensíveis. */
    suspend fun confirm(prompt: AuthPrompt): VaultResult<Unit>

    /** Cifra [secret] sob [name], exigindo autenticação. Dica: [name] aceita apenas `A-Z a-z 0-9 . _ -`. */
    suspend fun put(name: String, secret: ByteArray, prompt: AuthPrompt): VaultResult<Unit>

    /** Decifra o segredo [name], exigindo autenticação. Quem recebe o array deve zerá-lo depois de usar. */
    suspend fun get(name: String, prompt: AuthPrompt): VaultResult<ByteArray>

    suspend fun contains(name: String): Boolean

    suspend fun remove(name: String)

    /** Descarta a chave e todos os segredos (ex.: logout). A próxima gravação cria uma chave nova. */
    suspend fun reset()
}
