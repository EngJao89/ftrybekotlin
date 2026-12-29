package br.com.ftrybe.architecture

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guardrails da modularização (FTR-28): `app` → `feature-*` → `core-*`.
 *
 * - Features NÃO dependem umas das outras: o que for compartilhado vai para um `core-*` e a composição
 *   (navegação + Koin) acontece no `:app`.
 * - `core-*` nunca dependem de `feature-*` nem do `:app`, e respeitam a matriz de [ALLOWED_CORE_DEPENDENCIES]
 *   (sem ciclos).
 * - SDKs sensíveis ficam isolados no módulo dono (Sentry, biometria, DataStore, OkHttp, Play Integrity).
 *
 * Veja a seção "Arquitetura modular" do README antes de alterar estas regras.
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

    private fun projectRefs(text: String) = Regex("""project\("(:[\w-]+)"\)""").findAll(text)
        .map { it.groupValues[1].removePrefix(":") }.toSet()

    /** Dependências declaradas no módulo + as que o convention plugin `ftrybe.android.feature` adiciona. */
    private fun dependenciesOf(module: String): Set<String> {
        val script = buildScript(module)
        val declared = projectRefs(script)
        val implied = if ("ftrybe.android.feature" in script) {
            projectRefs(
                File(rootDir, "build-logic/convention/src/main/kotlin/AndroidFeatureConventionPlugin.kt").readText(),
            )
        } else {
            emptySet()
        }
        // :core-testing só entra em testImplementation (convention plugin de biblioteca); não é aresta de produção.
        return (declared + implied) - "core-testing"
    }

    private val appModule = "app"
    private val coreModules get() = moduleNames.filter { it.startsWith("core-") }
    private val featureModules get() = moduleNames.filter { it.startsWith("feature-") }

    @Test
    fun `every module is included in settings and follows the naming convention`() {
        val included = Regex("""include\(":([\w-]+)"\)""").findAll(settings).map { it.groupValues[1] }.toSet()
        assertEquals(
            "Módulo com build.gradle.kts fora do settings.gradle.kts (ou vice-versa)",
            moduleNames.toSet(),
            included,
        )
        val unknown = moduleNames.filter { it != appModule && !it.startsWith("core-") && !it.startsWith("feature-") }
        assertTrue("Módulos devem ser app, core-* ou feature-*: $unknown", unknown.isEmpty())
        assertTrue(
            "Esperado ao menos um módulo core e um feature",
            coreModules.isNotEmpty() && featureModules.isNotEmpty(),
        )
    }

    @Test
    fun `required core modules exist`() {
        listOf("core-ui", "core-network", "core-data", "core-common").forEach {
            assertTrue("$it é exigido pela modularização (FTR-28)", it in moduleNames)
        }
    }

    @Test
    fun `features do not depend on other features`() {
        val violations = featureModules.flatMap { feature ->
            dependenciesOf(feature).filter { it.startsWith("feature-") }.map { "$feature -> $it" }
        }
        assertTrue("Features não podem depender umas das outras (use um core-*): $violations", violations.isEmpty())
    }

    @Test
    fun `only the app depends on features`() {
        val violations = (coreModules + featureModules).flatMap { module ->
            dependenciesOf(module).filter {
                it == appModule || (module.startsWith("core-") && it.startsWith("feature-"))
            }
                .map { "$module -> $it" }
        }
        assertTrue(
            "core-* não dependem de feature-* nem do app; ninguém depende do app: $violations",
            violations.isEmpty(),
        )
    }

    @Test
    fun `core modules respect the allowed dependency matrix`() {
        coreModules.forEach { module ->
            val allowed = ALLOWED_CORE_DEPENDENCIES[module]
            assertTrue("Declare as dependências permitidas de $module em ALLOWED_CORE_DEPENDENCIES", allowed != null)
            val extra = dependenciesOf(module) - allowed!!
            assertTrue("$module depende de módulos fora da matriz permitida: $extra", extra.isEmpty())
        }
    }

    @Test
    fun `dependency graph has no cycles`() {
        val graph = moduleNames.associateWith { dependenciesOf(it) }
        fun visit(node: String, path: List<String>) {
            assertTrue("Ciclo de módulos: ${(path + node).joinToString(" -> ")}", node !in path)
            graph[node].orEmpty().forEach { visit(it, path + node) }
        }
        graph.keys.forEach { visit(it, emptyList()) }
    }

    @Test
    fun `features apply the feature convention plugin and only the app is an application`() {
        featureModules.forEach {
            assertTrue(
                "$it deve aplicar o convention plugin ftrybe.android.feature",
                "ftrybe.android.feature" in buildScript(it),
            )
        }
        coreModules.forEach {
            assertTrue(
                "$it deve aplicar um convention plugin ftrybe.android.library*",
                "ftrybe.android.library" in buildScript(it),
            )
        }
        val applications = moduleNames.filter { "android.application" in buildScript(it) }
        assertEquals("Somente o :app é um application", listOf(appModule), applications)
    }

    @Test
    fun `sensitive sdks stay isolated in their owner module`() {
        SDK_OWNERS.forEach { (alias, owners) ->
            val users = moduleNames.filter { "libs.$alias" in buildScript(it) }
            assertTrue("libs.$alias só pode ser usado em $owners (usado em $users)", users.all { it in owners })
        }
    }

    @Test
    fun `convention plugins are registered`() {
        val build = File(rootDir, "build-logic/convention/build.gradle.kts").readText()
        listOf("ftrybe.android.library", "ftrybe.android.library.compose", "ftrybe.android.feature").forEach {
            assertTrue("Convention plugin $it não registrado em build-logic", "\"$it\"" in build)
        }
        assertTrue("O build-logic deve usar o mesmo version catalog", File(rootDir, "gradle/libs.versions.toml").isFile)
    }

    private companion object {
        /** Módulos `core-*` que cada `core-*` pode usar (nenhum depende de feature-* ou do app). */
        val ALLOWED_CORE_DEPENDENCIES = mapOf(
            "core-common" to emptySet(),
            "core-testing" to emptySet(),
            "core-designsystem" to emptySet(),
            "core-ui" to setOf("core-designsystem", "core-common"),
            "core-data" to setOf("core-common"),
            "core-network" to setOf("core-common", "core-data"),
        )

        /** Alias do version catalog (`libs.<alias>`) → módulos que podem declará-lo. */
        val SDK_OWNERS = mapOf(
            "sentry.android" to setOf("core-common"),
            "androidx.biometric" to setOf("core-data"),
            "androidx.datastore" to setOf("core-data"),
            "okhttp" to setOf("core-network"),
            "play.integrity" to setOf("core-network"),
        )
    }
}
