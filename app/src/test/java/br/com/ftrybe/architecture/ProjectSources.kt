package br.com.ftrybe.architecture

import java.io.File

/**
 * Acesso aos fontes de TODOS os módulos de produção (FTR-28): `app`, `core-*` e `feature-*`.
 *
 * Os testes de arquitetura vivem no `:app` (a raiz de composição enxerga o projeto inteiro) e rodam com o
 * diretório de trabalho em `app/`. O pacote `br.com.ftrybe` é o mesmo em todos os módulos, então
 * [file] e [layer] procuram o caminho relativo ao pacote em qualquer módulo.
 *
 * O `core-designsystem` fica de fora de propósito: ele É o design system (usa Material 3 direto) e tem
 * as próprias regras em `DesignSystemComponentRulesTest`.
 */
internal object ProjectSources {
    private const val PACKAGE_PATH = "src/main/java/br/com/ftrybe"
    private val excludedModules = setOf("core-designsystem")

    val rootDir = File("..")

    /** Diretórios dos módulos Gradle com código de produção, ordenados por nome. */
    val moduleDirs: List<File> by lazy {
        rootDir.listFiles { file -> file.isDirectory && File(file, PACKAGE_PATH).isDirectory }
            .orEmpty()
            .filter { it.name !in excludedModules }
            .sortedBy { it.name }
    }

    /** Raiz do pacote `br.com.ftrybe` de cada módulo. */
    val sourceRoots: List<File> by lazy { moduleDirs.map { File(it, PACKAGE_PATH) } }

    fun kotlinSources(): List<File> = sourceRoots.flatMap { root ->
        root.walkTopDown().filter { it.extension == "kt" }.toList()
    }

    /** Arquivos `.kt` de uma camada/pacote (ex.: `domain`, `data/security/biometric`) em todos os módulos. */
    fun layer(path: String): List<File> = sourceRoots.map { File(it, path) }.filter { it.isDirectory }
        .flatMap { dir -> dir.walkTopDown().filter { it.extension == "kt" }.toList() }

    /** Localiza um arquivo pelo caminho relativo ao pacote; falha se não existir ou se existir em mais de um módulo. */
    fun file(relativePath: String): File {
        val found = sourceRoots.map { File(it, relativePath) }.filter { it.isFile }
        check(found.size == 1) { "Esperado exatamente 1 arquivo para '$relativePath', encontrados: $found" }
        return found.single()
    }

    /** Nome do módulo + caminho relativo ao pacote, para mensagens de erro (ex.: `feature-home/presentation/home/HomeScreen.kt`). */
    fun describe(file: File): String {
        val root = sourceRoots.first { file.canonicalPath.startsWith(it.canonicalPath + File.separator) }
        val module = moduleDirs.first { root.canonicalPath.startsWith(it.canonicalPath + File.separator) }
        return "${module.name}/${file.relativeTo(root).invariantSeparatorsPath}"
    }
}
