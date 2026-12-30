package br.com.ftrybe.architecture

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guardrails de métricas de performance e tracing (FTR-48): Firebase Performance isolado em
 * `core/performance`, traces de startup/telas/rede, Baseline Profile versionado e SLO documentado.
 */
class PerformanceRulesTest {

    private val moduleDir = File(".")
    private val manifest get() = File(moduleDir, "src/main/AndroidManifest.xml").readText()
    private val buildScript get() = File(moduleDir, "build.gradle.kts").readText()

    private fun kotlinSources() = ProjectSources.kotlinSources()

    @Test
    fun `firebase sdk is only referenced from core performance`() {
        val violations = kotlinSources()
            .filter { ProjectSources.describe(it).startsWith("core/performance/").not() }
            .filter { file ->
                file.readLines().any { line ->
                    val code = line.trim()
                    !code.startsWith("//") && !code.startsWith("*") && "com.google.firebase" in code
                }
            }
            .map { ProjectSources.describe(it) }
        assertTrue("Use PerformanceMonitoring em vez do SDK do Firebase: $violations", violations.isEmpty())
    }

    @Test
    fun `domain layer stays free of performance tracing`() {
        val violations = ProjectSources.layer("domain")
            .filter {
                val text = it.readText()
                text.contains("com.google.firebase") ||
                    text.contains("PerformanceTracer") ||
                    text.contains("PerformanceMonitoring")
            }
            .map { it.name }
        assertTrue("domain não deve depender de tracing: $violations", violations.isEmpty())
    }

    @Test
    fun `startup screens and network traces are wired`() {
        val app = ProjectSources.file("FTrybeApplication.kt").readText()
        assertTrue(app.contains("FirebasePerformanceMonitoring.init("))
        assertTrue(app.contains("AppStartupMonitor.start()"))
        val activity = ProjectSources.file("MainActivity.kt").readText()
        assertTrue(activity.contains("AppStartupMonitor.onFirstFrame()"))
        assertTrue(activity.contains("reportFullyDrawn()"))
        listOf(
            "presentation/home/HomeScreen.kt" to "SCREEN_HOME",
            "presentation/explore/ExploreScreen.kt" to "SCREEN_EXPLORE",
            "presentation/profile/ProfileScreen.kt" to "SCREEN_PROFILE",
        ).forEach { (path, trace) ->
            val source = ProjectSources.file(path).readText()
            assertTrue("$path deve medir o carregamento com TraceScreenLoad", source.contains("TraceScreenLoad("))
            assertTrue("$path deve usar PerformanceTraces.$trace", source.contains("PerformanceTraces.$trace"))
        }
        val network = ProjectSources.file("di/CoreNetworkModule.kt").readText()
        assertTrue(network.contains("PerformanceHttpInterceptor()"))
    }

    @Test
    fun `firebase is initialized manually without hardcoded keys`() {
        assertTrue(manifest.contains("com.google.firebase.provider.FirebaseInitProvider"))
        assertTrue(manifest.contains("""tools:node="remove""""))
        assertTrue(buildScript.contains("FIREBASE_APP_ID"))
        assertTrue(buildScript.contains("FIREBASE_API_KEY"))
        assertTrue(buildScript.contains("FIREBASE_PROJECT_ID"))
        val sources = kotlinSources() + File(moduleDir, "build.gradle.kts")
        val hardcoded = Regex("""AIza[0-9A-Za-z_-]{20,}""")
        val violations = sources.filter { hardcoded.containsMatchIn(it.readText()) }.map { it.name }
        assertTrue("API key do Firebase não pode estar no código: $violations", violations.isEmpty())
    }

    @Test
    fun `baseline profile macrobenchmark and slo dashboard stay configured`() {
        val profile = File(moduleDir, "src/main/baselineProfiles/baseline-prof.txt")
        assertTrue("Baseline Profile versionado é obrigatório", profile.isFile)
        val profileText = profile.readText()
        assertTrue(profileText.contains("br/com/ftrybe/FTrybeApplication"))
        assertTrue(profileText.contains("br/com/ftrybe/MainActivity"))
        assertTrue(buildScript.contains("libs.androidx.profileinstaller") || buildScript.contains("profileinstaller"))
        assertTrue(buildScript.contains("create(\"benchmark\")"))
        assertTrue(File(moduleDir, "src/androidTest/java/br/com/ftrybe/performance/StartupMacrobenchmark.kt").isFile)
        assertTrue(File(moduleDir, "src/androidTest/java/br/com/ftrybe/performance/BaselineProfileGenerator.kt").isFile)

        val dashboard = File(ProjectSources.rootDir, "docs/observability/PERFORMANCE.md")
        assertTrue("docs/observability/PERFORMANCE.md é obrigatório", dashboard.isFile)
        val text = dashboard.readText()
        listOf("2000", "0,47%", "99,5%", "_app_start", "ANR", "crash").forEach {
            assertTrue("PERFORMANCE.md deve documentar $it", text.contains(it, ignoreCase = true))
        }
    }
}
