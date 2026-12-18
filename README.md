# FTrybe – Android

App Android do FTrybe, escrito em Kotlin com Jetpack Compose.

## Requisitos

- Android Studio (versão recente com suporte ao AGP 9.x)
- JDK 11+ (o Gradle usa o toolchain resolver para baixar, se necessário)
- Android SDK com `compileSdk 37`

## Configuração do projeto

| Item | Valor |
| --- | --- |
| Package / applicationId | `br.com.ftrybe` |
| minSdk | 26 |
| targetSdk / compileSdk | 37 |
| UI | Jetpack Compose (Material 3) |
| Build | Gradle Kotlin DSL + version catalog (`gradle/libs.versions.toml`) |

### Build types

- `debug`: applicationId com sufixo `.debug`, debuggable.
- `release`: otimizado (R8), não debuggable.

Não há product flavors por enquanto; serão adicionados se necessário.

## Como rodar

```bash
./gradlew assembleDebug        # gera o APK de debug
./gradlew installDebug         # instala em emulador/dispositivo conectado
./gradlew test                 # testes unitários
```

Ou abra o projeto no Android Studio e execute a configuração `app`.

## Fluxo de branches

- `main`: código estável.
- `develop`: integração das features.
- Branches de trabalho saem de `develop` (ex.: `chore/project-setup`).

## Firebase / Play Console

Ainda não utilizados. Quando forem adotados, o registro do app deve usar o
applicationId `br.com.ftrybe` (e `br.com.ftrybe.debug` para debug).
