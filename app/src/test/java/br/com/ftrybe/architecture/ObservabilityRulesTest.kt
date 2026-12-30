package br.com.ftrybe.architecture

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guardrails de crash reporting e logs estruturados (FTR-47/FTR-50): o Sentry fica isolado em `core/logging`,
 * sem PII por padrão, sem DSN/token no código, sem erro sintético no startup e com o mapping do R8
 * enviado para desofuscação.
 */
class ObservabilityRulesTest {

    private val moduleDir = File(".")
    private val mainDir = File(moduleDir, "src/main")
    private val buildScript get() = File(moduleDir, "build.gradle.kts").readText()
    private val manifest get() = File(mainDir, "AndroidManifest.xml").readText()

    private fun kotlinSources() = ProjectSources.kotlinSources()

    @Test
    fun `sentry sdk is only referenced from core logging`() {
        val violations = kotlinSources()
            .filter { it.parentFile?.name != "logging" }
            .filter { file ->
                file.readLines().any { it.trim().startsWith("import io.sentry") || it.contains("Sentry.") }
            }
            .map { ProjectSources.describe(it) }
        assertTrue("Use AppLogger em vez de acessar o Sentry diretamente: $violations", violations.isEmpty())
    }

    @Test
    fun `domain layer stays free of crash reporting`() {
        val violations = ProjectSources.layer("domain")
            .filter { it.readText().contains("io.sentry") || it.readText().contains("AppLogger") }
            .map { it.name }.toList()
        assertTrue("domain não deve depender de logging/Sentry: $violations", violations.isEmpty())
    }

    @Test
    fun `sentry is configured without personal data collection`() {
        val reporter = ProjectSources.file("core/logging/SentryCrashReporter.kt").readText()
        assertTrue(reporter.contains("dataCollection.userInfo = false"))
        assertTrue(reporter.contains("isAttachScreenshot = false"))
        assertTrue(reporter.contains("isAttachViewHierarchy = false"))
        assertTrue(!reporter.contains("isSendDefaultPii = true"))
        listOf("setBeforeSend", "setBeforeBreadcrumb", "logs.beforeSend").forEach {
            assertTrue("$it deve sanitizar os dados enviados", reporter.contains(it))
        }
        assertTrue(
            "Sentry deve separar eventos de debug e production",
            reporter.contains("""options.environment = if (isDebuggable) "debug" else "production""""),
        )
    }

    @Test
    fun `startup does not inject synthetic sentry failures`() {
        val forbidden = listOf(
            "SentryTest",
            "sentry_test",
            "sentry_nocrash",
            "Sentry test crash",
            "Sentry handled test error",
        )
        val violations = kotlinSources().flatMap { file ->
            val text = file.readText()
            forbidden.filter { token -> text.contains(token) }
                .map { token -> "${ProjectSources.describe(file)} contém '$token'" }
        }
        assertTrue(
            "Erro sintético do Sentry não pode ir para o código de produção; simule com AppLogger.e: $violations",
            violations.isEmpty(),
        )

        listOf("MainActivity.kt", "FTrybeApplication.kt").forEach { name ->
            val source = ProjectSources.file(name).readText()
            assertTrue(
                "$name não deve lançar exceção no startup (isso gera crash fatal no Sentry)",
                !Regex("""\bthrow\s+\w*Exception\b""").containsMatchIn(source),
            )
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
        assertTrue(
            manifest.contains("""android:name="io.sentry.auto-init"""") &&
                manifest.contains("""android:value="false""""),
        )
        assertTrue(
            "SentryCrashReporter.init deve rodar em FTrybeApplication",
            ProjectSources.file("FTrybeApplication.kt").readText().contains("SentryCrashReporter.init("),
        )
        assertTrue(buildScript.contains("includeProguardMapping.set(true)"))
        assertTrue(buildScript.contains("autoUploadProguardMapping"))
    }

    @Test
    fun `performance traces do not attach user identity`() {
        val firebase = ProjectSources.file("core/performance/FirebasePerformanceMonitoring.kt").readText()
        assertTrue(!firebase.contains("setUserId"))
        assertTrue(firebase.contains("isPerformanceCollectionEnabled = true"))
        val tracer = ProjectSources.file("core/performance/FirebasePerformanceTracer.kt").readText()
        assertTrue(tracer.contains("LogSanitizer.sanitizeAttribute"))
        assertTrue(tracer.contains("NetworkUrlSanitizer.sanitize"))
    }
}
