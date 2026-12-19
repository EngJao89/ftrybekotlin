package br.com.ftrybe.domain.security

/**
 * Sinais de risco observados no dispositivo/app.
 *
 * Nenhum sinal isolado é uma decisão: cada um tem um [weight] e a avaliação final é feita por
 * [DeviceIntegrityReport], somando os pesos. Ao adicionar um sinal novo, defina um peso coerente
 * com a confiabilidade da detecção (falsos positivos devem pesar pouco).
 */
enum class SecuritySignal(val category: Category, val weight: Int) {
    /** Binário `su` encontrado em caminhos conhecidos. */
    ROOT_SU_BINARY(Category.ROOT, weight = 2),

    /** App de gerenciamento de root (Magisk, SuperSU etc.) instalado. */
    ROOT_MANAGEMENT_APP(Category.ROOT, weight = 2),

    /** Build do sistema assinado com chaves de teste (ROM customizada). */
    ROOT_TEST_KEYS(Category.ROOT, weight = 1),

    /** Debugger conectado (ou aguardando conexão) ao processo. */
    DEBUGGER_ATTACHED(Category.DEBUG, weight = 2),

    /** O app está marcado como `debuggable` (esperado apenas em builds de debug). */
    APP_DEBUGGABLE(Category.DEBUG, weight = 2),

    /** Características de emulador. Peso baixo: emuladores são legítimos em desenvolvimento. */
    EMULATOR(Category.EMULATOR, weight = 1),

    /** Certificado de assinatura do APK diferente do esperado (app reempacotado/adulterado). */
    SIGNATURE_MISMATCH(Category.TAMPERING, weight = 4),
    ;

    enum class Category { ROOT, DEBUG, EMULATOR, TAMPERING }
}
