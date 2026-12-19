package br.com.ftrybe.architecture

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/** Garante a regra de dependência: presentation → domain ← data. */
class DomainDependencyRulesTest {

    private val sourceRoot = File("src/main/java/br/com/ftrybe")

    private fun filesOf(layer: String) =
        File(sourceRoot, layer).walkTopDown().filter { it.extension == "kt" }.toList()

    private fun assertNoImports(layer: String, forbidden: List<String>) {
        val files = filesOf(layer)
        assertTrue("Nenhum arquivo encontrado em $layer", files.isNotEmpty())
        val violations = files.flatMap { file ->
            file.readLines()
                .filter { line -> line.startsWith("import ") && forbidden.any { line.contains(it) } }
                .map { "${file.name}: $it" }
        }
        assertTrue("Violações de dependência em $layer: $violations", violations.isEmpty())
    }

    @Test
    fun `domain does not depend on android, data or presentation`() {
        assertNoImports(
            "domain",
            listOf("import android.", "import androidx.", "br.com.ftrybe.data", "br.com.ftrybe.presentation", "org.koin"),
        )
    }

    @Test
    fun `data does not depend on presentation`() {
        assertNoImports("data", listOf("br.com.ftrybe.presentation"))
    }

    @Test
    fun `presentation does not depend on data`() {
        assertNoImports("presentation", listOf("br.com.ftrybe.data"))
    }
}
