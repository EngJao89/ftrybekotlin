package br.com.ftrybe.architecture

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guardrails da Play Integrity API (FTR-44): o token é obtido com nonce do servidor e **validado no servidor,
 * nunca no cliente**. Veja `docs/security/PLAY_INTEGRITY.md` antes de alterar estas regras.
 */
class PlayIntegrityRulesTest {

    private fun code(file: File) = file.readLines()
        .map { it.trim() }
        .filterNot { it.startsWith("//") || it.startsWith("*") || it.startsWith("/*") }
        .joinToString("\n")

    private fun codeOf(path: String) = code(ProjectSources.file(path))

    private val integrityLayers get() = ProjectSources.layer("data/integrity") +
        ProjectSources.layer("domain/integrity")

    @Test
    fun `play integrity sdk is only used by the integrity data layer`() {
        val allowed = setOf("core-network/core/network/di/CoreNetworkModule.kt")
        val violations = ProjectSources.kotlinSources()
            .filter { "com.google.android.play.core.integrity" in code(it) }
            .map { ProjectSources.describe(it) }
            .filterNot { it.startsWith("core-network/data/integrity/") || it in allowed }
        assertTrue(
            "A Play Integrity API só pode ser usada em core-network/data/integrity: $violations",
            violations.isEmpty(),
        )
    }

    @Test
    fun `the verdict is never decoded or evaluated on the device`() {
        val verdictApi = Regex(
            """decodeIntegrityToken|playintegrity\.googleapis|appRecognitionVerdict|deviceRecognitionVerdict|""" +
                """appLicensingVerdict|MEETS_DEVICE_INTEGRITY|MEETS_STRONG_INTEGRITY|PLAY_RECOGNIZED|LICENSED""",
        )
        val violations = ProjectSources.kotlinSources()
            .filter { verdictApi.containsMatchIn(code(it)) }
            .map { ProjectSources.describe(it) }
        assertTrue(
            "O veredito é validado só no servidor (decodeIntegrityToken no backend): $violations",
            violations.isEmpty(),
        )
    }

    @Test
    fun `the nonce comes from the server and is never generated locally`() {
        val violations = integrityLayers
            .filter { Regex("""SecureRandom|UUID\.randomUUID|Random\(|nextBytes""").containsMatchIn(code(it)) }
            .map { ProjectSources.describe(it) }
        assertTrue("O nonce é emitido pelo backend; nada de gerar nonce no app: $violations", violations.isEmpty())

        val useCase = codeOf("domain/integrity/IntegrityUseCases.kt")
        assertTrue("O token deve ser pedido com o nonce do servidor", "nonces.newNonce(action)" in useCase)
        val provider = codeOf("data/integrity/PlayIntegrityTokenProvider.kt")
        assertTrue("A requisição clássica usa o nonce recebido", ".setNonce(nonce)" in provider)
        assertTrue(
            "A requisição informa o projeto do Google Cloud",
            ".setCloudProjectNumber(cloudProjectNumber)" in provider,
        )
    }

    @Test
    fun `http client always carries the integrity interceptor`() {
        val modules = ProjectSources.file("core/network/di/CoreNetworkModule.kt").readText()
        assertTrue(
            "O OkHttpClient do app deve registrar o PlayIntegrityInterceptor",
            Regex("""SecureHttpClientFactory\.create\s*\{[^}]*PlayIntegrityInterceptor""").containsMatchIn(modules),
        )
    }

    @Test
    fun `the interceptor never decides, blocks or forges the server response`() {
        val interceptor = codeOf("data/integrity/PlayIntegrityInterceptor.kt")
        assertTrue(
            "Cabeçalhos forjados devem ser descartados",
            "IntegrityHeaders.requestHeaders.forEach(builder::removeHeader)" in interceptor,
        )
        listOf("Response.Builder", ".code(", "throw ").forEach {
            assertTrue("O interceptor não pode bloquear nem fabricar respostas ($it)", it !in interceptor)
        }
        assertTrue("A decisão vem do servidor", "response.header(IntegrityHeaders.DECISION)" in interceptor)
    }

    @Test
    fun `the token is never logged`() {
        val violations = integrityLayers.flatMap { file ->
            code(file).lines().filter {
                "AppLogger." in it &&
                    Regex("""(?i)token\(\)|evidence\.value|nonce\b""").containsMatchIn(it)
            }
                .map { "${ProjectSources.describe(file)}: $it" }
        }
        assertTrue("Token e nonce não podem ir para logs: $violations", violations.isEmpty())
    }

    @Test
    fun `the backend contract and the failure policy are documented`() {
        val doc = File(ProjectSources.rootDir, "docs/security/PLAY_INTEGRITY.md")
        assertTrue("docs/security/PLAY_INTEGRITY.md é obrigatório", doc.isFile)
        val text = doc.readText()
        listOf(
            "decodeIntegrityToken",
            "requestDetails",
            "appIntegrity",
            "deviceIntegrity",
            "accountDetails",
            "X-FTrybe-Integrity-Token",
            "X-FTrybe-Integrity-Decision",
            "`allow`",
            "`alert`",
            "`limit`",
            "`block`",
        ).forEach { assertTrue("PLAY_INTEGRITY.md deve documentar $it", it in text) }
    }
}
