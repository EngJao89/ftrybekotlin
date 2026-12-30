package br.com.ftrybe.architecture

import java.io.File

/**
 * Acesso aos fontes de produção do `:app`.
 *
 * Os testes de arquitetura rodam com o diretório de trabalho em `app/`. [file] e [layer] procuram o
 * caminho relativo ao pacote `br.com.ftrybe`.
 *
 * O pacote `core/designsystem` entra na varredura; as regras de uso de Material 3 ficam em
 * `DesignSystemUsageRulesTest`, que ignora esse pacote de propósito (ele É o design system).
 */
internal object ProjectSources {
    private const val PACKAGE_PATH = "src/main/java/br/com/ftrybe"

    val rootDir = File("..")

    /** Diretório do módulo Gradle com código de produção. */
    val moduleDirs: List<File> by lazy { listOf(File(".")) }

    /** Raiz do pacote `br.com.ftrybe`. */
    val sourceRoots: List<File> by lazy { moduleDirs.map { File(it, PACKAGE_PATH) } }

    fun kotlinSources(): List<File> = sourceRoots.flatMap { root ->
        root.walkTopDown().filter { it.extension == "kt" }.toList()
    }

    /** Arquivos `.kt` de uma camada/pacote (ex.: `domain`, `data/security/biometric`). */
    fun layer(path: String): List<File> = sourceRoots.map { File(it, path) }.filter { it.isDirectory }
        .flatMap { dir -> dir.walkTopDown().filter { it.extension == "kt" }.toList() }

    /** Localiza um arquivo pelo caminho relativo ao pacote; falha se não existir. */
    fun file(relativePath: String): File {
        val found = sourceRoots.map { File(it, relativePath) }.filter { it.isFile }
        check(found.size == 1) { "Esperado exatamente 1 arquivo para '$relativePath', encontrados: $found" }
        return found.single()
    }

    /** Caminho relativo ao pacote, para mensagens de erro (ex.: `presentation/home/HomeScreen.kt`). */
    fun describe(file: File): String {
        val root = sourceRoots.first { file.canonicalPath.startsWith(it.canonicalPath + File.separator) }
        return file.relativeTo(root).invariantSeparatorsPath
    }
}
