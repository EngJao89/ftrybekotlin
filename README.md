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

## Arquitetura

MVVM + Clean Architecture em um único módulo, separada por pacotes em `br.com.ftrybe`:

```
br.com.ftrybe
├── domain/                 # Kotlin puro (sem Android, sem data)
│   ├── model/              # Entidades de domínio
│   ├── repository/         # Interfaces (contratos) dos repositórios
│   └── usecase/            # Casos de uso
├── data/                   # Implementa os contratos do domain
│   ├── datasource/         # Fontes de dados (local/remota)
│   ├── model/              # DTOs/entidades + mappers para o domain
│   └── repository/         # Implementações dos repositórios
├── presentation/           # UI (Compose) + ViewModels
│   ├── base/               # BaseViewModel, UiState, UiEvent, UiEffect
│   └── <feature>/          # Screen, ViewModel e contrato (State/Event/Effect)
├── di/                     # Módulos do Koin
├── FTrybeApplication.kt    # Inicializa o Koin
└── MainActivity.kt
```

### Regra de dependência

`presentation → domain ← data`

- `domain` não depende de Android, `data`, `presentation` nem do Koin.
- `data` e `presentation` dependem de `domain`, mas não entre si.
- A regra é verificada pelo teste `DomainDependencyRulesTest`.

### Fluxo (MVVM unidirecional)

`Screen` → `onEvent(UiEvent)` → `ViewModel` → `UseCase` → `Repository` (interface) → `RepositoryImpl` → `DataSource`.
O `ViewModel` expõe `uiState: StateFlow<UiState>` e `effects: Flow<UiEffect>` (eventos únicos, como snackbar).

### Injeção de dependência

Koin (sem geração de código), módulos em `di/AppModules.kt`: `coreModule`, `dataModule`,
`domainModule` e `presentationModule`.

### Feature de exemplo: `welcome`

Referência ponta a ponta para novas features: `GetWelcomeMessageUseCase`, `WelcomeRepository`/`WelcomeRepositoryImpl`,
`LocalWelcomeDataSource` e `WelcomeViewModel` (`WelcomeUiState`, `WelcomeUiEvent`, `WelcomeUiEffect`).

### Como criar uma nova feature

1. `domain`: modelo, interface do repositório e use case.
2. `data`: DTO + mapper, data source e implementação do repositório.
3. `presentation/<feature>`: contrato (State/Event/Effect), ViewModel estendendo `BaseViewModel` e Screen.
4. `di`: registrar as dependências nos módulos.

## Tema e navegação (Compose)

- **Tema (`ui/theme`)**: `FTrybeTheme` em Material 3 com paletas clara e escura dedicadas e suporte opcional a `dynamicColor` (Android 12+).
- **Navegação (`presentation/navigation`)**: `FTrybeNavHost` com `Navigation Compose` e rotas tipadas `@Serializable` (`AppRoute.Home`, `AppRoute.Explore`, `AppRoute.Profile`).
- **Activity única**: `MainActivity` (`launchMode="singleTop"`) hospeda `MainRoute`, que preserva o estado de cada aba (`saveState` / `restoreState`) e encaminha novos intents ao `NavHostController`.
- **Deep links básicos**: `ftrybe://home`, `ftrybe://explore` e `ftrybe://profile` declarados no `AndroidManifest.xml` e no `FTrybeNavHost`.

## Telas principais (Compose)

Navegação por `NavigationBar` em `presentation/main/MainScreen.kt` integrada ao `FTrybeNavHost`, com três telas:
`home` (destaques), `explore` (categorias) e `profile` (perfil do usuário).

- Cada tela tem `Route` (liga ao ViewModel via Koin) e `Screen` stateless (state hoisting: recebe `state` e `onEvent`).
- Estado de conteúdo modelado por `LoadState` (`Loading`, `Error`, `Success`); o estado vazio é derivado de `Success`
  e os três são renderizados por `LoadStateContent` (`presentation/components`).
- Cada `Screen` tem `@Preview` para loading, erro, vazio e conteúdo.
- Acessibilidade: textos de estado, `contentDescription` no avatar/loading, títulos marcados como `heading` e
  botões com área de toque mínima de 48dp. Strings em `res/values/strings.xml`.
- Os dados vêm de data sources locais em memória até existir uma API real.
