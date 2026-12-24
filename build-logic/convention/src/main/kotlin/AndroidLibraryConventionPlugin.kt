import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/**
 * `ftrybe.android.library` (FTR-28): base de todo módulo `core-*`/`feature-*`.
 * Aplica o plugin de biblioteca Android, ktlint e Kover (cobertura agregada no `:app`), a configuração
 * comum de SDK/Java e as dependências de teste unitário.
 */
class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.library")
        pluginManager.apply("org.jlleitschuh.gradle.ktlint")
        pluginManager.apply("org.jetbrains.kotlinx.kover")

        extensions.configure<LibraryExtension> { configureAndroidLibrary(this) }

        dependencies {
            add("testImplementation", lib("junit"))
            add("testImplementation", lib("kotlinx-coroutines-test"))
            add("testImplementation", lib("mockk"))
            add("testImplementation", lib("turbine"))
            // MainDispatcherRule compartilhada; o próprio :core-testing não depende de si mesmo.
            if (path != ":core-testing") add("testImplementation", project(":core-testing"))
        }
    }
}
