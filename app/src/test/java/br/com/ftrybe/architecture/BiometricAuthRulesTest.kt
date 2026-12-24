package br.com.ftrybe.architecture

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guardrails do Keystore com autenticação biométrica (FTR-41; MASVS-AUTH-2/3, MASVS-STORAGE-1). Veja a seção
 * "Keystore e autenticação biométrica" do README antes de alterar estas regras.
 */
class BiometricAuthRulesTest {

    private val sourceRoot = File("src/main/java/br/com/ftrybe")
    private val biometricDir = File(sourceRoot, "data/security/biometric")

    private fun codeOf(file: File) = file.readLines()
        .map { it.trim() }
        .filterNot { it.startsWith("//") || it.startsWith("*") || it.startsWith("/*") }
        .joinToString("\n")

    private fun codeOf(path: String) = codeOf(File(sourceRoot, path))

    private fun kotlinSources() = sourceRoot.walkTopDown().filter { it.extension == "kt" }.toList()

    @Test
    fun `the key requires user authentication on every use and is not exportable`() {
        val keys = codeOf("data/security/biometric/KeystoreAuthKeyStore.kt")
        assertTrue("A chave deve ficar no AndroidKeyStore", keys.contains("\"AndroidKeyStore\""))
        assertTrue("AES/GCM", keys.contains("AES/GCM/NoPadding") && keys.contains("BLOCK_MODE_GCM"))
        assertTrue("A chave deve exigir autenticação do usuário", keys.contains("setUserAuthenticationRequired(true)"))
        assertFalse(
            "Proibido desligar a exigência de autenticação",
            keys.contains("setUserAuthenticationRequired(false)"),
        )
        assertTrue(
            "Nova biometria deve invalidar a chave",
            keys.contains("setInvalidatedByBiometricEnrollment(true)"),
        )
        assertTrue(
            "Autenticação por uso (validade 0), não por janela de tempo",
            Regex("""setUserAuthenticationParameters\(\s*0,""").containsMatchIn(keys),
        )
        assertTrue("StrongBox quando disponível", keys.contains("setIsStrongBoxBacked(true)"))
        assertFalse("O material da chave nunca pode ser lido do Keystore", keys.contains(".encoded"))
    }

    @Test
    fun `only strong biometrics or the device credential unlock the key`() {
        val keys = codeOf("data/security/biometric/KeystoreAuthKeyStore.kt")
        val prompt = codeOf("data/security/biometric/BiometricPromptAuthenticator.kt")
        assertTrue(keys.contains("AUTH_BIOMETRIC_STRONG"))
        assertTrue(prompt.contains("BIOMETRIC_STRONG"))
        assertFalse("Biometria fraca não é aceita para proteger chaves", keys.contains("BIOMETRIC_WEAK"))
        assertFalse("Biometria fraca não é aceita para proteger chaves", prompt.contains("BIOMETRIC_WEAK"))
    }

    @Test
    fun `the prompt is always bound to a crypto object`() {
        val prompt = codeOf("data/security/biometric/BiometricPromptAuthenticator.kt")
        val calls = Regex("""\.authenticate\(([^\n]*)""").findAll(prompt).map { it.groupValues[1] }.toList()
        assertTrue("O BiometricPrompt deve ser usado", calls.isNotEmpty())
        calls.forEach {
            assertTrue("authenticate() sem CryptoObject não vincula a biometria à chave: $it", "CryptoObject" in it)
        }
    }

    @Test
    fun `biometric prompt and crypto stay inside the biometric package`() {
        val violations = kotlinSources()
            .filterNot { it.startsWith(biometricDir) }
            .filter { codeOf(it).contains("androidx.biometric") }
            .map { it.name }
        assertTrue("androidx.biometric só pode ser usado em data/security/biometric: $violations", violations.isEmpty())
    }

    @Test
    fun `the domain contract does not leak crypto or platform types`() {
        val violations = File(sourceRoot, "domain/auth").walkTopDown()
            .filter { it.extension == "kt" }
            .filter {
                Regex("""import (javax\.crypto|java\.security|android|androidx)\.""").containsMatchIn(codeOf(it))
            }
            .map { it.name }
            .toList()
        assertTrue("domain/auth deve ser Kotlin puro: $violations", violations.isEmpty())
    }

    @Test
    fun `secrets are never logged by the vault`() {
        val vault = codeOf("data/security/biometric/KeystoreAuthenticatedVault.kt")
        Regex("""AppLogger\.\w\(([^\n]*)""").findAll(vault).forEach {
            assertFalse(
                "O cofre não pode registrar segredos nem nomes de segredos: ${it.value}",
                Regex("""\$\{?(secret|name|plain|iv)\b""").containsMatchIn(it.groupValues[1]),
            )
        }
    }

    @Test
    fun `device credential fallback is declared consistently`() {
        val prompt = codeOf("data/security/biometric/BiometricPromptAuthenticator.kt")
        assertTrue(
            "Sem credencial do aparelho o diálogo precisa de botão de cancelar",
            prompt.contains("setNegativeButtonText") && prompt.contains("allowsDeviceCredential"),
        )
        assertTrue(prompt.contains("DEVICE_CREDENTIAL"))
    }
}
