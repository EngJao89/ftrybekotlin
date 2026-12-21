plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

/**
 * SHA-256 do(s) certificado(s) de assinatura esperado(s) do APK (separados por vírgula).
 * Fornecido por `-Pftrybe.signing.sha256=...`, `~/.gradle/gradle.properties` ou pela variável de
 * ambiente `FTRYBE_SIGNING_SHA256`. Vazio = verificação de assinatura desativada (ver README).
 */
val expectedSigningSha256: String = (
    providers.gradleProperty("ftrybe.signing.sha256")
        .orElse(providers.environmentVariable("FTRYBE_SIGNING_SHA256"))
        .orElse("")
    ).get().trim()

android {
    namespace = "br.com.ftrybe"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "br.com.ftrybe"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "EXPECTED_SIGNING_SHA256", "\"$expectedSigningSha256\"")
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            isDebuggable = true
        }
        release {
            // Hardening (FTR-45): não relaxe nada disso sem atualizar README/SecurityHardeningRulesTest.
            isDebuggable = false
            // R8 ativo para TODO o código, inclusive o do app (não restringir com packageScope).
            // Regras de keep em src/main/keepRules/rules.keep.
            optimization {
                enable = true
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        buildConfig = true
        compose = true
    }
}

val isReleaseBuildRequested = gradle.startParameter.taskNames.any {
    it.contains("release", ignoreCase = true)
}
if (isReleaseBuildRequested && expectedSigningSha256.isEmpty()) {
    logger.warn(
        "FTrybe: ftrybe.signing.sha256 não configurado; a verificação de assinatura do APK ficará " +
            "desativada neste build. Configure-o nos builds de release (ver README).",
    )
}

// Os testes de arquitetura/hardening leem estes arquivos em runtime; declará-los como inputs evita
// que o Gradle reaproveite um resultado de teste antigo (UP-TO-DATE/cache) após alterá-los.
tasks.withType<Test>().configureEach {
    inputs.dir("src/main").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir("../core-designsystem/src/main").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.file("build.gradle.kts").withPathSensitivity(PathSensitivity.RELATIVE)
}

/**
 * Garante que o build release foi realmente ofuscado: o código do app (`br.com.ftrybe`) precisa
 * aparecer renomeado no `mapping.txt` do R8. Roda automaticamente após `assembleRelease`.
 */
abstract class VerifyReleaseObfuscation : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val mappingFile: RegularFileProperty

    @TaskAction
    fun verify() {
        val mapping = mappingFile.get().asFile
        val classLine = Regex("""^(br\.com\.ftrybe\.\S+) -> (\S+):$""")
        val appClasses = mapping.useLines { lines ->
            lines.mapNotNull { classLine.matchEntire(it)?.destructured }.toList()
        }
        val renamed = appClasses.count { (original, obfuscated) -> original != obfuscated }
        if (appClasses.isEmpty() || renamed * 2 < appClasses.size) {
            throw GradleException(
                "Release não está ofuscado: $renamed de ${appClasses.size} classes de br.com.ftrybe " +
                    "foram renomeadas pelo R8 (mínimo: 50%). Verifique optimization/keepRules em " +
                    "app/build.gradle.kts e app/src/main/keepRules/rules.keep.",
            )
        }
        logger.lifecycle("Ofuscação verificada: $renamed de ${appClasses.size} classes do app renomeadas.")
    }
}

val verifyReleaseObfuscation = tasks.register<VerifyReleaseObfuscation>("verifyReleaseObfuscation") {
    group = "verification"
    description = "Verifica que o build release do app foi ofuscado pelo R8."
    mappingFile.set(layout.buildDirectory.file("outputs/mapping/release/mapping.txt"))
    dependsOn("minifyReleaseWithR8")
}

tasks.matching { it.name == "assembleRelease" || it.name == "bundleRelease" }.configureEach {
    finalizedBy(verifyReleaseObfuscation)
}

dependencies {
    // Design system (FTR-29): tokens, tema e componentes Compose reutilizáveis.
    implementation(project(":core-designsystem"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    // Dados locais criptografados (DataStore + Keystore) e rede restrita a TLS 1.2+ (FTR-42)
    implementation(libs.androidx.datastore)
    implementation(libs.okhttp)

    // Injeção de dependência (Koin)
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.core)
    implementation(libs.koin.android)
    implementation(libs.koin.compose)
    implementation(libs.koin.compose.viewmodel)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.navigation.testing)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}