package br.com.ftrybe.architecture

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guardrails da camada de dados assíncrona (FTR-32): dispatchers injetáveis, repositórios em Flow,
 * cancelamento estruturado e ausência de GlobalScope.
 */
class DataLayerRulesTest {

    private fun codeOf(file: File) = file.readLines()
        .map { it.trim() }
        .filterNot { it.startsWith("//") || it.startsWith("*") || it.startsWith("/*") }
        .joinToString("\n")

    @Test
    fun `production code never uses GlobalScope`() {
        val violations = ProjectSources.kotlinSources()
            .filter { codeOf(it).contains("GlobalScope") }
            .map { ProjectSources.describe(it) }
        assertTrue("GlobalScope é proibido; use escopos estruturados: $violations", violations.isEmpty())
    }

    @Test
    fun `Dispatchers are bound only in core-common`() {
        val allowed = "core-common/core/common/di/CoreCommonModule.kt"
        val hardcoded = Regex("""Dispatchers\.(IO|Default|Main|Unconfined)\b""")
        val violations = ProjectSources.kotlinSources()
            .filter { hardcoded.containsMatchIn(codeOf(it)) }
            .map { ProjectSources.describe(it) }
            .filter { it != allowed }
        assertTrue(
            "Injete IoDispatcher/DefaultDispatcher/MainDispatcher em vez de Dispatchers.*: $violations",
            violations.isEmpty(),
        )
    }

    @Test
    fun `content repositories expose Flow of Result`() {
        val repositories = listOf(
            "domain/repository/HighlightRepository.kt",
            "domain/repository/CategoryRepository.kt",
            "domain/repository/ProfileRepository.kt",
            "domain/repository/WelcomeRepository.kt",
        )
        repositories.forEach { path ->
            val code = codeOf(ProjectSources.file(path))
            assertTrue("$path deve expor Flow", code.contains("Flow<Result<"))
            assertFalse("$path não deve mais ser suspend", code.contains("suspend fun"))
        }
    }
}
