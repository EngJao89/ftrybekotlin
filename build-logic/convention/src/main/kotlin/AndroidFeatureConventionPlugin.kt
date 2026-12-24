import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/**
 * `ftrybe.android.feature` (FTR-28): módulo `feature-*`. Além do Compose, traz as dependências permitidas a
 * uma feature: `core-common`, `core-ui`, `core-designsystem`, Koin, lifecycle e corrotinas.
 *
 * Features NÃO dependem umas das outras (verificado por `ModuleDependencyRulesTest`): o que for
 * compartilhado vai para um módulo `core-*` e a composição acontece no `:app`.
 */
class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(AndroidLibraryComposeConventionPlugin::class.java)

        dependencies {
            add("implementation", project(":core-common"))
            add("implementation", project(":core-ui"))
            add("implementation", project(":core-designsystem"))

            add("implementation", platform(lib("koin-bom")))
            add("implementation", lib("koin-core"))
            add("implementation", lib("koin-android"))
            add("implementation", lib("koin-compose"))
            add("implementation", lib("koin-compose-viewmodel"))

            add("implementation", lib("androidx-lifecycle-runtime-compose"))
            add("implementation", lib("androidx-lifecycle-viewmodel-ktx"))
            add("implementation", lib("androidx-lifecycle-viewmodel-compose"))
            add("implementation", lib("kotlinx-coroutines-android"))
        }
    }
}
