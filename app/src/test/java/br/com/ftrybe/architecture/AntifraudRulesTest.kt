package br.com.ftrybe.architecture

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guardrails do antifraude (FTR-46): os sinais são assinados, minimizados (LGPD) e a decisão fica no
 * servidor. Veja a seção "Antifraude" do README antes de alterar estas regras.
 */
class AntifraudRulesTest {

    /** Manifestos de todos os módulos: as permissões do antifraude vivem no `core-network` e são mescladas no app. */
    private val manifest get() = ProjectSources.moduleDirs
        .map { File(it, "src/main/AndroidManifest.xml") }
        .filter { it.isFile }
        .joinToString("\n") { it.readText() }
        .replace(Regex("""<!--.*?-->""", RegexOption.DOT_MATCHES_ALL), "")

    private fun source(path: String) = ProjectSources.file(path).readText()

    private fun codeOf(path: String) = ProjectSources.file(path).readLines()
        .map { it.trim() }
        .filterNot { it.startsWith("//") || it.startsWith("*") || it.startsWith("/*") }
        .joinToString("\n")

    private fun kotlinSources() = ProjectSources.kotlinSources()

    @Test
    fun `http client always carries the antifraud interceptor`() {
        val modules = source("core/network/di/CoreNetworkModule.kt")
        assertTrue(
            "O OkHttpClient do app deve registrar o AntifraudInterceptor",
            Regex("""SecureHttpClientFactory\.create\s*\{[^}]*AntifraudInterceptor""").containsMatchIn(modules),
        )
    }

    @Test
    fun `signals are always signed before being sent`() {
        val interceptor = codeOf("data/antifraud/AntifraudInterceptor.kt")
        assertTrue(interceptor.contains("envelopes.create("))
        listOf("SIGNALS", "SIGNATURE", "KEY_ID").forEach {
            assertTrue("O interceptor deve tratar o cabeçalho $it", interceptor.contains("AntifraudHeaders.$it"))
        }
        val signer = codeOf("data/antifraud/PayloadSigner.kt")
        assertTrue(
            "Assinatura ECDSA com chave no Keystore",
            signer.contains("SHA256withECDSA") && signer.contains("AndroidKeyStore"),
        )
        assertTrue("A chave privada não pode ser embutida no app", !signer.contains("BEGIN PRIVATE KEY"))
    }

    @Test
    fun `identifying signals are gated by consent`() {
        val collect = codeOf("domain/antifraud/CollectAntifraudSignalsUseCase.kt")
        listOf("deviceIds.get()", "network.isVpnActive()", "location.coarseLocation()").forEach { call ->
            val line = collect.lines().single { call in it }
            assertTrue("$call só pode ser chamado com consentimento: $line", "if (granted)" in line)
        }
    }

    @Test
    fun `device id is not a hardware identifier`() {
        val violations = kotlinSources()
            .filter { file ->
                file.readLines().map { it.trim() }.filterNot {
                    it.startsWith("//") ||
                        it.startsWith("*") ||
                        it.startsWith("/*")
                }.any {
                    Regex(
                        """ANDROID_ID|getImei|\bimei\b|getSerial|Build\.SERIAL|getDeviceId\(|MacAddress|getMacAddress""",
                    )
                        .containsMatchIn(it)
                }
            }
            .map { ProjectSources.describe(it) }
        assertTrue("Identificadores de hardware violam a minimização (LGPD): $violations", violations.isEmpty())
    }

    @Test
    fun `only approximate location is requested`() {
        val permissions = Regex("""<uses-permission\s+android:name="([^"]+)"""")
            .findAll(manifest).map { it.groupValues[1] }.toSet()
        assertTrue(
            "ACCESS_COARSE_LOCATION deve estar declarada",
            "android.permission.ACCESS_COARSE_LOCATION" in permissions,
        )
        assertTrue("Localização precisa não é necessária", "android.permission.ACCESS_FINE_LOCATION" !in permissions)
        assertTrue(
            "Localização em segundo plano é proibida",
            "android.permission.ACCESS_BACKGROUND_LOCATION" !in permissions,
        )

        val location = codeOf("data/antifraud/AndroidLocationSource.kt")
        assertTrue("Não solicite atualizações de localização", !location.contains("requestLocationUpdates"))
        assertTrue("A posição deve ser arredondada", location.contains("CoarseLocation.approximate("))
    }

    @Test
    fun `consent and device id are kept in encrypted storage`() {
        listOf(
            "data/antifraud/SecureStorageAntifraudConsentRepository.kt",
            "data/antifraud/SecureStorageDeviceIdProvider.kt",
        )
            .forEach { assertTrue("$it deve usar SecureStorage", codeOf(it).contains("SecureStorage")) }
    }

    @Test
    fun `consent prompt is shown from MainActivity`() {
        assertTrue(source("MainActivity.kt").contains("AntifraudConsentRoute()"))
    }
}
