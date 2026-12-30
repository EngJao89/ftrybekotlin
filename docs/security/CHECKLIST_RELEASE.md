# Checklist de segurança por release

Execute antes de criar a tag `vMAJOR.MINOR.PATCH` (ver "Versionamento por tag" no `README.md`). Quem publica marca
cada item no PR `develop` -> `main` do release (o template já traz esta lista) e guarda as evidências (links dos
jobs e do relatório do MobSF). Perfil do projeto: **MASVS L2** ([mapa](MASVS.md)).

## 1. Pipeline e verificações automáticas

- [ ] O check `build` está verde em `develop`: `ktlintCheck`, `lint`, `test` (inclui `SecurityHardeningRulesTest` e
  `SecurityGuidelinesRulesTest`), cobertura mínima e `assembleRelease` com `verifyReleaseObfuscation`.
- [ ] O check `ui-tests` está verde (fluxos principais, aviso de integridade e consentimento).
- [ ] O check `mobsf` está verde e o relatório foi revisado. Nenhum achado de severidade alta novo; os aceitos estão
  em "Achados aceitos" do [MASVS.md](MASVS.md) com motivo e data de revisão.
- [ ] Não há PRs do Dependabot de segurança abertos e sem triagem (CODE-3).

## 2. Build e assinatura

- [ ] O release é gerado só pelo `release.yml` (tag), com o keystore vindo de secret; nenhum `.jks` no repositório.
- [ ] `FTRYBE_SIGNING_SHA256` está configurado (Variables do GitHub) para ativar a verificação de assinatura em
  runtime (RESILIENCE-2). Com Play App Signing, use o certificado de assinatura do app do Play Console.
- [ ] O APK/AAB é `release`, não debuggable e ofuscado (`verifyReleaseObfuscation` passou). O `mapping.txt` do R8 foi
  arquivado para desofuscar stack traces.
- [ ] `SENTRY_DSN`/`SENTRY_AUTH_TOKEN` vêm de secrets e o mapping foi enviado (ou o motivo do pulo está registrado).
- [ ] `PLAY_INTEGRITY_CLOUD_PROJECT_NUMBER` e `PLAY_INTEGRITY_NONCE_URL` estão configurados (Variables do GitHub), com
  o projeto do Google Cloud vinculado no Play Console e o backend validando o veredito (RESILIENCE-1,
  [PLAY_INTEGRITY.md](PLAY_INTEGRITY.md)).

## 3. Comportamento no APK de release

Em um aparelho real com o APK/AAB de release:

- [ ] O app abre e navega pelas abas sem crash (confirma que o R8 não quebrou reflexão/serialização).
- [ ] Capturas de tela estão bloqueadas nas rotas sensíveis (`FLAG_SECURE`, ex.: Perfil).
- [ ] Não há logs do app no `adb logcat` (logs de release desativados).
- [ ] O pedido de consentimento antifraude aparece uma vez e a revogação no Perfil funciona.
- [ ] Em aparelho com root/emulador, o aviso de integridade só aparece com risco alto e pode ser dispensado.
- [ ] Uma operação sensível envia `X-FTrybe-Integrity-Token` e o aviso da decisão do servidor (`alert`/`limit`/`block`)
  aparece quando o backend a devolve.
- [ ] `adb backup`/transferência não extrai dados do app (`allowBackup=false`).

## 4. Privacidade e Play Store

- [ ] A ficha de *Data safety* do Play Console reflete a coleta real (localização aproximada com consentimento,
  identificador do app, dados de falha/diagnóstico do Sentry e métricas de performance do Firebase).
- [ ] A política de privacidade está publicada e linkada (PRIVACY-3).
- [ ] As permissões do manifesto final (`aapt dump permissions`) batem com as esperadas e não incluem localização
  precisa.

## 5. Pendências de segurança do release

- [ ] As lacunas abertas do [MASVS.md](MASVS.md) foram revisadas: o que bloqueia este release? (ex.: NETWORK-2 e
  CODE-2 antes do primeiro release público com API real.)
- [ ] O `minSdk` foi reavaliado (CODE-1).
