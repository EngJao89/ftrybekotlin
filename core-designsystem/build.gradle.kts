plugins {
    id("ftrybe.android.library.compose")
}

android {
    namespace = "br.com.ftrybe.core.designsystem"
}

// Os testes de regras do design system leem os fontes em runtime.
tasks.withType<Test>().configureEach {
    inputs.dir("src/main").withPathSensitivity(PathSensitivity.RELATIVE)
}

dependencies {
    // Expostos na API pública dos componentes (Modifier, ImageVector, TextStyle, ColorScheme...).
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.ui)
    api(libs.androidx.compose.ui.graphics)
    api(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
