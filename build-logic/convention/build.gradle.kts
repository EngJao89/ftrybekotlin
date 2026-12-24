plugins {
    `kotlin-dsl`
}

group = "br.com.ftrybe.buildlogic"

dependencies {
    // compileOnly: o plugin do Android é carregado pelo build principal (plugins { ... apply false }),
    // evitando duas cópias no classpath.
    compileOnly(libs.android.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("androidLibrary") {
            id = "ftrybe.android.library"
            implementationClass = "AndroidLibraryConventionPlugin"
        }
        register("androidLibraryCompose") {
            id = "ftrybe.android.library.compose"
            implementationClass = "AndroidLibraryComposeConventionPlugin"
        }
        register("androidFeature") {
            id = "ftrybe.android.feature"
            implementationClass = "AndroidFeatureConventionPlugin"
        }
    }
}
