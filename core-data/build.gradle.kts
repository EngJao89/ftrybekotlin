plugins {
    id("ftrybe.android.library")
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "br.com.ftrybe.core.data"
}

dependencies {
    implementation(project(":core-common"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    // Dados locais criptografados (DataStore + Keystore) e biometria (FTR-41/FTR-42)
    implementation(libs.androidx.datastore)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.fragment)

    implementation(platform(libs.koin.bom))
    implementation(libs.koin.core)
    implementation(libs.koin.android)
}
