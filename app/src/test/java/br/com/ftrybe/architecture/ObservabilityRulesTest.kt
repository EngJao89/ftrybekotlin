package br.com.ftrybe.architecture

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guardrails de crash reporting e logs estruturados (FTR-47): o Sentry fica isolado em `core/logging`,
 * sem PII por padrão, sem DSN/token no código e com o mapping do R8 enviado para desofuscação.
 */
class ObservabilityRulesTest {

    private val moduleDir = File(".")
    private val mainDir = File(moduleDir, "src/main")
    private val sourceRoot = File(mainDir, "java/br/com/ftrybe")
    private val buildScript get() = File(moduleDir, "build.gradle.kts").readText()
    private val manifest get() = File(mainDir, "AndroidManifest.xml").readText()

    private fun kotlinSources() = sourceRoot.walkTopDown().filter { it.extension == "kt" }.toList()

    @Test
    fun `sentry sdk is only referenced from core logging`() {
        val violations = kotlinSources()
            .filter { it.parentFile?.name != "logging" }
            .filter { file -> file.readLines().any { it.trim().startsWith("import io.sentry") || it.contains("Sentry.") } }
            .map { it.name }
        assertTrue("Use AppLogger em vez de acessar o Sentry diretamente: $violations", violations.isEmpty())
    }

    @Test
    fun `domain layer stays free of crash reporting`() {
        val violations = File(sourceRoot, "domain").walkTopDown().filter { it.extension == "kt" }
            .filter { it.readText().contains("io.sentry") || it.readText().contains("AppLogger") }
            .map { it.name }.toList()
        assertTrue("domain não deve depender de logging/Sentry: $violations", violations.isEmpty())
    }

    @Test
    fun `sentry is configured without personal data collection`() {
        val reporter = File(sourceRoot, "core/logging/SentryCrashReporter.kt").readText()
        assertTrue(reporter.contains("dataCollection.userInfo = false"))
        assertTrue(reporter.contains("isAttachScreenshot = false"))
        assertTrue(reporter.contains("isAttachViewHierarchy = false"))
        assertTrue(!reporter.contains("isSendDefaultPii = true"))
        listOf("setBeforeSend", "setBeforeBreadcrumb", "logs.beforeSend").forEach {
            assertTrue("$it deve sanitizar os dados enviados", reporter.contains(it))
        }
    }

    @Test
    fun `dsn and auth token are never hardcoded`() {
        val hardcodedDsn = Regex("""https://[0-9a-f]{16,}@[\w.-]*sentry\.io""")
        val files = kotlinSources() + File(mainDir, "AndroidManifest.xml") + File(moduleDir, "build.gradle.kts")
        val violations = files.filter { hardcodedDsn.containsMatchIn(it.readText()) }.map { it.name }
        assertTrue("DSN deve vir de SENTRY_DSN/-Pftrybe.sentry.dsn: $violations", violations.isEmpty())
        assertTrue(!Regex("""sntrys_|sntryu_""").containsMatchIn(buildScript))
        assertTrue(buildScript.contains("""environmentVariable("SENTRY_AUTH_TOKEN")"""))
        assertTrue(!manifest.contains("io.sentry.dsn"))
    }

    @Test
    fun `sdk is initialized manually and mapping upload stays enabled`() {
        assertTrue(manifest.contains("""android:name="io.sentry.auto-init"""") && manifest.contains("""android:value="false""""))
        assertTrue("SentryCrashReporter.init deve rodar em FTrybeApplication", File(sourceRoot, "FTrybeApplication.kt").readText().contains("SentryCrashReporter.init("))
        assertTrue(buildScript.contains("includeProguardMapping.set(true)"))
        assertTrue(buildScript.contains("autoUploadProguardMapping"))
    }
}
