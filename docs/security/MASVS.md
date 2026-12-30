# Diretrizes de segurança mobile (OWASP MASVS)

Implementado em FTR-40. Define o nível de segurança do app com base no
[OWASP MASVS v2](https://mas.owasp.org/MASVS/) e transforma cada requisito em algo verificável: um status, uma
evidência no repositório e, quando possível, um teste que falha se a evidência desaparecer
(`SecurityGuidelinesRulesTest`).

Documentos relacionados:

- [Checklist de PR](CHECKLIST_PR.md) (também em `.github/pull_request_template.md`, exibido em todo PR).
- [Checklist de release](CHECKLIST_RELEASE.md).
- Seção "Segurança" do `README.md` e regra `.cursor/rules/security-hardening.mdc`.

## Perfil escolhido: L2 (Defense-in-Depth), com controles de Resiliência (R) e Privacidade (P) acompanhados

No MASVS v2 os antigos níveis viraram *perfis de teste* do MAS: **L1** (segurança essencial, mínimo para qualquer
app), **L2** (defesa em profundidade, para apps que lidam com dados sensíveis), **R** (resiliência contra
engenharia reversa e adulteração) e **P** (privacidade).

**Decisão: o FTrybe adota L2.** Motivos:

- O app trata dados pessoais (perfil, e-mail) e terá autenticação e operações sensíveis (login, pagamento) protegidas
  por antifraude (FTR-46).
- O backlog de segurança já assume defesa em profundidade: dados locais cifrados com chave no Keystore (FTR-42),
  R8/anti-adulteração (FTR-45), sinais de integridade e antifraude (FTR-45/46), logs sanitizados (FTR-47).
- L1 é um subconjunto de L2, então todo requisito L1 é obrigatório. Os controles **R** são acompanhados como
  *meta parcial* (o app não é de alto risco de IP, mas já implementa e mantém boa parte deles) e os **P** como
  obrigatórios pela LGPD.

Fora do escopo: apps/serviços de terceiros, o backend (cada requisito de backend é do ASVS, não do MASVS) e a
validação de pentest externo.

## Legenda de status

| Status | Significado |
| --- | --- |
| Atendido | Implementado e protegido por teste/verificação automática (ou por evidência objetiva) |
| Parcial | Implementado em parte; a lacuna está descrita e tem dono |
| Pendente | Não implementado ainda; já é requisito do perfil L2 |
| N/A | Não se aplica hoje (a funcionalidade não existe); **reavalie quando ela chegar** |

Evidências entre crases que parecem caminhos de arquivo são verificadas pelo `SecurityGuidelinesRulesTest`
(o arquivo precisa existir).

## Mapa de requisitos por categoria

### MASVS-STORAGE: armazenamento de dados

| Controle | Perfil | Status | Evidência e observações |
| --- | --- | --- | --- |
| STORAGE-1: armazena dados sensíveis com segurança | L1 | Atendido | AES-256-GCM com chave do Keystore: `app/src/main/java/br/com/ftrybe/data/storage/DataStoreSecureStorage.kt`, `app/src/main/java/br/com/ftrybe/data/security/crypto/AesGcmDataCipher.kt`. Guardrail: `DataProtectionRulesTest` (proíbe SharedPreferences/arquivos em claro) |
| STORAGE-2: evita vazamento de dados sensíveis | L2 | Atendido | Backup e transferência desativados (`app/src/main/res/xml/backup_rules.xml`, `app/src/main/res/xml/data_extraction_rules.xml`), `FLAG_SECURE` (`app/src/main/java/br/com/ftrybe/presentation/security/SecureWindow.kt`), logs sanitizados (`app/src/main/java/br/com/ftrybe/core/logging/LogSanitizer.kt`) e sem PII no Sentry nem no Firebase Performance (`ObservabilityRulesTest`). Revisar cache de teclado/autofill quando existir tela de login |

### MASVS-CRYPTO: criptografia

| Controle | Perfil | Status | Evidência e observações |
| --- | --- | --- | --- |
| CRYPTO-1: criptografia atual e bem usada | L1 | Atendido | AES-256-GCM com IV aleatório e AAD; TLS 1.2+/MODERN_TLS; ECDSA P-256/SHA-256 para assinar sinais antifraude (`app/src/main/java/br/com/ftrybe/data/antifraud/PayloadSigner.kt`). Sem algoritmos próprios nem MD5/SHA-1/DES |
| CRYPTO-2: gestão de chaves correta | L2 | Atendido | Chaves não exportáveis no Android Keystore (`app/src/main/java/br/com/ftrybe/data/security/crypto/KeystoreKeyProvider.kt`); nenhum segredo no código (DSN/token por variável de ambiente, `ObservabilityRulesTest`); keystore de release fora do repositório (`.gitignore`) |

### MASVS-AUTH: autenticação e autorização

| Controle | Perfil | Status | Evidência e observações |
| --- | --- | --- | --- |
| AUTH-1: protocolos de autenticação/autorização seguros | L1 | N/A | O app ainda não tem login nem API. Ao implementar: token de acesso de curta duração, refresh em `SecureStorage`, logout que limpa o storage e decisão sempre no servidor |
| AUTH-2: autenticação local segura (biometria) | L2 | Parcial | Cofre pronto (FTR-41): chave AES/GCM do Keystore que exige o usuário a cada uso e `BiometricPrompt` sempre com `CryptoObject`, com fallback para PIN/padrão no Android 11+ (`app/src/main/java/br/com/ftrybe/data/security/biometric/KeystoreAuthKeyStore.kt`, `app/src/main/java/br/com/ftrybe/data/security/biometric/BiometricPromptAuthenticator.kt`). Guardrail: `app/src/test/java/br/com/ftrybe/architecture/BiometricAuthRulesTest.kt`. Faltam uma tela que use o cofre e a validação em aparelhos reais (`docs/security/BIOMETRIC_TEST_PLAN.md`) |
| AUTH-3: operações sensíveis com autenticação adicional | L2 | Parcial | `ConfirmSensitiveOperationUseCase` (`app/src/main/java/br/com/ftrybe/domain/auth/AuthenticatedVaultUseCases.kt`) pede o usuário antes da operação; o antifraude assina sinais por operação sensível (`app/src/main/java/br/com/ftrybe/data/antifraud/AntifraudInterceptor.kt`). Falta ligar o desafio às operações sensíveis reais, que dependem do login |

### MASVS-NETWORK: comunicação de rede

| Controle | Perfil | Status | Evidência e observações |
| --- | --- | --- | --- |
| NETWORK-1: todo o tráfego protegido | L1 | Atendido | Sem texto claro, só CAs do sistema (`app/src/main/res/xml/network_security_config.xml`) e cliente único `app/src/main/java/br/com/ftrybe/data/network/SecureHttpClientFactory.kt` com TLS 1.2/1.3. `INTERNET` no manifesto (`app/src/main/AndroidManifest.xml`) para Sentry e Firebase Performance. Guardrail: `DataProtectionRulesTest` |
| NETWORK-2: *pinning* de identidade dos endpoints | L2 | Pendente | Depende do host real da API e tem task própria ("Certificate pinning"). Quando existir, use pins com backup e rotação planejada; não desative a validação de certificado |

### MASVS-PLATFORM: interação com a plataforma

| Controle | Perfil | Status | Evidência e observações |
| --- | --- | --- | --- |
| PLATFORM-1: IPC seguro | L1 | Atendido | O app só declara uma Activity exportada (`app/src/main/AndroidManifest.xml`), sem Service/Receiver/Provider próprios. No manifesto final, o único componente exportado é o `ProfileInstallReceiver` do AndroidX, protegido pela permissão `DUMP` (aceito, ver "Achados aceitos"). Deep links `ftrybe://home\|explore\|profile` só navegam, sem parâmetros. Ao aceitar dados por deep link/intent, valide e trate como não confiáveis (CODE-4) |
| PLATFORM-2: WebViews seguras | L1 | N/A | O app não usa WebView (`SecurityGuidelinesRulesTest` falha se ela aparecer sem revisão desta linha) |
| PLATFORM-3: UI segura | L2 | Atendido | `FLAG_SECURE` por rota (`app/src/main/java/br/com/ftrybe/presentation/navigation/AppRoute.kt`, `SecurityHardeningRulesTest`); nenhum dado sensível em notificações/clipboard |

### MASVS-CODE: qualidade do código e dependências

| Controle | Perfil | Status | Evidência e observações |
| --- | --- | --- | --- |
| CODE-1: exige versão de plataforma atualizada | L1 | Parcial | `minSdk = 26` (Android 8.0) por alcance de público. Revisar a cada release e subir o piso quando a base permitir (`app/build.gradle.kts`) |
| CODE-2: mecanismo de atualização forçada | L2 | Pendente | Sem *in-app updates* do Play. Implementar antes do primeiro release público |
| CODE-3: sem componentes com vulnerabilidades conhecidas | L1 | Atendido | Versões centralizadas em `gradle/libs.versions.toml`, atualizações automáticas por `.github/dependabot.yml` e análise estática MobSF no CI (`.github/workflows/mobsf.yml`) |
| CODE-4: valida e sanitiza entradas não confiáveis | L1 | Parcial | Hoje só há deep links sem parâmetros e dados locais. O `LogSanitizer` cobre saída de logs. Toda entrada nova (deep link, resposta de API, intent) precisa de validação explícita e teste |

### MASVS-RESILIENCE: resiliência (perfil R, meta parcial)

| Controle | Perfil | Status | Evidência e observações |
| --- | --- | --- | --- |
| RESILIENCE-1: valida a integridade da plataforma | R | Parcial | Root, debugger e emulador viram sinais ponderados (`app/src/main/java/br/com/ftrybe/domain/security/SecuritySignal.kt`). Atestação Play Integrity com nonce do servidor nas requisições sensíveis (`app/src/main/java/br/com/ftrybe/data/integrity/PlayIntegrityInterceptor.kt`, guardrail `PlayIntegrityRulesTest`); o veredito é validado só no backend, cuja implementação segue o contrato de `docs/security/PLAY_INTEGRITY.md` e ainda está pendente |
| RESILIENCE-2: anti-adulteração | R | Parcial | Verificação da assinatura do APK (`app/src/main/java/br/com/ftrybe/data/security/SignatureDetector.kt`); ativa quando `ftrybe.signing.sha256` é configurado nos builds de release. No servidor, `appRecognitionVerdict` e o certificado do veredito Play Integrity recusam apps reempacotados (`docs/security/PLAY_INTEGRITY.md`) |
| RESILIENCE-3: anti-análise estática | R | Atendido | R8 em todo o código, verificado por `verifyReleaseObfuscation` e `SecurityHardeningRulesTest` (`app/src/main/keepRules/rules.keep`) |
| RESILIENCE-4: anti-análise dinâmica | R | Parcial | Detecção de debugger/`debuggable`; sem detecção de Frida/hooks. Aceito: o risco de IP do app é baixo, e sinais nunca são decisão única |

### MASVS-PRIVACY: privacidade (perfil P)

| Controle | Perfil | Status | Evidência e observações |
| --- | --- | --- | --- |
| PRIVACY-1: minimiza acesso a dados e recursos | P | Atendido | Só localização aproximada, sem identificadores de hardware, coleta condicionada ao consentimento (`app/src/test/java/br/com/ftrybe/architecture/AntifraudRulesTest.kt`) |
| PRIVACY-2: impede a identificação do usuário | P | Atendido | ID do aparelho aleatório e revogável, Sentry sem usuário, IP ou screenshots, Firebase Performance sem usuário e com URL de rede sanitizada (`ObservabilityRulesTest`, `app/src/main/java/br/com/ftrybe/core/performance/NetworkUrlSanitizer.kt`) |
| PRIVACY-3: transparente sobre a coleta | P | Parcial | Pedido de consentimento explícito com a finalidade. Falta o link da política de privacidade (obrigatório para a Play Store) |
| PRIVACY-4: controle do usuário sobre os dados | P | Atendido | Revogar o consentimento no Perfil apaga o ID do aparelho (`app/src/main/java/br/com/ftrybe/domain/antifraud/AntifraudConsentUseCases.kt`) |

## Lacunas abertas (backlog de segurança)

Ordenadas por prioridade. Atualize esta lista e as tabelas acima quando uma lacuna for fechada.

1. **NETWORK-2** *pinning* de certificados (task "Certificate pinning").
2. **AUTH-1/2/3** login e reautenticação, quando o login for implementado. O cofre biométrico (FTR-41) já existe,
   mas nenhuma tela o usa e falta validá-lo em aparelhos reais (`docs/security/BIOMETRIC_TEST_PLAN.md`).
3. **CODE-2** atualização forçada via Play in-app updates, antes do primeiro release público.
4. **PRIVACY-3** link da política de privacidade no consentimento e na ficha da Play Store.
5. **CODE-1** reavaliar o `minSdk` a cada release.
6. **RESILIENCE-1/2** Play Integrity: vincular o projeto do Google Cloud no Play Console, configurar
   `PLAY_INTEGRITY_CLOUD_PROJECT_NUMBER`/`PLAY_INTEGRITY_NONCE_URL` no release e implementar no backend a emissão do
   nonce e a validação do veredito com a política de falhas (`docs/security/PLAY_INTEGRITY.md`).

## Análise estática automatizada (MobSF)

O workflow `.github/workflows/mobsf.yml` gera o APK de release, roda o
[MobSF](https://mobsf.github.io/docs/) num contêiner, anexa o relatório (`mobsf-report.json`) como artefato do
PR e resume as contagens no *job summary*. O gate é controlado pela variável de repositório
`MOBSF_MAX_HIGH` (ver "Como o gate funciona" abaixo).

### Como o gate funciona

| `MOBSF_MAX_HIGH` | Comportamento |
| --- | --- |
| não definida | Só informa: publica o relatório e não reprova o PR (use para levantar a linha de base) |
| número (ex.: `0`) | Reprova o PR se houver **mais** achados de severidade alta (`high`) do que o número |

Depois de triar os achados da primeira execução (corrigir ou aceitar com justificativa abaixo), defina a variável em
*Settings > Secrets and variables > Actions > Variables* e marque o check `mobsf` como obrigatório.

### Achados aceitos

Triagem da linha de base (MobSF 4.7.2, APK de release do FTR-40: pontuação 58/100, 1 alta e 10 avisos). Ao aceitar
um novo achado, registre aqui: regra do MobSF, motivo, dono e data de revisão. Revisão geral: a cada release.

| Achado (MobSF) | Severidade | Decisão | Motivo |
| --- | --- | --- | --- |
| Missing Code Signing certificate | Alta | Aceito no CI (ignorado no gate) | O APK de PR é gerado sem assinatura; o `release.yml` assina. A assinatura é conferida no checklist de release |
| Base config trusts system certificates | Aviso | Aberto (NETWORK-2) | Será resolvido pelo *pinning* de certificados |
| minSdk 26 instalável no Android 8.0 | Aviso | Aberto (CODE-1) | Decisão de alcance, reavaliada a cada release |
| `ProfileInstallReceiver` exportado (protegido por `DUMP`) | Aviso | Aceito | Componente do AndroidX (Baseline Profiles), exige a permissão `DUMP`, que só o sistema/`adb` possui |
| "Pode pedir root", SHA-1, RNG inseguro, leitura/escrita em armazenamento externo | Aviso | Aceito | Strings de caminhos `su` do `RootDetector` (a *detecção* de root) e código das bibliotecas (Sentry/AndroidX); o app não usa SHA-1 nem `java.util.Random`, nem grava em armazenamento externo |
| "Segredos/dados sensíveis hardcoded" | Aviso | Aceito | Falsos positivos: nomes de chaves de armazenamento (`antifraud_consent`), constantes de bibliotecas e símbolos de bibliotecas nativas (Sentry NDK). Nenhum segredo no código (`ObservabilityRulesTest`) |
| Privacy Trackers | Aviso | Aceito | Sentry (crash reporting) sem PII, ver FTR-47; Firebase Performance (FTR-48) sem usuário nem Analytics, URLs sanitizadas |

## Como manter este documento

- Mudou algo de segurança (nova permissão, rota, dependência, criptografia, rede)? Atualize a linha do controle
  afetado **no mesmo PR**.
- Os checklists de PR e de release remetem a este mapa; um controle que passa de Pendente para Atendido deve vir com
  teste ou verificação automática e a evidência listada.
