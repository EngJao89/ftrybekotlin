package br.com.ftrybe.core.designsystem

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Convenções dos componentes públicos do design system. Ao criar um componente novo em `component/`,
 * estas regras garantem nome, API e preview consistentes (ver `core-designsystem/README.md`).
 */
class DesignSystemComponentRulesTest {

    private val moduleRoot = File("src/main/java/br/com/ftrybe/core/designsystem")
    private val componentDir = File(moduleRoot, "component")

    private data class PublicComposable(val file: File, val name: String, val signature: String)

    private fun publicComposables(): List<PublicComposable> =
        componentDir.walkTopDown().filter { it.extension == "kt" }.flatMap { file ->
            val text = file.readText()
            PUBLIC_COMPOSABLE.findAll(text).map { match ->
                val start = match.range.first
                val end = text.indexOf(SIGNATURE_END, start).takeIf { it >= 0 } ?: text.length
                PublicComposable(file, match.groupValues[1], text.substring(start, end))
            }
        }.toList()

    @Test
    fun `component folder exposes composables`() {
        assertTrue("Nenhum componente público encontrado em $componentDir", publicComposables().isNotEmpty())
    }

    @Test
    fun `public components are prefixed with FTrybe`() {
        val wrong = publicComposables().filterNot { it.name.startsWith("FTrybe") }.map { it.name }
        assertTrue("Componentes públicos devem começar com FTrybe: $wrong", wrong.isEmpty())
    }

    @Test
    fun `public components accept a modifier with default value`() {
        val missing = publicComposables()
            .filterNot { "modifier: Modifier = Modifier" in it.signature }
            .map { it.name }
        assertTrue("Componentes públicos devem expor `modifier: Modifier = Modifier`: $missing", missing.isEmpty())
    }

    @Test
    fun `every public component is rendered in a FTrybePreviews in the same file`() {
        val missing = publicComposables().filterNot { component ->
            val text = component.file.readText()
            val previews = text.indexOf("@FTrybePreviews").takeIf { it >= 0 }?.let { text.substring(it) }.orEmpty()
            Regex("""\b${component.name}\s*[({]""").containsMatchIn(previews)
        }.map { "${it.file.name}: ${it.name}" }
        assertTrue("Adicione um @FTrybePreviews que renderize: $missing", missing.isEmpty())
    }

    @Test
    fun `design system does not log`() {
        val found = moduleRoot.walkTopDown().filter { it.extension == "kt" }.flatMap { file ->
            file.readLines()
                .filter { line -> FORBIDDEN_LOGGING.any { it in line } }
                .map { "${file.name}: ${it.trim()}" }
        }.toList()
        assertTrue("Componentes de UI não devem logar (hardening FTR-45): $found", found.isEmpty())
    }

    private companion object {
        val PUBLIC_COMPOSABLE = Regex("""@Composable\s*\nfun (?:\w+\.)?(\w+)\(""")
        const val SIGNATURE_END = "\n) {"
        val FORBIDDEN_LOGGING = listOf("android.util.Log", "println(", "System.out", "printStackTrace")
    }
}
