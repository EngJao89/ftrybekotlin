pluginManagement {
    // Convention plugins (ftrybe.android.library, ftrybe.android.library.compose).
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

// Projeto de módulo único (`:app`). Camadas e isolamento de SDKs em README ("Arquitetura").
include(":app")
