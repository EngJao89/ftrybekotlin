plugins {
    id("ftrybe.android.library")
}

android {
    namespace = "br.com.ftrybe.core.common"
}

dependencies {
    // Logs estruturados e crash reporting (FTR-47): o Sentry fica isolado neste módulo.
    implementation(libs.sentry.android)
    implementation(libs.kotlinx.coroutines.android)

    implementation(platform(libs.koin.bom))
    implementation(libs.koin.core)
}
