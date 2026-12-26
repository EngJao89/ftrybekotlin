plugins {
    id("ftrybe.android.library")
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "br.com.ftrybe.core.network"
}

dependencies {
    implementation(project(":core-common"))
    // Contratos de armazenamento seguro e de integridade do aparelho usados pelo antifraude.
    implementation(project(":core-data"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp)
    // Atestação de app/aparelho (FTR-44): o token é validado só no servidor.
    implementation(libs.play.integrity)

    implementation(platform(libs.koin.bom))
    implementation(libs.koin.core)
    implementation(libs.koin.android)
}
