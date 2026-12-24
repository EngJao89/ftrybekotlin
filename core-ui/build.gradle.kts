plugins {
    id("ftrybe.android.library.compose")
}

android {
    namespace = "br.com.ftrybe.core.ui"
}

dependencies {
    implementation(project(":core-designsystem"))

    // Expostos na API: BaseViewModel estende ViewModel e publica StateFlow/Flow.
    api(libs.androidx.lifecycle.viewmodel.ktx)
    api(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
}
