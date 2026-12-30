package br.com.ftrybe.architecture

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guardrails do design system (FTR-29): as telas montam a UI apenas com tema, tokens e componentes
 * de `core/designsystem`. Se um componente faltar, crie-o lá (com preview) em vez de usar
 * Material 3 direto. Veja `docs/DESIGN_SYSTEM.md`.
 */
class DesignSystemUsageRulesTest {

    private fun uiSources() = ProjectSources.kotlinSources()
        .filterNot { "/core/designsystem/" in it.invariantSeparatorsPath }
        .filter { "androidx.compose" in it.readText() }

    private fun violations(predicate: (String) -> Boolean) = uiSources().flatMap { file ->
        file.readLines().filter(predicate).map { "${ProjectSources.describe(file)}: ${it.trim()}" }
    }

    @Test
    fun `features only use allowed material3 primitives`() {
        val found = violations { line ->
            line.startsWith("import androidx.compose.material3.") &&
                line.removePrefix("import ").trim() !in ALLOWED_MATERIAL3
        }
        assertTrue(
            "Use os componentes FTrybe* do design system em vez de Material 3 direto " +
                "(permitidos: $ALLOWED_MATERIAL3): $found",
            found.isEmpty(),
        )
    }

    @Test
    fun `features read theme tokens through FTrybeTheme`() {
        val found = violations { line ->
            "MaterialTheme" in line || "Color(0x" in line || line.trim() == "import androidx.compose.ui.unit.dp"
        }
        assertTrue(
            "Use FTrybeTheme.colors/typography/spacing/sizes em vez de MaterialTheme, cores ou dp literais: $found",
            found.isEmpty(),
        )
    }

    @Test
    fun `legacy app theme package is not used`() {
        assertTrue(
            "O tema vive em core/designsystem; não recrie ui/theme no app",
            ProjectSources.sourceRoots.none { File(it, "ui/theme").exists() },
        )
        val found = violations { "br.com.ftrybe.ui.theme" in it }
        assertTrue("Importe br.com.ftrybe.core.designsystem.theme: $found", found.isEmpty())
    }

    @Test
    fun `screens use the project multipreview`() {
        val rawPreview = violations { it.trim() == "import androidx.compose.ui.tooling.preview.Preview" }
        assertTrue("Use @FTrybePreviews (claro + escuro) em vez de @Preview: $rawPreview", rawPreview.isEmpty())

        val screensWithoutPreview = uiSources()
            .filter { SCREEN_FUNCTION.containsMatchIn(it.readText()) }
            .filterNot { "@FTrybePreviews" in it.readText() }
            .map { ProjectSources.describe(it) }
        assertTrue("Toda *Screen precisa de @FTrybePreviews: $screensWithoutPreview", screensWithoutPreview.isEmpty())
    }

    private companion object {
        /** Primitivas sem equivalente no design system (texto e estado do snackbar do FTrybeScaffold). */
        val ALLOWED_MATERIAL3 = setOf(
            "androidx.compose.material3.Text",
            "androidx.compose.material3.SnackbarHostState",
        )
        val SCREEN_FUNCTION = Regex("""^fun \w+Screen\(""", RegexOption.MULTILINE)
    }
}
