pluginManagement {
    // Convention plugins (ftrybe.android.library, ftrybe.android.library.compose, ftrybe.android.feature).
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        // Espelho do Maven Central no Google Cloud antes do Maven Central oficial: evita falhas por
        // rate limit (403/429) nos IPs compartilhados dos runners do GitHub Actions, mantendo o
        // Maven Central por último apenas como fallback para artefatos recém-publicados.
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        gradlePluginPortal()
        mavenCentral {
            allowInsecureContinueWhenDisabled.set(true)
        }
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral {
            allowInsecureContinueWhenDisabled.set(true)
        }
    }
}

rootProject.name = "ftrybe-kotlin"

// Modularização (FTR-28): app → feature-* → core-*. Regras em README ("Arquitetura modular").
include(":app")

// Núcleo compartilhado
include(":core-common")
include(":core-data")
include(":core-designsystem")
include(":core-network")
include(":core-testing")
include(":core-ui")

// Funcionalidades (não dependem umas das outras)
include(":feature-antifraud")
include(":feature-explore")
include(":feature-home")
include(":feature-profile")
include(":feature-security")
include(":feature-welcome")
