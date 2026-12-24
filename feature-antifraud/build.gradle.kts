plugins {
    id("ftrybe.android.feature")
}

android {
    namespace = "br.com.ftrybe.feature.antifraud"
}

dependencies {
    // Casos de uso de consentimento (domain/antifraud).
    implementation(project(":core-network"))

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
}
