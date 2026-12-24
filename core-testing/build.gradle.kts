plugins {
    id("ftrybe.android.library")
}

android {
    namespace = "br.com.ftrybe.core.testing"
}

// Utilitários de teste compartilhados (apenas `testImplementation` dos demais módulos).
dependencies {
    api(libs.junit)
    api(libs.kotlinx.coroutines.test)
}
