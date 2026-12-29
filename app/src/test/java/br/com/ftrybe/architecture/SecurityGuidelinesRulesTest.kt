package br.com.ftrybe.architecture

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guardrails das diretrizes de segurança (OWASP MASVS, FTR-40): o mapa de requisitos cobre todos os controles
 * do MASVS v2, as evidências citadas existem de fato, os checklists estão versionados e ligados ao template de PR,
 * e a análise estática (MobSF) segue no CI. Veja `docs/security/MASVS.md` antes de alterar estas regras.
 */
class SecurityGuidelinesRulesTest {

    private val rootDir = File("..")
    private val docsDir = File(rootDir, "docs/security")
    private val githubDir = File(rootDir, ".github")

    private val masvs get() = File(docsDir, "MASVS.md").readText()

    /** Todos os controles do MASVS v2. Um controle novo ou removido na versão oficial exige atualizar o mapa. */
    private val allControls = listOf(
        "STORAGE-1", "STORAGE-2",
        "CRYPTO-1", "CRYPTO-2",
        "AUTH-1", "AUTH-2", "AUTH-3",
        "NETWORK-1", "NETWORK-2",
        "PLATFORM-1", "PLATFORM-2", "PLATFORM-3",
        "CODE-1", "CODE-2", "CODE-3", "CODE-4",
        "RESILIENCE-1", "RESILIENCE-2", "RESILIENCE-3", "RESILIENCE-4",
        "PRIVACY-1", "PRIVACY-2", "PRIVACY-3", "PRIVACY-4",
    )

    private val validStatuses = setOf("Atendido", "Parcial", "Pendente", "N/A")

    private data class ControlRow(val id: String, val profile: String, val status: String, val details: String)

    private fun controlRows(): List<ControlRow> = masvs.lines()
        .filter { it.startsWith("| ") }
        .mapNotNull { line ->
            val cells = line.trim().trim('|').split(Regex("(?<!\\\\)\\|")).map { it.trim() }
            val id = Regex("""^([A-Z]+-\d)""").find(cells.firstOrNull().orEmpty())?.groupValues?.get(1)
            if (id == null || cells.size < 4) null else ControlRow(id, cells[1], cells[2], cells[3])
        }

    private fun kotlinSources() = ProjectSources.kotlinSources()

    // --- Mapa MASVS ---------------------------------------------------------------------------------

    @Test
    fun `masvs map covers every control exactly once`() {
        assertEquals(
            "Controle duplicado ou ausente no mapa",
            allControls.sorted(),
            controlRows().map { it.id }.sorted(),
        )
    }

    @Test
    fun `every control has a valid status and a profile`() {
        controlRows().forEach { row ->
            assertTrue("${row.id}: status inválido '${row.status}'", row.status in validStatuses)
            assertTrue("${row.id}: perfil inválido '${row.profile}'", row.profile in setOf("L1", "L2", "R", "P"))
            assertTrue("${row.id}: descreva a evidência ou a lacuna", row.details.length > 20)
        }
    }

    @Test
    fun `controls that are not satisfied are listed as open gaps`() {
        val gaps = masvs.substringAfter("## Lacunas abertas").substringBefore("## Análise estática")
        controlRows().filter { it.status == "Pendente" }.forEach { row ->
            assertTrue("${row.id} está Pendente e precisa constar em 'Lacunas abertas'", row.id in gaps)
        }
    }

    @Test
    fun `evidence paths cited in the map exist`() {
        val pathLike = Regex("""^[\w./-]+\.(kt|kts|xml|md|yml|yaml|mdc|keep|sh|toml)$""")
        val missing = Regex("`([^`]+)`").findAll(masvs).map { it.groupValues[1] }
            .filter { pathLike.matches(it) && '/' in it }
            .distinct()
            .filterNot { File(rootDir, it).exists() }
            .toList()
        assertTrue("Evidências citadas no MASVS.md que não existem mais: $missing", missing.isEmpty())
    }

    @Test
    fun `controls marked as satisfied cite evidence`() {
        controlRows().filter { it.status == "Atendido" }.forEach { row ->
            assertTrue(
                "${row.id} está Atendido mas não cita arquivo, classe ou teste (entre crases) como evidência",
                "`" in row.details,
            )
        }
    }

    @Test
    fun `the project profile is declared`() {
        assertTrue(masvs.contains("o FTrybe adota L2"))
    }

    // --- Checklists e template de PR ----------------------------------------------------------------

    @Test
    fun `checklists are versioned and cross-linked`() {
        listOf("MASVS.md", "CHECKLIST_PR.md", "CHECKLIST_RELEASE.md").forEach {
            assertTrue("docs/security/$it deve existir", File(docsDir, it).isFile)
        }
        val broken = docsDir.listFiles { f -> f.extension == "md" }.orEmpty().flatMap { file ->
            Regex("""\]\((?!https?:|#)([^)#]+)""").findAll(file.readText())
                .map { it.groupValues[1] }
                .filterNot { File(file.parentFile, it).exists() }
                .map { "${file.name} -> $it" }
        }
        assertTrue("Links quebrados nos documentos de segurança: $broken", broken.isEmpty())
    }

    @Test
    fun `pull request template carries the security checklist`() {
        val template = File(githubDir, "pull_request_template.md")
        assertTrue(".github/pull_request_template.md deve existir", template.isFile)
        val text = template.readText()
        assertTrue("O template deve citar o MASVS", text.contains("MASVS"))
        assertTrue("O template deve linkar o checklist de PR", text.contains("docs/security/CHECKLIST_PR.md"))
        assertTrue("O template deve linkar o checklist de release", text.contains("docs/security/CHECKLIST_RELEASE.md"))
        listOf(
            "Dados",
            "Logs e privacidade",
            "Rede",
            "Plataforma/UI",
            "Dependências",
            "Entradas não confiáveis",
            "R8/release",
            "Verificações",
            "Docs",
        ).forEach { assertTrue("Item '$it' ausente do template de PR", text.contains("**$it**")) }
        assertTrue("Template sem caixas de seleção", Regex("""- \[ \] """).findAll(text).count() >= 10)
        val broken = Regex("""\]\((?!https?:)\.\./([^)#]+)""").findAll(text)
            .map { it.groupValues[1] }
            .filterNot { File(rootDir, it).exists() }.toList()
        assertTrue("Links quebrados no template: $broken", broken.isEmpty())
    }

    // --- Análise estática no CI ---------------------------------------------------------------------------

    @Test
    fun `mobsf static analysis runs on every pull request`() {
        val workflow = File(githubDir, "workflows/mobsf.yml").readText()
        assertTrue(
            "O workflow deve rodar em pull_request",
            Regex("""(?m)^on:\s*\n\s+pull_request:""").containsMatchIn(workflow),
        )
        assertTrue(
            "O job deve se chamar mobsf (check obrigatório)",
            Regex("""(?m)^ {2}mobsf:""").containsMatchIn(workflow),
        )
        assertTrue(workflow.contains("assembleRelease"))
        assertTrue(workflow.contains("mobsf-scan.sh"))
        assertTrue(
            "A imagem do MobSF deve estar fixada por digest",
            Regex("""mobsf@sha256:[0-9a-f]{64}""").containsMatchIn(workflow),
        )
        assertTrue("A chave da API não pode ser fixa", workflow.contains("openssl rand"))
        val script = File(githubDir, "scripts/mobsf-scan.sh")
        assertTrue(script.isFile)
        assertTrue("O script deve aplicar o gate MOBSF_MAX_HIGH", script.readText().contains("MOBSF_MAX_HIGH"))
    }

    @Test
    fun `dependency updates are automated`() {
        val dependabot = File(githubDir, "dependabot.yml").readText()
        assertTrue(dependabot.contains("package-ecosystem: gradle"))
        assertTrue(dependabot.contains("package-ecosystem: github-actions"))
    }

    // --- Coerência com o código --------------------------------------------------------------------------

    @Test
    fun `webview use requires revisiting the PLATFORM-2 row`() {
        val usesWebView = kotlinSources().any { file ->
            file.readLines().map { it.trim() }
                .filterNot { it.startsWith("//") || it.startsWith("*") || it.startsWith("/*") }
                .any { it.contains("WebView") }
        }
        val platform2 = controlRows().single { it.id == "PLATFORM-2" }
        assertTrue(
            "O app passou a usar WebView: revise PLATFORM-2 em docs/security/MASVS.md (hoje: ${platform2.status})",
            !usesWebView || platform2.status != "N/A",
        )
    }

    @Test
    fun `minSdk documented in the map matches the build`() {
        val minSdk = Regex("""minSdk\s*=\s*(\d+)""").find(File("build.gradle.kts").readText())!!.groupValues[1]
        assertTrue(
            "minSdk mudou para $minSdk: atualize a linha CODE-1 do MASVS.md",
            masvs.contains("minSdk = $minSdk"),
        )
    }
}
