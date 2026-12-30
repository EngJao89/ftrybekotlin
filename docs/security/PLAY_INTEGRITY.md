# Play Integrity API (FTR-44)

O app atesta a própria integridade e a do aparelho com a [Play Integrity API](https://developer.android.com/google/play/integrity)
nas operações sensíveis. **O token é validado no servidor, nunca no cliente**: o app só obtém um token opaco e o
envia ao backend, que o decodifica com a API do Google, confere o veredito e decide. Controles cobertos:
RESILIENCE-1 e RESILIENCE-2 do [mapa MASVS](MASVS.md). Guardrails em `PlayIntegrityRulesTest`.

## 1. Vincular o projeto do Google Cloud ao app

1. No [Google Cloud Console](https://console.cloud.google.com/), crie (ou escolha) o projeto do FTrybe e ative a
   **Google Play Integrity API** (*APIs e serviços > Biblioteca*).
2. No Play Console, abra o app `br.com.ftrybe` > *Testar e lançar > Integridade do app > Play Integrity API* e
   **vincule o projeto do Cloud**. Ainda nessa tela, mantenha as respostas criptografadas e gerenciadas pelo Google
   (o backend usa `decodeIntegrityToken`, sem chaves no servidor).
3. Anote o **número do projeto** (não o ID) em *Cloud Console > Visão geral do projeto*.
4. Crie uma conta de serviço **só para o backend**, sem chave no app, com acesso à Play Integrity API. A credencial
   fica no cofre de segredos do servidor; nunca no repositório nem no APK.
5. Configure o build de release (variáveis do GitHub, ver README):

| Variável / propriedade | Valor |
| --- | --- |
| `PLAY_INTEGRITY_CLOUD_PROJECT_NUMBER` ou `-Pftrybe.playIntegrity.cloudProjectNumber=...` | Número do projeto do Cloud (vai ao `BuildConfig`) |
| `PLAY_INTEGRITY_NONCE_URL` ou `-Pftrybe.playIntegrity.nonceUrl=...` | Endpoint HTTPS que emite nonces (seção 3) |

Sem os dois valores válidos a atestação fica desligada e o app envia `not_configured` (o servidor aplica a política
da seção 5). Builds de debug instalados fora da Play Store recebem `UNRECOGNIZED_VERSION`; para testar, use a trilha
de teste interno ou as respostas de teste do Play Console.

## 2. Fluxo

```text
App                                    Backend FTrybe                          Google
 | POST nonce {action}  -------------> | gera nonce aleatório (uso único,     |
 | <------------- {nonce}              | ~5 min, vinculado à sessão/ação)     |
 | requestIntegrityToken(nonce, nº projeto) ---------------------------------> |
 | <------------------------------------------------------------- token opaco  |
 | requisição sensível + X-FTrybe-Integrity-Token --> |                         |
 |                                     | decodeIntegrityToken(token) -------> |
 |                                     | <-------------------- veredito       |
 |                                     | valida e decide (seções 4 e 5)       |
 | <---- resposta + X-FTrybe-Integrity-Decision                               |
```

No app (`data/integrity`):

- `RequestIntegrityEvidenceUseCase` (`domain/integrity`): busca o nonce no servidor e pede o token. Nunca lança;
  qualquer falha vira um motivo (`IntegrityUnavailableReason`).
- `HttpIntegrityNonceSource`, `PlayIntegrityTokenProvider` e `PlayIntegrityInterceptor` (`data/integrity`). O
  interceptor está no único `OkHttpClient` do app e só age em requisições marcadas com `sensitiveAction(...)`, as
  mesmas do antifraude. Ele **falha aberto** e nunca altera a resposta: quem bloqueia é o servidor.
- A decisão devolvida vai para o `IntegrityDecisionStore` (só em memória) e `presentation/security` mostra o aviso
  correspondente (`IntegrityDecisionNotice`).

## 3. Contrato: emissão do nonce

`POST {PLAY_INTEGRITY_NONCE_URL}` com `{"action":"login"}` (valores de `SensitiveAction.wireName`).

Resposta `200`: `{"nonce":"<base64url>"}`. O servidor deve:

- gerar o nonce com um CSPRNG (≥ 128 bits), em base64 URL-safe sem quebra de linha, com 16 a 500 caracteres
  (o app recusa outros formatos);
- guardá-lo com validade curta (sugestão: 5 minutos), vinculado à sessão/usuário (quando houver) e à `action`;
- aplicar limite de taxa por IP/sessão no endpoint (ele é público e não exige token).

O app **nunca** gera o nonce localmente.

## 4. Contrato: validação do token (backend)

Cabeçalhos enviados pelo app na requisição sensível:

| Cabeçalho | Conteúdo |
| --- | --- |
| `X-FTrybe-Integrity-Token` | Token opaco da Play Integrity API |
| `X-FTrybe-Integrity-Error` | Em vez do token, o motivo: `not_configured`, `nonce_unavailable`, `play_services_unavailable`, `network_error`, `too_many_requests` ou `api_error` |

O backend decodifica o token com `POST https://playintegrity.googleapis.com/v1/br.com.ftrybe:decodeIntegrityToken`
(conta de serviço do servidor) e confere, nesta ordem:

1. **`requestDetails`** (anti-replay e vínculo):
   - `requestPackageName` = `br.com.ftrybe`;
   - `nonce` = um nonce emitido pelo servidor, ainda válido, da mesma sessão e da mesma `action` da requisição.
     Consuma o nonce na primeira validação (uso único);
   - `timestampMillis` recente (sugestão: até 5 minutos).
2. **`appIntegrity`** (app):
   - `appRecognitionVerdict` = `PLAY_RECOGNIZED`;
   - `packageName` = `br.com.ftrybe` e `certificateSha256Digest` contém o certificado de assinatura do app no Play
     Console (o mesmo de `FTRYBE_SIGNING_SHA256`);
   - `versionCode` não abaixo do mínimo suportado.
3. **`deviceIntegrity`** (aparelho): `deviceRecognitionVerdict` contém `MEETS_DEVICE_INTEGRITY`
   (`MEETS_STRONG_INTEGRITY` é um bônus para pagamentos).
4. **`accountDetails`** (conta): `appLicensingVerdict` = `LICENSED`.

Depois de decidir, o servidor responde normalmente e inclui `X-FTrybe-Integrity-Decision` com `allow`, `alert`,
`limit` ou `block`. Em `block`, a operação não é executada (`403` com corpo de erro do domínio). O cabeçalho só
informa o app: **a aplicação da decisão acontece no servidor**. Registre o veredito resumido (sem o token) para
auditoria e combine-o com os sinais do antifraude (FTR-46).

## 5. Política para falhas

Vale a decisão **mais restritiva** entre as linhas que se aplicam. Os valores são o padrão sugerido; o servidor pode
endurecer por `action` (ex.: pagamento).

| Situação | Decisão | Motivo |
| --- | --- | --- |
| Todos os vereditos OK | `allow` | App original, aparelho íntegro e conta licenciada |
| `requestDetails` inválido (nonce desconhecido, reutilizado, de outra ação, expirado; pacote errado) | `block` | Replay ou forja |
| Token que não decodifica ou de outro app | `block` | Forja |
| `appRecognitionVerdict` = `UNRECOGNIZED_VERSION` ou certificado diferente | `block` | App adulterado ou reempacotado |
| `appRecognitionVerdict` = `UNEVALUATED` | `limit` | Não foi possível avaliar o app |
| `deviceRecognitionVerdict` vazio | `limit` (`block` em pagamento) | Aparelho comprometido (root, bootloader aberto) ou emulador sem integridade |
| Só `MEETS_BASIC_INTEGRITY` ou `MEETS_VIRTUAL_INTEGRITY` | `limit` | Aparelho sem certificação ou emulador |
| `appLicensingVerdict` = `UNLICENSED` | `alert` (`limit` em pagamento) | App não instalado pela Play Store |
| `appLicensingVerdict` = `UNEVALUATED` | `alert` | Conta não avaliada |
| Erro `network_error` ou `too_many_requests` | `alert` | Falha transitória; o app tenta de novo na próxima operação |
| Erro `nonce_unavailable` | `alert` | Falha do próprio backend; monitorar |
| Erro `play_services_unavailable` | `limit` | Aparelho sem Play Store/Services ou desatualizado; ofereça verificação alternativa (ex.: desafio extra) |
| Erro `api_error` | `limit` | Erro não recuperável no cliente |
| Erro `not_configured` | `alert` em homologação, `limit` em produção | Build sem projeto do Cloud ou endpoint |
| Nenhum dos dois cabeçalhos | `block` | A requisição não passou pelo app oficial |

- `alert`: a operação segue; o servidor registra o evento e o app avisa o usuário.
- `limit`: a operação segue com restrições (limites menores, desafio adicional, revisão manual).
- `block`: a operação é recusada.

Um sinal isolado do aparelho (FTR-45) nunca bloqueia sozinho; o veredito da Play Integrity, verificado no servidor,
é a evidência forte, e mesmo assim a decisão final é do backend.

## 6. Como evoluir

- **Nova operação sensível**: use `sensitiveAction(...)`; o token e os sinais antifraude são anexados sozinhos.
- **Ainda não há API real**: `INTERNET` já está no manifesto (Sentry e Firebase Performance). A primeira chamada
  sensível (login/pagamento) e o endpoint de nonce entram juntos.
- **Requisição padrão (Standard API)**: se a latência virar problema, migre para `StandardIntegrityManager` com
  `requestHash` do corpo; o contrato de decisão (seção 5) continua o mesmo.
- Mudou o fluxo? Atualize este documento, a linha RESILIENCE-1/2 do [MASVS.md](MASVS.md) e o `PlayIntegrityRulesTest`.
