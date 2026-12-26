plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.sentry.android.gradle)
    alias(libs.plugins.ktlint.gradle)
    alias(libs.plugins.kover)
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

/**
 * DSN do Sentry (FTR-47). Fornecido por `-Pftrybe.sentry.dsn=...`, `~/.gradle/gradle.properties` ou
 * pela variável de ambiente `SENTRY_DSN`. Vazio = crash reporting desativado (ver README).
 */
val sentryDsn: String = (
    providers.gradleProperty("ftrybe.sentry.dsn")
        .orElse(providers.environmentVariable("SENTRY_DSN"))
        .orElse("")
    ).get().trim()

/**
 * Play Integrity API (FTR-44). Número do projeto do Google Cloud vinculado ao app no Play Console e endpoint
 * HTTPS do backend que emite nonces. Fornecidos por `-Pftrybe.playIntegrity.cloudProjectNumber=...` /
 * `-Pftrybe.playIntegrity.nonceUrl=...` ou pelas variáveis de ambiente `PLAY_INTEGRITY_CLOUD_PROJECT_NUMBER` /
 * `PLAY_INTEGRITY_NONCE_URL`. Vazios = atestação desligada (o servidor recebe `not_configured`; ver
 * `docs/security/PLAY_INTEGRITY.md`).
 */
val playIntegrityCloudProjectNumber: Long = (
    providers.gradleProperty("ftrybe.playIntegrity.cloudProjectNumber")
        .orElse(providers.environmentVariable("PLAY_INTEGRITY_CLOUD_PROJECT_NUMBER"))
        .orElse("0")
    ).get().trim().ifEmpty { "0" }.toLong()
val playIntegrityNonceUrl: String = (
    providers.gradleProperty("ftrybe.playIntegrity.nonceUrl")
        .orElse(providers.environmentVariable("PLAY_INTEGRITY_NONCE_URL"))
        .orElse("")
    ).get().trim()

/**
 * Versionamento (FTR-36). No CI de release, o workflow deriva estes valores da tag `vMAJOR.MINOR.PATCH`
 * e os passa por `-Pftrybe.versionName=...`/`-Pftrybe.versionCode=...` (ou pelas variáveis de ambiente
 * `FTRYBE_VERSION_NAME`/`FTRYBE_VERSION_CODE`). Sem eles, builds locais usam 1.0 / 1.
 */
val appVersionName: String = (
    providers.gradleProperty("ftrybe.versionName")
        .orElse(providers.environmentVariable("FTRYBE_VERSION_NAME"))
        .orElse("1.0")
    ).get().trim()
val appVersionCode: Int = (
    providers.gradleProperty("ftrybe.versionCode")
        .orElse(providers.environmentVariable("FTRYBE_VERSION_CODE"))
        .orElse("1")
    ).get().trim().toInt()

/**
 * Assinatura do release (FTR-36). O keystore NUNCA é versionado: o CI o decodifica de um secret para um
 * arquivo temporário e informa o caminho/credenciais por variáveis de ambiente. Sem elas, o release
 * continua sendo gerado sem assinatura (builds locais e de PR).
 */
val releaseKeystorePath: String? = providers.environmentVariable("FTRYBE_KEYSTORE_PATH").orNull
val releaseKeystorePassword: String? = providers.environmentVariable("FTRYBE_KEYSTORE_PASSWORD").orNull
val releaseKeyAlias: String? = providers.environmentVariable("FTRYBE_KEY_ALIAS").orNull
val releaseKeyPassword: String? = providers.environmentVariable("FTRYBE_KEY_PASSWORD").orNull
val hasReleaseSigning: Boolean = listOf(
    releaseKeystorePath,
    releaseKeystorePassword,
    releaseKeyAlias,
    releaseKeyPassword,
).all { !it.isNullOrBlank() }

android {
    namespace = "br.com.ftrybe"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "br.com.ftrybe"
        minSdk = 26
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "EXPECTED_SIGNING_SHA256", "\"$expectedSigningSha256\"")
        buildConfigField("String", "SENTRY_DSN", "\"$sentryDsn\"")
        buildConfigField("long", "PLAY_INTEGRITY_CLOUD_PROJECT_NUMBER", "${playIntegrityCloudProjectNumber}L")
        buildConfigField("String", "PLAY_INTEGRITY_NONCE_URL", "\"$playIntegrityNonceUrl\"")
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseKeystorePath!!)
                storePassword = releaseKeystorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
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
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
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

// Crash reporting (FTR-47): o plugin só envia o mapping do R8 ao Sentry quando há SENTRY_AUTH_TOKEN
// (nunca versionar o token). A instrumentação automática e a instalação do SDK ficam desligadas: o
// SDK é declarado em `dependencies` e a inicialização é manual (SentryCrashReporter).
val sentryAuthToken: String? = providers.environmentVariable("SENTRY_AUTH_TOKEN").orNull
sentry {
    org.set("grave-solutions")
    projectName.set("ftrybe-android")
    authToken.set(sentryAuthToken)
    includeProguardMapping.set(true)
    autoUploadProguardMapping.set(!sentryAuthToken.isNullOrBlank())
    includeSourceContext.set(false)
    autoInstallation.enabled.set(false)
    tracingInstrumentation.enabled.set(false)
    telemetry.set(false)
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

// Módulos `core-*` e `feature-*` (FTR-28). Os testes de arquitetura do `:app` varrem os fontes de todos eles.
val libraryModuleDirs: List<File> = rootDir.listFiles { file ->
    file.isDirectory && (file.name.startsWith("core-") || file.name.startsWith("feature-"))
}.orEmpty().sortedBy { it.name }

// Os testes de arquitetura/hardening leem estes arquivos em runtime; declará-los como inputs evita
// que o Gradle reaproveite um resultado de teste antigo (UP-TO-DATE/cache) após alterá-los.
tasks.withType<Test>().configureEach {
    inputs.dir("src/main").withPathSensitivity(PathSensitivity.RELATIVE)
    libraryModuleDirs.forEach { module ->
        inputs.dir(module.resolve("src/main")).withPathSensitivity(PathSensitivity.RELATIVE)
        inputs.file(module.resolve("build.gradle.kts")).withPathSensitivity(PathSensitivity.RELATIVE)
    }
    // ModuleDependencyRulesTest (FTR-28) lê a lista de módulos e os convention plugins.
    inputs.file("../settings.gradle.kts").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir("../build-logic/convention/src").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.file("build.gradle.kts").withPathSensitivity(PathSensitivity.RELATIVE)
    // SecurityGuidelinesRulesTest (FTR-40) lê o mapa MASVS, os checklists e os workflows.
    inputs.dir("../docs/security").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir("../.github").withPathSensitivity(PathSensitivity.RELATIVE)
}

/**
 * Cobertura dos testes unitários (FTR-34). O piso de 70% vale para as camadas `domain` e `presentation`;
 * composables (telas, previews) ficam de fora porque são cobertos pelos testes de UI em `androidTest`.
 * Relatório: `./gradlew koverHtmlReportDebug`; verificação: `./gradlew koverVerifyDebug` (roda no CI).
 * O relatório é agregado entre os módulos `core-*`/`feature-*` (`kover(project(...))` em `dependencies`, FTR-28).
 */
kover {
    reports {
        filters {
            includes {
                packages("br.com.ftrybe.domain", "br.com.ftrybe.presentation")
            }
            excludes {
                annotatedBy("androidx.compose.runtime.Composable")
                classes("*ComposableSingletons*")
            }
        }
        verify {
            rule("Cobertura mínima de domain e presentation") {
                minBound(70)
            }
        }
    }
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
    // Núcleo compartilhado (FTR-28)
    implementation(project(":core-common"))
    implementation(project(":core-data"))
    implementation(project(":core-network"))
    implementation(project(":core-ui"))
    // Design system (FTR-29): tokens, tema e componentes Compose reutilizáveis.
    implementation(project(":core-designsystem"))

    // Funcionalidades (FTR-28): o :app só as compõe (navegação + Koin); elas não se conhecem.
    implementation(project(":feature-antifraud"))
    implementation(project(":feature-explore"))
    implementation(project(":feature-home"))
    implementation(project(":feature-profile"))
    implementation(project(":feature-security"))
    implementation(project(":feature-welcome"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)

    // FragmentActivity: o BiometricPrompt (FTR-41) é hospedado por fragmentos.
    implementation(libs.androidx.fragment)

    // Injeção de dependência (Koin)
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.core)
    implementation(libs.koin.android)

    // Cobertura agregada (Kover, FTR-34): o relatório e a verificação do :app incluem todos os módulos.
    listOf(
        ":core-common", ":core-data", ":core-network", ":core-ui",
        ":feature-antifraud", ":feature-explore", ":feature-home", ":feature-profile",
        ":feature-security", ":feature-welcome",
    ).forEach { kover(project(it)) }

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.navigation.testing)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
