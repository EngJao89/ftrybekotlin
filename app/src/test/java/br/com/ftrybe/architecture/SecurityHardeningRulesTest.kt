package br.com.ftrybe.architecture

import br.com.ftrybe.data.security.RootDetector
import br.com.ftrybe.presentation.navigation.AppRoute
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guardrails do hardening (FTR-45). Falham o build se um novo desenvolvimento desfizer a proteção:
 * R8, release não debuggable, logs, manifesto, FLAG_SECURE e detecção de root/assinatura.
 * Veja a seção "Segurança (hardening)" do README antes de alterar estas regras.
 */
class SecurityHardeningRulesTest {

    private val moduleDir = File(".")
    private val mainDir = File(moduleDir, "src/main")
    private val buildScript get() = File(moduleDir, "build.gradle.kts").readText()
    private val manifest get() = File(mainDir, "AndroidManifest.xml").readText()
    private val keepRules
        get() = mainDir.resolve("keepRules").walkTopDown()
            .filter { it.isFile }.joinToString("\n") { it.readText() }

    private fun kotlinSources() = ProjectSources.kotlinSources()

    private fun releaseBlock(): String {
        val script = buildScript
        val start = script.indexOf("release {")
        assertTrue("Bloco release não encontrado em build.gradle.kts", start >= 0)
        return script.substring(start, script.indexOf("compileOptions", start))
            .lines().filterNot { it.trim().startsWith("//") }.joinToString("\n")
    }

    // --- Logs -------------------------------------------------------------------------------

    @Test
    fun `android util Log is only used by AppLogger`() {
        val violations = kotlinSources()
            .filter { it.name != "AppLogger.kt" }
            .filter { file ->
                file.readLines().any { line ->
                    val code = line.trim()
                    !code.startsWith("//") &&
                        !code.startsWith("*") &&
                        (
                            code.startsWith(
                                "import android.util.Log",
                            ) ||
                                Regex("""\bLog\.[a-z]\(""").containsMatchIn(code)
                            )
                }
            }.map { it.name }
        assertTrue("Use AppLogger em vez de android.util.Log: $violations", violations.isEmpty())
    }

    @Test
    fun `no println, System out or printStackTrace in app code`() {
        val forbidden =
            listOf(Regex("""\bprintln\("""), Regex("""System\.(out|err)\."""), Regex("""\.printStackTrace\("""))
        val violations = kotlinSources().flatMap { file ->
            file.readLines()
                .filter { line -> !line.trim().startsWith("//") && !line.trim().startsWith("*") }
                .filter { line -> forbidden.any { it.containsMatchIn(line) } }
                .map { "${file.name}: ${it.trim()}" }
        }
        assertTrue("Saída direta de console proibida (use AppLogger): $violations", violations.isEmpty())
    }

    // --- Build release (R8 / debuggable) -------------------------------------------------------

    @Test
    fun `release build is not debuggable and has R8 enabled for the whole app`() {
        val release = releaseBlock()
        assertTrue(
            "release deve ter isDebuggable = false",
            Regex("""isDebuggable\s*=\s*false""").containsMatchIn(release),
        )
        assertTrue(
            "release deve ter optimization.enable = true",
            Regex("""enable\s*=\s*true""").containsMatchIn(release),
        )
        assertTrue(
            "packageScope exclui o código do app da ofuscação",
            !release.contains("packageScope"),
        )
        assertTrue("release não pode desativar a minificação", !release.contains("isMinifyEnabled = false"))
    }

    @Test
    fun `release obfuscation check stays wired to assembleRelease`() {
        val script = buildScript
        assertTrue(script.contains("verifyReleaseObfuscation"))
        assertTrue(Regex("""finalizedBy\(verifyReleaseObfuscation\)""").containsMatchIn(script))
    }

    @Test
    fun `r8 keep rules do not disable obfuscation or keep the whole app`() {
        val rules = keepRules
            .lines().filterNot { it.trim().startsWith("#") }.joinToString("\n")
        listOf("-dontobfuscate", "-dontshrink", "-dontoptimize").forEach {
            assertTrue("$it desfaz o hardening", !rules.contains(it))
        }
        val keepsEverything = Regex(
            """-keep(names|classmembers|classmembernames)?(,\w+)*\s+(class|interface)\s+br\.com\.ftrybe\.\*\*?\s*\{\s*\*;?\s*\}""",
        )
        assertTrue("Regra de keep ampla demais para br.com.ftrybe", !keepsEverything.containsMatchIn(rules))
    }

    @Test
    fun `r8 keep rules strip logs and preserve stack trace info`() {
        val rules = keepRules
        assertTrue(rules.contains("-assumenosideeffects class android.util.Log"))
        assertTrue(rules.contains("-keepattributes SourceFile,LineNumberTable"))
    }

    // --- Manifesto -------------------------------------------------------------------------------

    @Test
    fun `manifest does not weaken the app`() {
        val manifest = manifest
        assertTrue("android:debuggable não deve estar no manifesto", !manifest.contains("android:debuggable"))
        assertTrue(
            "Tráfego em texto claro não é permitido",
            !manifest.contains("""usesCleartextTraffic="true""""),
        )
        assertTrue("allowBackup deve ser false", manifest.contains("""android:allowBackup="false""""))
    }

    @Test
    fun `manifest queries cover every root management package`() {
        val declared = Regex("""<package\s+android:name="([^"]+)"""")
            .findAll(manifest).map { it.groupValues[1] }.toSet()
        assertEquals(RootDetector.ROOT_PACKAGES.toSet(), declared)
    }

    // --- FLAG_SECURE e navegação -------------------------------------------------------------------

    @Test
    fun `every AppRoute is registered in AppRoute all`() {
        val declared = ProjectSources.file("presentation/navigation/AppRoute.kt").readLines()
            .count { Regex("""^\s*data (object|class) \w+.*:\s*AppRoute\b""").containsMatchIn(it) }
        assertEquals("Registre a nova rota em AppRoute.all", declared, AppRoute.all.size)
    }

    @Test
    fun `screens with personal data block screenshots`() {
        assertTrue("Profile exibe dados pessoais", AppRoute.Profile.requiresSecureScreen)
    }

    @Test
    fun `MainRoute applies SecureWindow based on the route`() {
        val main = ProjectSources.file("presentation/main/MainScreen.kt").readText()
        assertTrue(main.contains("SecureWindow(") && main.contains("requiresSecureScreen"))
    }

    // --- Detecção de root/debug/emulador e assinatura -------------------------------------------------

    @Test
    fun `device integrity detectors stay registered`() {
        val checker = ProjectSources.file("data/security/AndroidDeviceIntegrityChecker.kt").readText()
        listOf("RootDetector(", "DebugDetector(", "EmulatorDetector(", "SignatureDetector(").forEach {
            assertTrue("$it deve estar registrado em AndroidDeviceIntegrityChecker.create", checker.contains(it))
        }
        assertTrue(buildScript.contains("EXPECTED_SIGNING_SHA256"))
    }

    @Test
    fun `integrity warning is shown from MainActivity`() {
        val activity = ProjectSources.file("MainActivity.kt").readText()
        assertTrue(activity.contains("DeviceIntegrityWarningRoute()"))
    }
}
