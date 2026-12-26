plugins {
    id("ftrybe.android.feature")
}

android {
    namespace = "br.com.ftrybe.feature.security"
}

dependencies {
    // Contrato de integridade do aparelho (domain/security).
    implementation(project(":core-data"))
    // Decisão de integridade do servidor (domain/integrity, FTR-44).
    implementation(project(":core-network"))
}
