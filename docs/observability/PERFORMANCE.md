# Métricas de performance e tracing (FTR-48)

Mede inicialização, telas e rede com Firebase Performance, traces customizados, Baseline Profiles e
Macrobenchmark. Sem App ID / API key / Project ID a coleta fica desligada e o app usa um tracer no-op.

## Dashboard

Há três visões complementares. Configure as metas abaixo em cada uma.

| Superfície | O que olhar | Onde |
| --- | --- | --- |
| Firebase Performance | `_app_start`, traces `startup`, `screen_home`, `screen_explore`, `screen_profile`, rede HTTPS, frames lentos/congelados | Console Firebase → Performance |
| Sentry | crashes, ANRs, traces (já em FTR-47: 10% no release) | Projeto `grave-solutions/ftrybe-android` |
| Play Console | Android vitals: ANR percebido, crash percebido, tempo de startup | Play Console → Qualidade → Android vitals |

## Metas

Alinhadas a [PerformanceSlo](../../app/src/main/java/br/com/ftrybe/core/performance/PerformanceSlo.kt) e aos limiares de mau comportamento do Google Play.

| Métrica | Meta | Percentil / base |
| --- | --- | --- |
| Tempo de startup (`_app_start` e trace `startup`) | P90 ≤ **2000 ms** | cold start |
| ANR percebido pelo usuário | **< 0,47%** das DAU | Android vitals |
| Sessões sem crash | **≥ 99,5%** | Sentry / Play |
| Usuários sem crash | **≥ 99,5%** | Sentry / Play |
| Frames congelados | **≤ 0,1%** | Firebase screen rendering |
| Frames lentos | **≤ 5%** | Firebase screen rendering |

O alerta padrão do Firebase para `_app_start` é 5 s no P90. **Abaixe para 2000 ms** depois que houver amostras.

## Alertas

Configure e deixe ligados:

1. **Firebase Performance** (e-mail do projeto, permissão `firebaseperformance.config.update`):
   - `_app_start` P90 > 2000 ms (mín. 100 amostras / hora na versão mais recente)
   - traces `startup` e `screen_*` P90 > 2000 ms
   - frozen frames > 1% e slow frames > 5% (padrões recomendados pelo Firebase; frozen frames da meta interna são mais rígidos no dashboard)
   - taxa de sucesso de rede < 95% nos padrões de URL da API, quando a API existir
2. **Sentry**:
   - crash-free sessions < 99,5%
   - issue de ANR nova ou com velocidade crescente
3. **Play Console**:
   - user-perceived ANR rate ≥ 0,47%
   - user-perceived crash rate ≥ 1,09% (limiar de mau comportamento; a meta interna de crash-free 99,5% é mais rígida)

## Configuração do app

| Variável / arquivo | Uso |
| --- | --- |
| `app/google-services.json` (não versionar) | App ID, API key e Project ID por package (`br.com.ftrybe` / `br.com.ftrybe.debug`) |
| `FIREBASE_APP_ID`, `FIREBASE_API_KEY`, `FIREBASE_PROJECT_ID` ou `-Pftrybe.firebase.appId` / `.apiKey` / `.projectId` | Alternativa ao JSON. Os três precisam estar preenchidos |

A inicialização é manual em `FTrybeApplication` (`FirebaseInitProvider` removido). Sem os três valores, nada é enviado.

Privacidade: sem usuário, sem Analytics, URLs sem query/fragmento/userinfo, atributos passam pelo `LogSanitizer`.

## Baseline Profiles e Macrobenchmark

O perfil versionado fica em `app/src/main/baselineProfiles/baseline-prof.txt` e o `profileinstaller` o aplica no dispositivo.

O Gradle continua com um único módulo (`:app`). Os testes de Macrobenchmark e o gerador de perfil estão em `androidTest`, desligados por padrão (`androidx.benchmark.enabledRules=None`) para não misturar com os testes de UI.

```bash
# Medir startup e navegação (variant benchmark, aparelho físico preferível)
./gradlew :app:connectedBenchmarkAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.enabledRules=Macrobenchmark

# Regenerar o Baseline Profile e copiar o arquivo gerado para src/main/baselineProfiles/
./gradlew :app:connectedBenchmarkAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.enabledRules=BaselineProfile
```
