## O que muda

<!-- Resumo e link da task (ex.: FTR-40). -->

## Checklist de segurança (OWASP MASVS L2)

Detalhes e testes de cada item em [`docs/security/CHECKLIST_PR.md`](../docs/security/CHECKLIST_PR.md) e no
[mapa MASVS](../docs/security/MASVS.md). Item que não se aplica: marque e escreva "N/A" com o motivo. PR só de
documentação/testes: escreva "sem impacto em segurança" aqui e pule a lista.

- [ ] **Dados**: dados sensíveis só via `SecureStorage`; nenhum segredo/token/DSN no código; criptografia atual com chave no Keystore
- [ ] **Logs e privacidade**: só `AppLogger`, sem dados pessoais; coleta nova justificada, minimizada e com consentimento se identificar a pessoa/aparelho
- [ ] **Rede**: só `https://` pelo `OkHttpClient` do Koin; chamadas críticas com `sensitiveAction(...)`; sem `TrustManager`/cleartext
- [ ] **Plataforma/UI**: sem novo componente `exported` desnecessário; nova rota declara `requiresSecureScreen`; sem `WebView` sem revisão
- [ ] **Dependências**: versão fixa em `gradle/libs.versions.toml`, de fonte oficial e sem CVE conhecida
- [ ] **Entradas não confiáveis** (deep links, API, intents) validadas e testadas
- [ ] **R8/release**: ofuscação intacta (sem `-dontobfuscate`/`-keep class br.com.ftrybe.**`); release não debuggable
- [ ] **Verificações**: `./gradlew ktlintCheck lint test assembleRelease` verde e check `mobsf` sem achado alto novo
- [ ] **Docs**: [`docs/security/MASVS.md`](../docs/security/MASVS.md) e `README.md` atualizados se um controle mudou

## Somente PR de release (`develop` -> `main`)

Siga [`docs/security/CHECKLIST_RELEASE.md`](../docs/security/CHECKLIST_RELEASE.md) e marque:

- [ ] Pipeline completo verde (`build`, `ui-tests`, `mobsf`) e relatório do MobSF revisado
- [ ] Assinatura (`FTRYBE_SIGNING_SHA256`), `mapping.txt` arquivado e segredos só em secrets
- [ ] APK/AAB de release testado em aparelho real (sem crash, `FLAG_SECURE`, sem logs, consentimento)
- [ ] *Data safety* e política de privacidade do Play Console conferidas
- [ ] Lacunas abertas do mapa MASVS revisadas (o que bloqueia este release?)
