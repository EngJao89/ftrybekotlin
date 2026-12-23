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

Ficam em `app/src/test` e rodam na JVM, sem emulador. Stack: JUnit 4, MockK, Turbine e `kotlinx-coroutines-test`.

- **UseCases** (`domain/usecase/*Test`, `domain/security/EvaluateDeviceIntegrityUseCaseTest`): repositórios
  mockados com MockK (`coEvery`/`coVerify`), cobrindo sucesso, erro e casos de borda (lista vazia, sem cache,
  cancelamento).
- **ViewModels** (`presentation/*/*ViewModelTest`): use cases reais sobre fakes de repositório
  (`testing/Fakes.kt`, dados sintéticos em `TestData`). Estados e efeitos são observados com Turbine
  (`uiState.test { awaitItem() }`, `effects.test { ... }`), incluindo os intermediários (`Loading`).
- **`MainDispatcherRule`** (`testing/MainDispatcherRule.kt`): troca `Dispatchers.Main` por um
  `StandardTestDispatcher`. Use com `@get:Rule` em todo teste de ViewModel; dentro de `runTest`, avance as
  corrotinas com `advanceUntilIdle()` ou suspendendo em `awaitItem()`.
- **Cobertura** (Kover): mínimo de 70% de linhas em `domain` e `presentation`, verificado por
  `koverVerifyDebug` no CI. Composables ficam de fora (são cobertos pelos testes de UI). Ao criar um
  ViewModel ou UseCase, crie o teste correspondente seguindo os existentes.

## Testes de UI (Compose Testing)

Os testes instrumentados ficam em `app/src/androidTest` e usam `ComposeTestRule` (`ui-test-junit4`):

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
| `FIREBASE_APP_ID` | Variable | ID do app no Firebase (`br.com.ftrybe`). Vazio = pula o Firebase |
| `FIREBASE_TESTER_GROUPS` | Variable (opcional) | Grupos de testers (padrão `internal-testers`) |
| `PLAY_INTERNAL_ENABLED` (`true`) e `PLAY_SERVICE_ACCOUNT_JSON` | Variable e Secret (opcionais) | Publica o AAB na trilha interna do Play Console |
| `FTRYBE_SIGNING_SHA256` | Variable (opcional) | Usada só no CI de PR (`android-ci.yml`) |

O app deve ser registrado com o applicationId `br.com.ftrybe` (e `br.com.ftrybe.debug` para debug). A primeira
publicação no Play Console precisa ser feita manualmente; o upload automático só funciona depois disso.

## Arquitetura

MVVM + Clean Architecture no módulo `app`, separada por pacotes em `br.com.ftrybe`. A UI compartilhada
(tema, tokens e componentes) fica no módulo `core-designsystem` (ver [Design system](#design-system)).

| Módulo | Conteúdo |
| --- | --- |
| `:app` | Features (domain/data/presentation), DI, navegação e `MainActivity` |
| `:core-designsystem` | `FTrybeTheme`, tokens e componentes Compose `FTrybe*` com previews |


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

Koin (sem geração de código), módulos em `di/AppModules.kt`: `coreModule`, `dataModule`,
`domainModule` e `presentationModule`.

### Feature de exemplo: `welcome`

Referência ponta a ponta para novas features: `GetWelcomeMessageUseCase`, `WelcomeRepository`/`WelcomeRepositoryImpl`,
`LocalWelcomeDataSource` e `WelcomeViewModel` (`WelcomeUiState`, `WelcomeUiEvent`, `WelcomeUiEffect`).

### Como criar uma nova feature

1. `domain`: modelo, interface do repositório e use case.
2. `data`: DTO + mapper, data source e implementação do repositório.
3. `presentation/<feature>`: contrato (State/Event/Effect), ViewModel estendendo `BaseViewModel` e Screen
   montada só com componentes do `core-designsystem` e `@FTrybePreviews` (loading, erro, vazio, conteúdo).
4. `di`: registrar as dependências nos módulos.

## Tema e navegação (Compose)

- **Tema**: `FTrybeTheme` (módulo `core-designsystem`) em Material 3 com paletas clara e escura dedicadas e suporte opcional a `dynamicColor` (Android 12+).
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

Módulo `core-designsystem` (FTR-29): tokens (cores, tipografia, formas, espaçamento, tamanhos), `FTrybeTheme` e
componentes reutilizáveis (`FTrybeButton`, `FTrybeTextField`, `FTrybeCard`, `FTrybeTopBar`, `FTrybeLoading`,
`FTrybeErrorState`, `FTrybeEmptyState`, `FTrybeListItem`, `FTrybeAvatar`, `FTrybeNavigationBar`, `FTrybeScaffold`,
`FTrybeAlertDialog`), todos com `@FTrybePreviews`. Uso, tokens e como criar componentes:
[`core-designsystem/README.md`](core-designsystem/README.md).

- As features usam **apenas** o design system: `DesignSystemUsageRulesTest` (app) proíbe Material 3 direto
  (exceto `Text`/`SnackbarHostState`), `MaterialTheme`, cores e `dp` literais e `@Preview` cru.
- `DesignSystemComponentRulesTest` (módulo) exige prefixo `FTrybe`, `modifier` e preview em todo componente público.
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
  Lembre-se de declarar a permissão `INTERNET` no manifesto quando a primeira chamada real for adicionada.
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
- Traces: 100% em debug e 10% em release (`SentryCrashReporter`). Sem Session Replay (telas com `FLAG_SECURE`).
- Em produção, ative "Prevent Storing of IP Addresses" no projeto Sentry para não guardar a geolocalização por IP.
