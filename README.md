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
./gradlew koverHtmlReportDebug # relatório de cobertura (app/build/reports/kover/htmlDebug); `koverVerifyDebug` aplica o mínimo
./gradlew connectedDebugAndroidTest   # testes de UI (Compose) em emulador/dispositivo conectado
./gradlew ktlintCheck          # estilo de código (ktlint); `ktlintFormat` corrige automaticamente
./gradlew lint                 # Android Lint
```

Ou abra o projeto no Android Studio e execute a configuração `app`.

## Testes unitários (ViewModels e UseCases)

Ficam em `app/src/test` espelhando `domain`, `data`, `presentation` e `core` (os de arquitetura em `app/src/test/.../architecture`). Rodam na JVM, sem emulador. Stack: JUnit 4, MockK, Turbine e `kotlinx-coroutines-test`.

- **UseCases** (`domain/usecase/*Test`, `domain/security/EvaluateDeviceIntegrityUseCaseTest`): repositórios
  mockados com MockK (`coEvery`/`coVerify`), cobrindo sucesso, erro e casos de borda (lista vazia, sem cache,
  cancelamento).
- **ViewModels** (`presentation/*/*ViewModelTest`): use cases reais sobre fakes de repositório
  (`testing/Fakes.kt`, dados sintéticos em `TestData`). Estados e efeitos são observados com Turbine
  (`uiState.test { awaitItem() }`, `effects.test { ... }`), incluindo os intermediários (`Loading`).
- **`MainDispatcherRule`** (`app/src/test/.../testing/MainDispatcherRule.kt`): troca `Dispatchers.Main` por um
  `StandardTestDispatcher`. Use com `@get:Rule` em todo teste de ViewModel; dentro de `runTest`, avance as
  corrotinas com `advanceUntilIdle()` ou suspendendo em `awaitItem()`.
- **Cobertura** (Kover): mínimo de 70% de linhas em `domain` e `presentation`, verificado por
  `koverVerifyDebug` no CI. Composables ficam de fora (são cobertos pelos testes de UI). Ao criar um
  ViewModel ou UseCase, crie o teste correspondente seguindo os existentes.

## Testes de UI (Compose Testing)

Os testes instrumentados do app ficam em `app/src/androidTest` e usam `ComposeTestRule` (`ui-test-junit4`):

- **Telas isoladas** (`HomeScreenTest`, `ExploreScreenTest`, `ProfileScreenTest`, `DeviceIntegrityWarningTest`):
  renderizam a tela sem estado com cada `LoadState` (loading, sucesso, vazio, erro + retry).
- **Fluxos ponta a ponta** (`MainFlowTest`, `FTrybeNavigationTest`): navegação entre abas, listagem, erro com
  nova tentativa e aviso de integridade, com ViewModels/use cases reais.
- **Injeção de fakes**: o app usa Koin (não Hilt), então `KoinTestRule` reinicia o Koin com repositórios fake
  (`testing/TestFakes.kt`), sem rede, Keystore ou DataStore. Os dados são sintéticos; nunca use dados reais.
- **`testTag`s**: identificadores estáveis centralizados em `presentation/components/TestTags.kt`. Prefira-os
  a textos para evitar testes frágeis; tags nunca carregam dados do usuário.
- **CI**: o job `ui-tests` de `.github/workflows/android-ci.yml` roda `connectedDebugAndroidTest` em um
  emulador (API 34, animações desativadas).

O app ainda não tem tela de login; quando existir, cubra o fluxo em `MainFlowTest`.

## Fluxo de branches

- `main`: código estável.
- `develop`: integração das features.
- Branches de trabalho saem de `develop` (ex.: `chore/project-setup`).

## Pipeline CI/CD

Implementado em FTR-36 com GitHub Actions (`.github/workflows`).

| Workflow | Gatilho | O que faz |
| --- | --- | --- |
| `android-ci.yml` (job `build`) | PR e push em `main`/`develop` | `ktlintCheck`, `lint`, `test` (inclui `SecurityHardeningRulesTest`) e `assembleRelease` (com `verifyReleaseObfuscation`). Usa cache do Gradle e publica relatórios e o `mapping.txt` do R8 como artefatos |
| `enforce-main-source.yml` | PR para `main` | Só aceita PRs vindos de `develop` |
| `release.yml` | Tag `vMAJOR.MINOR.PATCH[-sufixo]` | Valida (ktlint, lint, testes), gera APK e AAB **assinados**, confere a assinatura e distribui para teste interno |

**Merge só com pipeline verde:** em *Settings > Branches* (ou *Rulesets*) de `main` e `develop`, ative
*Require status checks to pass before merging* e marque o check `build` (e `only-from-develop` em `main`).

### Versionamento por tag

`git tag v1.2.3 && git push origin v1.2.3` gera `versionName = 1.2.3` e
`versionCode = MAJOR*10000 + MINOR*100 + PATCH` (`10203`); MINOR e PATCH vão até 99. Sufixos (`v1.2.3-rc1`) entram
no `versionName` e mantêm o mesmo `versionCode`. Localmente, sem tag, o app usa `1.0` / `1`
(sobrescreva com `-Pftrybe.versionName=... -Pftrybe.versionCode=...`).

### Assinatura (keystore fora do repositório)

O keystore nunca é versionado (`*.jks`/`*.keystore` estão no `.gitignore`). O `release.yml` o decodifica de um secret
para um arquivo temporário (apagado ao final) e o `app/build.gradle.kts` só assina o release quando as variáveis
`FTRYBE_KEYSTORE_PATH`, `FTRYBE_KEYSTORE_PASSWORD`, `FTRYBE_KEY_ALIAS` e `FTRYBE_KEY_PASSWORD` existem; sem elas
(builds locais e de PR) o release sai sem assinatura. O SHA-256 do certificado é lido do keystore no CI e passado a
`FTRYBE_SIGNING_SHA256`, ativando a verificação de assinatura em runtime (ver "Assinatura esperada do APK").

```bash
base64 -w0 release.jks   # valor do secret ANDROID_KEYSTORE_BASE64
```

### Configuração no GitHub (Settings > Secrets and variables > Actions)

| Nome | Tipo | Uso |
| --- | --- | --- |
| `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD` | Secrets | Assinatura do release |
| `SENTRY_DSN`, `SENTRY_AUTH_TOKEN` | Secrets (opcionais) | Crash reporting e upload do mapping do R8 |
| `FIREBASE_SERVICE_ACCOUNT_JSON` | Secret | Conta de serviço (papel *Firebase App Distribution Admin*) |
| `FIREBASE_APP_ID` | Variable | ID do app no Firebase (`br.com.ftrybe`). Vazio = pula o App Distribution; Performance também exige API key e Project ID |
| `FIREBASE_API_KEY` | Secret (opcional) | API key do Firebase Performance (FTR-48). Sem ela (e sem Project ID) a coleta fica desligada |
| `FIREBASE_PROJECT_ID` | Variable (opcional) | Project ID do Firebase Performance (FTR-48) |
| `FIREBASE_TESTER_GROUPS` | Variable (opcional) | Grupos de testers (padrão `internal-testers`) |
| `PLAY_INTERNAL_ENABLED` (`true`) e `PLAY_SERVICE_ACCOUNT_JSON` | Variable e Secret (opcionais) | Publica o AAB na trilha interna do Play Console |
| `FTRYBE_SIGNING_SHA256` | Variable (opcional) | Usada só no CI de PR (`android-ci.yml`) |
| `PLAY_INTEGRITY_CLOUD_PROJECT_NUMBER`, `PLAY_INTEGRITY_NONCE_URL` | Variables (opcionais) | Atestação Play Integrity no release (ver "Play Integrity API"). Vazias = desligada |

O app deve ser registrado com o applicationId `br.com.ftrybe` (e `br.com.ftrybe.debug` para debug). A primeira
publicação no Play Console precisa ser feita manualmente; o upload automático só funciona depois disso.

## Arquitetura

MVVM + Clean Architecture. O Gradle tem só o `:app`. Telas e infraestrutura ficam nas camadas
compartilhadas (`data`, `domain`, `presentation`, `di`, `core`) — sem recriar essa árvore por feature.

| Camada / pacote | Conteúdo |
| --- | --- |
| `:app` | `MainActivity`, `FTrybeApplication`, navegação, `di/`, manifesto, R8 e as telas (`presentation/home`, `explore`, `profile`, `welcome`, `security`, `antifraud`) com `data`/`domain` compartilhados. Testes de arquitetura |
| `core/logging`, `core/common`, `core/performance` | Logs estruturados e crash reporting (`AppLogger`, Sentry); métricas e traces (`PerformanceMonitoring`, Firebase Performance) |
| `presentation/base`, `presentation/mvi`, `presentation/components` | `BaseViewModel`, `LoadState`, `UiContract`, `LoadStateContent`, `ObserveEffects`, `TestTags` |
| `data/storage`, `data/security`, `domain/auth` | Armazenamento criptografado (`SecureStorage`, DataStore + Keystore), criptografia, integridade do aparelho e cofre biométrico |
| `data/network`, `data/antifraud`, `data/integrity` | `SecureHttpClientFactory` (TLS 1.2+), antifraude (sinais assinados, consentimento, `AntifraudInterceptor`) e Play Integrity |
| `core/designsystem` | `FTrybeTheme`, tokens e componentes Compose `FTrybe*` com previews (ver [Design system](#design-system)) |
| `testing` (só `src/test`) | `MainDispatcherRule` e fakes |

### Regras de estrutura (`ModuleDependencyRulesTest`)

- O Gradle tem só o `:app`. Não recrie módulos `core-*`/`feature-*` nem a árvore `feature/<nome>`.
- SDKs sensíveis ficam isolados no pacote dono: Sentry em `core/logging`, Firebase Performance em `core/performance`, `androidx.biometric` em
  `data/security/biometric`, DataStore em `data/storage` (+ `di/CoreDataModule.kt`), OkHttp e Play
  Integrity em `data/network|antifraud|integrity` (+ `di/CoreNetworkModule.kt`).
- Os módulos Koin (`coreCommonModule`, `coreDataModule`, `coreNetworkModule` e os `...DomainModule`)
  ficam em `di/`, junto de `AppModules.kt`. Os casos de uso ficam em `...DomainModule` para os testes
  de UI trocarem só a infraestrutura por fakes.
- As regras de segurança/arquitetura (`architecture/*RulesTest`) varrem os fontes do `:app`
  (`ProjectSources`); o design system tem `DesignSystemComponentRulesTest`.
- Se uma tela precisar de UI de outra, receba por slot e ligue na navegação. Exemplo: o `ProfileRoute`
  expõe `privacySection`, preenchido pelo `FTrybeNavHost` com o consentimento antifraude.

### Build: convention plugins e version catalog

Versões em `gradle/libs.versions.toml`. O `:app` declara o plugin de application e as dependências
diretamente. `build-logic/convention` ainda registra `ftrybe.android.library` e
`ftrybe.android.library.compose` para um eventual módulo de biblioteca.

O build incremental e o cache de configuração/build ficam ativos (`gradle.properties`).

### Regra de dependência

`presentation → domain ← data`

- `domain` não depende de Android, `data`, `presentation` nem do Koin.
- `data` e `presentation` dependem de `domain`, mas não entre si.
- A regra é verificada pelo teste `DomainDependencyRulesTest`.

### Fluxo (MVVM unidirecional)

`Screen` → `onEvent(UiEvent)` → `ViewModel` → `UseCase` → `Repository` (interface) → `RepositoryImpl` → `DataSource`.
O `ViewModel` expõe `uiState: StateFlow<UiState>` e `effects: Flow<UiEffect>` (eventos únicos, como snackbar).

### MVI (FTR-27)

A avaliação MVVM × MVI está no [ADR-001](docs/architecture/ADR-001-mvi.md). O padrão das features continua
sendo `BaseViewModel`. `BaseMviViewModel` (pacote `presentation/mvi`) entra quando a tela tem
muitos estados e eventos: intenções em `process()`, reducer puro e efeitos de única execução. A POC
funcional é a tela de Perfil.

### Camada de dados assíncrona (FTR-32)

- **Dispatchers injetáveis**: `coreCommonModule` registra `IoDispatcher` (`Dispatchers.IO`), `DefaultDispatcher`
  (`Dispatchers.Default`) e `MainDispatcher` (`Dispatchers.Main`). Fontes de dados usam I/O; repositórios
  mapeiam no Default; o `BiometricPrompt` roda no Main. Nos testes, substitua o dispatcher injetado.
- **Repositórios em Flow**: as interfaces de conteúdo (`HighlightRepository`, `CategoryRepository`,
  `ProfileRepository`, `WelcomeRepository`) expõem `Flow<Result<T>>`. Use cases devolvem o mesmo fluxo;
  o ViewModel coleta com `viewModelScope` (cancelamento estruturado ao sair da tela).
- **Erros e timeout**: `flowResult` aplica `withTimeout` (`DATA_LOAD_TIMEOUT_MS`) e `runCatchingCancellable`.
  Falhas e timeout viram `Result.failure`; `CancellationException` é relançada. `GlobalScope` é proibido
  (`DataLayerRulesTest`).

### Estado e eventos de UI (StateFlow / Channel)

- **Estado**: `uiState` é sempre um `StateFlow` somente leitura (o `MutableStateFlow` é privado no
  `BaseViewModel`); mude-o só com `setState { copy(...) }`. O estado vive no ViewModel e sobrevive à rotação.
  Na UI, colete com `collectAsStateWithLifecycle()`.
- **Efeitos de única execução** (snackbar, navegação): `sendEffect(...)` grava num `Channel` bufferizado
  exposto como `Flow`. Ao contrário de um `SharedFlow` sem replay, o efeito emitido sem coletor (ex.: durante
  a recriação da Activity na rotação) fica guardado e é entregue **uma única vez** ao próximo coletor.
  Na UI, colete com `ObserveEffects(viewModel.effects) { ... }` (`presentation/components`), que só coleta
  com a tela `STARTED`. Não use `LaunchedEffect { effects.collect }` direto.
- **Estado derivado de fluxos frios**: sobrescreva `uiState` com `flow.stateInWhileSubscribed(initial)`, que
  usa `stateIn(viewModelScope, WhileSubscribed(5000), initial)`: o upstream sobrevive à rotação (5s) e para
  quando o app fica em segundo plano. Exemplo: `SecurityViewModel`.
- Testes com Turbine: `BaseViewModelTest` (contrato) e `SecurityViewModelTest` (`stateIn`).

### Injeção de dependência

Koin (sem geração de código). Os módulos de infraestrutura e domínio (`coreCommonModule`,
`coreDataModule(...)`/`coreDataDomainModule`, `coreNetworkModule`/`coreNetworkDomainModule`) e os das
telas ficam em `di/` (`appModules`).

### Feature de exemplo: `welcome`

Referência ponta a ponta: `GetWelcomeMessageUseCase`, `WelcomeRepository`/`WelcomeRepositoryImpl`,
`LocalWelcomeDataSource` e `WelcomeViewModel` (`WelcomeUiState`, `WelcomeUiEvent`, `WelcomeUiEffect`).

### Como criar uma nova tela

1. `domain`: modelo, interface do repositório e use case.
2. `data`: DTO + mapper, data source e implementação do repositório.
3. `presentation/<tela>`: contrato (State/Event/Effect), ViewModel estendendo `BaseViewModel` (ou
   `BaseMviViewModel` se a tela for complexa; ver [ADR-001](docs/architecture/ADR-001-mvi.md)) e Screen
   montada só com componentes de `core/designsystem` e `@FTrybePreviews` (loading, erro, vazio, conteúdo).
   Strings em `app/src/main/res/values/strings.xml` (`br.com.ftrybe.R`).
4. Registre fonte, repositório, use case e ViewModel em `di/AppModules.kt`.
5. Testes em `app/src/test`, espelhando `domain`, `data` e `presentation`. Fakes em `testing/Fakes.kt`.
6. Rota em `AppRoute`/`FTrybeNavHost`. Se precisar de UI de outra tela, receba por parâmetro
   (slot/lambda) preenchido na navegação.

## Tema e navegação (Compose)

- **Tema**: `FTrybeTheme` (`core/designsystem`) em Material 3 com paletas clara e escura dedicadas e suporte opcional a `dynamicColor` (Android 12+).
- **Navegação (`presentation/navigation`)**: `FTrybeNavHost` com `Navigation Compose` e rotas tipadas `@Serializable` (`AppRoute.Home`, `AppRoute.Explore`, `AppRoute.Profile`).
- **Activity única**: `MainActivity` (`launchMode="singleTop"`) hospeda `MainRoute`, que preserva o estado de cada aba (`saveState` / `restoreState`) e encaminha novos intents ao `NavHostController`.
- **Deep links básicos**: `ftrybe://home`, `ftrybe://explore` e `ftrybe://profile` declarados no `AndroidManifest.xml` e no `FTrybeNavHost`.

## Telas principais (Compose)

Navegação por `NavigationBar` em `presentation/main/MainScreen.kt` integrada ao `FTrybeNavHost`, com três telas:
`home` (destaques), `explore` (categorias) e `profile` (perfil do usuário).

- Cada tela tem `Route` (liga ao ViewModel via Koin) e `Screen` stateless (state hoisting: recebe `state` e `onEvent`).
- Estado de conteúdo modelado por `LoadState` (`Loading`, `Error`, `Success`); o estado vazio é derivado de `Success`
  e os três são renderizados por `LoadStateContent` (`presentation/components`) com `FTrybeLoading`,
  `FTrybeErrorState` e `FTrybeEmptyState`.
- Cada `Screen` tem `@FTrybePreviews` para loading, erro, vazio e conteúdo.
- Acessibilidade: textos de estado, `contentDescription` no avatar/loading, títulos marcados como `heading` e
  botões com área de toque mínima de 48dp. Strings em `res/values/strings.xml`.
- Os dados vêm de data sources locais em memória até existir uma API real.

## Design system

Pacote `core/designsystem` (FTR-29): tokens (cores, tipografia, formas, espaçamento, tamanhos), `FTrybeTheme` e
componentes reutilizáveis (`FTrybeButton`, `FTrybeTextField`, `FTrybeCard`, `FTrybeTopBar`, `FTrybeLoading`,
`FTrybeErrorState`, `FTrybeEmptyState`, `FTrybeListItem`, `FTrybeAvatar`, `FTrybeNavigationBar`, `FTrybeScaffold`,
`FTrybeAlertDialog`), todos com `@FTrybePreviews`. Uso, tokens e como criar componentes:
[`docs/DESIGN_SYSTEM.md`](docs/DESIGN_SYSTEM.md).

- As telas usam **apenas** o design system: `DesignSystemUsageRulesTest` proíbe Material 3 direto
  (exceto `Text`/`SnackbarHostState`), `MaterialTheme`, cores e `dp` literais e `@Preview` cru.
- `DesignSystemComponentRulesTest` exige prefixo `FTrybe`, `modifier` e preview em todo componente público.
- A regra `.cursor/rules/design-system.mdc` orienta novos desenvolvimentos nesse padrão.

## Segurança (hardening)

Implementado em FTR-45. Dificulta engenharia reversa e adulteração do app em runtime. As proteções são
**mantidas automaticamente**: `SecurityHardeningRulesTest` (roda em `./gradlew test`) e a task
`verifyReleaseObfuscation` (roda após `assembleRelease`/`bundleRelease`) falham o build se algo for desfeito.

| Proteção | Onde | Como é mantida |
| --- | --- | --- |
| Ofuscação/otimização R8 em **todo** o código do app | `release { optimization { enable = true } }` em `app/build.gradle.kts` + `app/src/main/keepRules/rules.keep` | `verifyReleaseObfuscation` exige ≥ 50% das classes de `br.com.ftrybe` renomeadas no `mapping.txt`; o teste proíbe `packageScope`, `-dontobfuscate`/`-dontshrink`/`-dontoptimize` e `-keep class br.com.ftrybe.** { *; }` |
| `debuggable` desativado e logs removidos em release | `isDebuggable = false`; `AppLogger` (`core/logging`) + `-assumenosideeffects android.util.Log` | O teste proíbe `android.util.Log`, `println`, `System.out` e `printStackTrace` fora do `AppLogger`, e `android:debuggable`/cleartext no manifesto |
| Detecção de root, debugger e emulador (sinais, não decisão única) | `domain/security` + `data/security` | Cada sinal tem um peso (`SecuritySignal`); só a soma define o risco (`DeviceIntegrityReport`). O app só exibe um aviso dispensável com risco `HIGH` |
| Verificação da assinatura do APK | `SignatureDetector` + `BuildConfig.EXPECTED_SIGNING_SHA256` | Sinal `SIGNATURE_MISMATCH` (peso 4) se o certificado diferir do esperado |
| `FLAG_SECURE` em telas sensíveis | `AppRoute.requiresSecureScreen` + `SecureWindow` | Propriedade **sem valor padrão**: o compilador obriga cada nova rota a decidir; `MainRoute` aplica a flag (e, com rota desconhecida, protege por padrão) |
| Backup desativado | `android:allowBackup="false"` | Verificado pelo teste |

### Regras para novos desenvolvimentos

- **Nova tela/rota**: declare `requiresSecureScreen` em `AppRoute` e inclua a rota em `AppRoute.all`. Use `true` para
  dados pessoais, financeiros ou credenciais.
- **Logs**: use `AppLogger`, nunca `Log`/`println`. Não registre dados pessoais, tokens ou senhas.
- **Reflexão/serialização**: se uma classe precisar sobreviver ao R8, adicione uma regra **restrita** em
  `rules.keep` com comentário explicando o motivo. Nunca mantenha pacotes inteiros.
- **Novo sinal de risco**: adicione-o a `SecuritySignal` (com peso baixo se puder gerar falso positivo), implemente/estenda um
  `SignalDetector` em `data/security`, registre-o em `AndroidDeviceIntegrityChecker.create` e cubra com teste.
  Se usar `PackageManager` para outros apps, declare-os em `<queries>` no manifesto.
- **Dependências novas** que usam reflexão: valide o build release (`./gradlew assembleRelease`) e navegue pelo app
  no APK release antes de integrar.
- **Atestação Play Integrity**: o token é validado só no servidor. Não decodifique nem interprete o veredito no app e
  não gere nonce localmente (`PlayIntegrityRulesTest`; ver "Play Integrity API").
- Arquive o `app/build/outputs/mapping/release/mapping.txt` de cada release para desofuscar stack traces.

### Assinatura esperada do APK

A verificação fica desativada enquanto nenhum certificado for configurado (o build de release emite um aviso). Para ativá-la,
informe o SHA-256 do certificado de assinatura (separe vários por vírgula, ex.: chave de upload e chave de assinatura do Play):

```bash
# Obter o SHA-256 de um keystore
keytool -list -v -keystore release.jks -alias <alias> | grep SHA256
# Ou de um APK já assinado
apksigner verify --print-certs app-release.apk | grep SHA-256

# Passar ao build (ou colocar em ~/.gradle/gradle.properties / variável FTRYBE_SIGNING_SHA256)
./gradlew assembleRelease -Pftrybe.signing.sha256=AA:BB:...
```

> Apps distribuídos pela Play Store com Play App Signing são reassinados pelo Google: use o certificado de
> assinatura do app exibido no Play Console. Builds de debug usam a chave de debug local; deixe o valor vazio nelas.

### Diretrizes OWASP MASVS (FTR-40)

O nível de segurança do app é definido pelo [OWASP MASVS v2](https://mas.owasp.org/MASVS/): perfil **L2**
(defesa em profundidade), com os controles de Resiliência (R) e Privacidade (P) acompanhados. Tudo vive em
[`docs/security`](docs/security):

| Documento | Para quê |
| --- | --- |
| [`MASVS.md`](docs/security/MASVS.md) | Perfil escolhido e por quê, mapa de requisitos por categoria (storage, crypto, auth, network, platform, code, resilience, privacy) com status, evidência e lacunas abertas, e os achados aceitos do MobSF |
| [`CHECKLIST_PR.md`](docs/security/CHECKLIST_PR.md) | Checklist de segurança por PR (versão resumida em `.github/pull_request_template.md`, exibida em todo PR) |
| [`CHECKLIST_RELEASE.md`](docs/security/CHECKLIST_RELEASE.md) | Checklist por release, repetido no template para PRs `develop` -> `main` |

- **Análise estática (MobSF)**: o workflow `mobsf.yml` roda em todo PR e em pushes de `main`/`develop`: gera o APK de
  release, analisa num contêiner (imagem fixada por digest), publica o relatório (`mobsf-report`) e um resumo no
  job. O gate usa a variável de repositório `MOBSF_MAX_HIGH`: vazia, só informa; com um número (ex.: `0`),
  reprova se houver mais achados de severidade alta. Para rodar localmente:

  ```bash
  ./gradlew assembleRelease
  docker run -d --name mobsf -p 8000:8000 -e MOBSF_API_KEY=local-key opensecurity/mobile-security-framework-mobsf
  MOBSF_API_KEY=local-key .github/scripts/mobsf-scan.sh app/build/outputs/apk/release/app-release-unsigned.apk mobsf-out
  ```

- **Dependências**: o Dependabot (`.github/dependabot.yml`) abre PRs semanais (Gradle e GitHub Actions) para `develop`.
  As actions vêm num único PR e as atualizações minor/patch do Gradle também. As majors do Gradle chegam separadas.
- **Guardrail**: `SecurityGuidelinesRulesTest` exige que o mapa cubra os 24 controles do MASVS, que as evidências
  citadas existam, que os checklists e o template de PR estejam versionados e linkados e que o MobSF siga no CI.
- **Rotina**: mudou algo de segurança (permissão, rota, dependência, criptografia, rede)? Atualize o controle afetado
  em `docs/security/MASVS.md` no mesmo PR.

## Criptografia de dados locais e em trânsito

Implementado em FTR-42. Verificado por `DataProtectionRulesTest` (roda em `./gradlew test`).

| Proteção | Onde | Como é mantida |
| --- | --- | --- |
| Dados locais criptografados (AES-256-GCM, chave no Android Keystore) | `domain/storage/SecureStorage` → `data/storage/DataStoreSecureStorage` (DataStore com `EncryptedSecureStoreSerializer`) + `data/security/crypto` | O arquivo `secure_store.enc` só contém payload cifrado; o teste proíbe `SharedPreferences`, `FileOutputStream` etc. fora do armazenamento seguro. Arquivo ilegível (chave perdida/adulterado) recomeça vazio |
| TLS 1.2+ e sem texto claro | `res/xml/network_security_config.xml` (`cleartextTrafficPermitted="false"`, só CAs do sistema) + `SecureHttpClientFactory` (OkHttp restrito a TLS 1.3/1.2) | O teste proíbe `http://`, `OkHttpClient` criado fora da fábrica, `TrustManager`/`HostnameVerifier` customizados e cleartext na config |
| Sem backup de dados sensíveis | `allowBackup="false"` + `backup_rules.xml` e `data_extraction_rules.xml` excluindo todos os domínios | O teste exige a exclusão de `root`, `file`, `database` e `sharedpref` e proíbe `<include>` |
| Sem dados sensíveis em logs | `AppLogger` (desativado em release + removido pelo R8) | O teste proíbe interpolar token/senha/e-mail etc. em `AppLogger` |

### Como usar

- **Persistir algo sensível** (token, sessão, cache de dados pessoais): injete `SecureStorage` (`get`/`put`/`remove`/`clear`).
- **Chamar APIs**: injete o `OkHttpClient` do Koin (criado por `SecureHttpClientFactory`) e use sempre `https://`.
  A permissão `INTERNET` já está no manifesto para Sentry e Firebase Performance.
- A chave do Keystore não é exportável nem faz backup; reinstalar o app ou restaurar em outro aparelho apaga os dados cifrados.

### Verificar o hardening localmente

```bash
./gradlew test                      # inclui SecurityHardeningRulesTest
./gradlew assembleRelease           # roda verifyReleaseObfuscation ao final
```

## Crash reporting e logs estruturados (Sentry)

Implementado em FTR-47. Captura crashes/ANRs e logs estruturados para diagnosticar problemas em produção.
Guardrails em `ObservabilityRulesTest` e `core/logging/*Test` (rodam em `./gradlew test`).

| Item | Onde | Observações |
| --- | --- | --- |
| SDK Sentry Android | `SentryCrashReporter` (`core/logging`), iniciado em `FTrybeApplication` | Inicialização manual (`io.sentry.auto-init=false`); inativo sem DSN. Ambientes `debug`/`production`; `release` = `applicationId@versionName+versionCode` |
| Wrapper de log | `AppLogger` + `RemoteLogSink` (`SentryLogSink`) | `i`/`w`/`e` viram logs estruturados e breadcrumbs; `e` com `throwable` também vira issue; `d` nunca sai do aparelho |
| Filtro de dados pessoais | `LogSanitizer` + `SentryEventScrubber` | Mascara e-mail, CPF, cartão, JWT/Bearer e `token=`/`senha=`…; atributos com chave sensível (`email`, `token`, `cpf`…) são totalmente ocultados. Aplicado em eventos, breadcrumbs e logs. Sem usuário, screenshot, view hierarchy ou Session Replay |
| Desofuscação (R8) | Plugin `io.sentry.android.gradle` | Envia o `mapping.txt` no build release quando `SENTRY_AUTH_TOKEN` existe; sem token, o upload é pulado |

### Configuração

| Variável / propriedade | Para quê |
| --- | --- |
| `SENTRY_DSN` ou `-Pftrybe.sentry.dsn=...` | DSN do projeto `grave-solutions/ftrybe-android` (vai ao `BuildConfig.SENTRY_DSN`). Vazio = Sentry desativado |
| `SENTRY_AUTH_TOKEN` | Token (escopo `project:releases`/`org:read`) para enviar o mapping do R8. **Nunca versionar** |

```bash
SENTRY_DSN=... SENTRY_AUTH_TOKEN=... ./gradlew assembleRelease   # CI de release
```

### Como usar

- Registre sempre com `AppLogger`, passando contexto em `attributes`:
  `AppLogger.e(TAG, "Falha ao carregar perfil", error, mapOf("feature" to "profile"))`.
- Nunca registre dados pessoais, tokens ou credenciais: o `LogSanitizer` é a última barreira, não a primeira.
- Não use o SDK do Sentry fora de `core/logging` (o teste falha) nem na camada `domain`.
- Não dispare crash nem erro sintético no startup (`MainActivity`/`FTrybeApplication`). Para simular
  uma falha tratada, use `AppLogger.e` com `throwable` (vira `captureException` no Sentry), só em
  debug e por ação explícita. `ObservabilityRulesTest` falha se o código de teste voltar ao startup.
- Traces: 100% em debug e 10% em release (`SentryCrashReporter`). Sem Session Replay (telas com `FLAG_SECURE`).
  Ambientes: `debug` no build debuggable e `production` no release.
- Em produção, ative "Prevent Storing of IP Addresses" no projeto Sentry para não guardar a geolocalização por IP.

## Métricas de performance e tracing

Implementado em FTR-48. Mede startup, telas e rede. Guardrails em `PerformanceRulesTest`,
`ObservabilityRulesTest` e `core/performance/*Test`. Dashboard, metas e alertas:
[`docs/observability/PERFORMANCE.md`](docs/observability/PERFORMANCE.md).

| Item | Onde | Observações |
| --- | --- | --- |
| Firebase Performance | `FirebasePerformanceMonitoring` (`core/performance`), iniciado em `FTrybeApplication` | Inicialização manual (`FirebaseInitProvider` removido); inativo sem App ID, API key e Project ID |
| Fachada | `PerformanceMonitoring` / `PerformanceTracer` | O restante do app não importa o SDK. Sem config, tracer no-op |
| Traces | `startup`, `screen_home`, `screen_explore`, `screen_profile` + HTTP sanitizado | Startup: `Application.onCreate` → primeiro frame (`reportFullyDrawn`). Rede: `PerformanceHttpInterceptor` |
| Baseline Profile | `src/main/baselineProfiles/baseline-prof.txt` + `profileinstaller` | Regenerar com `BaselineProfileGenerator` (ver o doc de performance) |
| Macrobenchmark | `StartupMacrobenchmark` no variant `benchmark` | Desligado no `connectedDebugAndroidTest` do CI |

### Configuração

| Variável / arquivo | Para quê |
| --- | --- |
| `app/google-services.json` | Configuração local (não versionar) |
| `FIREBASE_APP_ID`, `FIREBASE_API_KEY`, `FIREBASE_PROJECT_ID` | CI / `-P`. Os três preenchidos ativam a coleta |

Não use o SDK do Firebase fora de `core/performance` (o teste falha) nem na camada `domain`.

## Antifraude: sinais de dispositivo e comportamento

Implementado em FTR-46. O app **coleta e assina** sinais e os envia nas requisições sensíveis; o motor antifraude do
backend **decide**. O cliente nunca bloqueia nem altera o resultado de uma chamada com base nos sinais.
Guardrails em `AntifraudRulesTest` e nos testes de `domain/antifraud`, `data/antifraud` e `presentation/antifraud`.

| Sinal | Origem | Consentimento? |
| --- | --- | --- |
| Integridade: risco agregado e sinais (root, debug, emulador, assinatura) + `rooted` | `EvaluateDeviceIntegrityUseCase` (FTR-45) | Não (estado do app, não identifica ninguém) |
| Velocidade de ações: nº de ações sensíveis na janela de 60 s e tempo desde a anterior | `ActionVelocityTracker` (em memória) | Não |
| ID do dispositivo | UUID aleatório do app em `SecureStorage` (`SecureStorageDeviceIdProvider`); **não** usa `ANDROID_ID`/IMEI/serial | Sim |
| VPN ativa | `AndroidNetworkSignalSource` (`TRANSPORT_VPN`) | Sim |
| Localização aproximada | `AndroidLocationSource`: última posição conhecida, arredondada a ~11 km, sem pedir atualizações | Sim (+ permissão `ACCESS_COARSE_LOCATION`) |

### Como os sinais chegam ao servidor

1. Marque a requisição como sensível: `Request.Builder().url(...).sensitiveAction(SensitiveAction.LOGIN)`
   (`LOGIN`, `SIGN_UP`, `PASSWORD_RESET`, `PROFILE_UPDATE`, `PAYMENT`; adicione outras em `SensitiveAction`).
2. O `AntifraudInterceptor` (registrado no único `OkHttpClient` do app) coleta os sinais
   (`CollectAntifraudSignalsUseCase`), monta o payload JSON e o assina com **ECDSA P-256/SHA-256**, usando uma chave
   privada não exportável no Android Keystore (`KeystoreSigningKeyProvider`). Requisições não marcadas passam intactas.
3. Cabeçalhos enviados (`AntifraudHeaders`):

| Cabeçalho | Conteúdo |
| --- | --- |
| `X-FTrybe-Signals` | Payload JSON UTF-8 em base64url sem padding |
| `X-FTrybe-Signature` | Assinatura ECDSA (DER) dos **bytes decodificados** do payload, em base64url |
| `X-FTrybe-Key-Id` | 16 primeiros hex do SHA-256 da chave pública (X.509) |

Payload (`version` 1): `action`, `timestampMillis`, `nonce`, `request` (`method`, `host`, `path`, `bodySha256`),
`consent`, `device` (`id`, `rooted`, `integrityRisk`, `integritySignals`, `vpn`), `location` (`latitude`,
`longitude`) e `behavior` (`actionsInWindow`, `windowSeconds`, `millisSincePreviousAction`). Campos sem consentimento
ou indisponíveis vão como `null`.

### Contrato com o backend (integração com o motor antifraude)

O servidor deve: localizar a chave pública pelo `Key-Id` (registrada previamente; o app a expõe em
`PayloadSigner.publicKey()`, e o registro automático/atestação da chave fica para quando houver API), verificar a assinatura, conferir `request` com a
requisição recebida (impede reaproveitar sinais em outra chamada), rejeitar `timestampMillis` fora de uma tolerância
curta e `nonce` repetido (anti-replay) e então decidir (permitir, desafiar ou negar). **Ausência de cabeçalhos ou
assinatura inválida deve ser tratada como risco**: o app falha aberto (se coletar/assinar falhar, a requisição segue
sem os cabeçalhos) para nunca bloquear o usuário por defeito do cliente. Cabeçalhos `X-FTrybe-*` vindos de fora do
interceptor são sempre descartados.

### LGPD: consentimento e minimização

- Na primeira abertura o app pergunta (`AntifraudConsentRoute`, finalidade: prevenção a fraudes). A decisão é guardada
  criptografada (`SecureStorageAntifraudConsentRepository`) e pode ser mudada a qualquer momento no **Perfil**
  (`AntifraudConsentSetting`). Ao aceitar, o app também pede a permissão de localização aproximada (opcional).
- **Sem consentimento** (ou indecisão) ID do aparelho, VPN e localização nem chegam a ser consultados
  (`CollectAntifraudSignalsUseCase`); seguem só integridade e ritmo de ações.
- **Revogar** apaga o ID do aparelho (`SetAntifraudConsentUseCase`); um novo consentimento gera outro ID.
- Só localização aproximada (nunca `ACCESS_FINE_LOCATION` nem em segundo plano) e nada de identificadores de hardware:
  o `AntifraudRulesTest` falha se isso mudar. Sinais não são registrados em logs.

### Como usar / evoluir

- **Nova chamada sensível**: use `sensitiveAction(...)` no request; não monte cabeçalhos antifraude à mão.
- **Novo sinal**: acrescente-o a `AntifraudSignals` (domain), colete-o em `CollectAntifraudSignalsUseCase` (com
  consentimento se identificar a pessoa/aparelho), serialize-o em `AntifraudEnvelope.kt` (incremente `version` se mudar
  o contrato) e cubra com testes. Sinais de integridade continuam em `SecuritySignal` (ver "Segurança").
- Ainda não há API real: o `sensitiveAction` entra junto com a primeira chamada de login/pagamento. `INTERNET`
  já está no manifesto (Sentry e Firebase Performance). Ao ter backend, registre a chave pública do app e
  valide o contrato acima.

## Play Integrity API

Implementado em FTR-44. Nas mesmas requisições marcadas com `sensitiveAction(...)`, o `PlayIntegrityInterceptor`
(`data/integrity`) pede um **nonce ao servidor**, obtém o token da Play Integrity API e o envia em
`X-FTrybe-Integrity-Token` (ou o motivo da falha em `X-FTrybe-Integrity-Error`). **O token é validado no servidor,
nunca no cliente**: o backend o decodifica com `decodeIntegrityToken`, confere app, aparelho e conta e responde com
`X-FTrybe-Integrity-Decision` (`allow`, `alert`, `limit` ou `block`). O app só repassa essa decisão à UI
(`IntegrityDecisionNotice` em `presentation/security`); quem bloqueia ou limita é o servidor. O cliente falha aberto.

| Variável / propriedade | Para quê |
| --- | --- |
| `PLAY_INTEGRITY_CLOUD_PROJECT_NUMBER` ou `-Pftrybe.playIntegrity.cloudProjectNumber=...` | Número do projeto do Google Cloud vinculado no Play Console |
| `PLAY_INTEGRITY_NONCE_URL` ou `-Pftrybe.playIntegrity.nonceUrl=...` | Endpoint HTTPS do backend que emite nonces de uso único |

Vazios = atestação desligada (o servidor recebe `not_configured`). Vinculação do projeto, contrato do nonce,
validação do veredito e a **política para falhas** estão em [`docs/security/PLAY_INTEGRITY.md`](docs/security/PLAY_INTEGRITY.md).
Guardrails em `PlayIntegrityRulesTest` e nos testes de `domain/integrity` e `data/integrity`.

## Keystore e autenticação biométrica

Implementado em FTR-41. É a infraestrutura para proteger segredos (token, chave de sessão) e operações sensíveis
com o usuário presente. Guardrails em `BiometricAuthRulesTest`; roteiro de testes em aparelho em
`docs/security/BIOMETRIC_TEST_PLAN.md`.

- **Chave** (`KeystoreAuthKeyStore`): AES-256/GCM no Android Keystore, **não exportável** (nunca sai do Keystore),
  em StrongBox quando o aparelho tem (com retorno ao TEE). Exige autenticação do usuário **a cada uso**
  (`setUserAuthenticationRequired(true)`, validade 0) e é invalidada se uma nova biometria for cadastrada.
- **Diálogo** (`BiometricPromptAuthenticator`): `BiometricPrompt` sempre com `CryptoObject`: a biometria é vinculada à
  operação criptográfica, não é só um "ok" que um hook poderia forjar.
- **Fallback**: Android 11+ aceita biometria forte **ou** PIN/padrão/senha. Android 8-10 só aceita biometria forte
  (limitação do sistema: não há credencial do aparelho com `CryptoObject` antes da API 30); sem biometria cadastrada
  o cofre responde `Unavailable` e a feature decide a alternativa.
- **Mudança de biometria/bloqueio**: a chave é invalidada. O cofre apaga chave e segredos (inúteis sem ela) e responde
  `KeyInvalidated`: peça nova autenticação ao usuário e grave de novo.

### Como usar

Injete os use cases de `domain/auth` (nunca `androidx.biometric` direto; o guardrail falha):

```kotlin
val prompt = AuthPrompt(title = stringResource(R.string.confirm), cancelLabel = stringResource(R.string.cancel))
protectSecret("refresh_token", token, prompt)          // VaultResult<Unit>
when (val r = revealSecret("refresh_token", prompt)) { // VaultResult<ByteArray>
    is VaultResult.Success -> use(r.value)             // zere o array depois de usar
    VaultResult.KeyInvalidated -> promptLoginAgain()
    VaultResult.Cancelled, VaultResult.LockedOut, is VaultResult.Unavailable, VaultResult.NotFound, VaultResult.Failed -> Unit
}
confirmSensitiveOperation(prompt)                       // passo extra antes de uma operação sensível (AUTH-3)
```

- Nomes de segredo: `[A-Za-z0-9._-]{1,64}`. Os blobs já cifrados ficam no `SecureStorage` (dupla camada).
- O diálogo precisa de uma Activity visível: a `MainActivity` é `FragmentActivity` e o `CurrentActivityProvider`
  a acompanha. Em segundo plano o resultado é `Failed`.
- Ainda **nenhuma tela usa o cofre** (o app não tem login). A primeira feature que o use deve incluir os textos do
  diálogo em `strings.xml`, tratar todos os `VaultResult` e atualizar `docs/security/MASVS.md` (AUTH-1/2/3).
