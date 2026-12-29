package br.com.ftrybe.architecture

import org.junit.Assert.assertTrue
import org.junit.Test

/** Garante a regra de dependência: presentation → domain ← data. */
class DomainDependencyRulesTest {

    private fun filesOf(layer: String) = ProjectSources.layer(layer)

    private fun assertNoImports(layer: String, forbidden: List<String>) {
        val files = filesOf(layer)
        assertTrue("Nenhum arquivo encontrado em $layer", files.isNotEmpty())
        val violations = files.flatMap { file ->
            file.readLines()
                .filter { line -> line.startsWith("import ") && forbidden.any { line.contains(it) } }
                .map { "${ProjectSources.describe(file)}: $it" }
        }
        assertTrue("Violações de dependência em $layer: $violations", violations.isEmpty())
    }

    @Test
    fun `domain does not depend on android, data or presentation`() {
        assertNoImports(
            "domain",
            listOf(
                "import android.",
                "import androidx.",
                "br.com.ftrybe.data",
                "br.com.ftrybe.presentation",
                "org.koin",
            ),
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
