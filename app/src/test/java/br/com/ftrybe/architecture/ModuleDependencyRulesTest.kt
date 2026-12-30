package br.com.ftrybe.architecture

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guardrails da estrutura do projeto.
 *
 * - O Gradle tem só o `:app`; telas e infraestrutura vivem nas camadas compartilhadas
 *   (`data`, `domain`, `presentation`, `di`, `core`).
 * - SDKs sensíveis ficam isolados no pacote dono (Sentry, Firebase, biometria, DataStore, OkHttp, Play Integrity).
 *
 * Veja a seção "Arquitetura" do README antes de alterar estas regras.
 */
class ModuleDependencyRulesTest {

    private val rootDir = File("..")
    private val settings get() = File(rootDir, "settings.gradle.kts").readText()

    private val moduleNames: List<String> by lazy {
        rootDir.listFiles { file -> file.isDirectory && File(file, "build.gradle.kts").isFile }
            .orEmpty().map { it.name }.sorted()
    }

    private fun buildScript(module: String) = File(rootDir, "$module/build.gradle.kts").readText()
        .lines().filterNot { it.trim().startsWith("//") }.joinToString("\n")

    @Test
    fun `the project is a single app module`() {
        val included = Regex("""include\(":([\w-]+)"\)""").findAll(settings).map { it.groupValues[1] }.toSet()
        assertEquals(
            "Módulo com build.gradle.kts fora do settings.gradle.kts (ou vice-versa)",
            moduleNames.toSet(),
            included,
        )
        assertEquals("O Gradle deve ter só o :app", listOf("app"), moduleNames)
        val leftoverModules = rootDir.listFiles { file ->
            file.isDirectory && (file.name.startsWith("feature-") || file.name.startsWith("core-"))
        }.orEmpty()
        assertTrue(
            "Não deve restar pasta de módulo feature-* ou core-*: ${leftoverModules.map { it.name }}",
            leftoverModules.isEmpty(),
        )
        assertTrue(
            "Não recrie a árvore feature/<nome> no :app; use data/, domain/, presentation/ e di/",
            !File("src/main/java/br/com/ftrybe/feature").exists(),
        )
        val applications = moduleNames.filter { "android.application" in buildScript(it) }
        assertEquals("Somente o :app é um application", listOf("app"), applications)
    }

    @Test
    fun `sensitive sdks stay isolated in their owner packages`() {
        SDK_OWNERS.forEach { (needle, allowed) ->
            val users = ProjectSources.kotlinSources().filter { file ->
                file.readLines().any { line ->
                    val code = line.trim()
                    !code.startsWith("//") && !code.startsWith("*") && needle in code
                }
            }.map { ProjectSources.describe(it) }
            val violations = users.filterNot { path -> allowed.any { path == it || path.startsWith("$it/") } }
            assertTrue("$needle só pode ser usado em $allowed (usado em $users): $violations", violations.isEmpty())
        }
    }

    @Test
    fun `convention plugins are registered`() {
        val build = File(rootDir, "build-logic/convention/build.gradle.kts").readText()
        listOf("ftrybe.android.library", "ftrybe.android.library.compose").forEach {
            assertTrue("Convention plugin $it não registrado em build-logic", "\"$it\"" in build)
        }
        assertTrue("O build-logic deve usar o mesmo version catalog", File(rootDir, "gradle/libs.versions.toml").isFile)
    }

    private companion object {
        /**
         * Trecho de código do SDK → pacotes/arquivos donos (caminho relativo a `br.com.ftrybe`).
         * O DI pode referenciar o SDK só para registrar a implementação.
         */
        val SDK_OWNERS = mapOf(
            "io.sentry" to setOf("core/logging"),
            "androidx.biometric" to setOf("data/security/biometric"),
            "androidx.datastore" to setOf("data/storage", "di/CoreDataModule.kt"),
            "okhttp3" to setOf("data/network", "data/antifraud", "data/integrity", "di/CoreNetworkModule.kt"),
            "com.google.android.play.core.integrity" to setOf("data/integrity", "di/CoreNetworkModule.kt"),
            "com.google.firebase" to setOf("core/performance"),
        )
    }
}
