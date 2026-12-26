# Checklist de segurança por PR

Versão estendida do checklist de `.github/pull_request_template.md`. O autor marca os itens que se aplicam ao PR
e o revisor confere. Itens que não se aplicam podem ser marcados com "N/A" e uma frase de justificativa. Cada item
cita o controle do [mapa MASVS](MASVS.md) e, quando existir, o teste que já o verifica.

Perfil do projeto: **MASVS L2**. Se o PR só altera documentação ou testes, escreva "sem impacto em segurança".

## 1. Dados e armazenamento (STORAGE, CRYPTO)

- [ ] Dados pessoais, tokens e credenciais só são persistidos via `SecureStorage` (nunca `SharedPreferences`,
  arquivos ou banco em claro). Teste: `DataProtectionRulesTest`.
- [ ] Nenhum segredo, chave, DSN ou token foi escrito no código, em `strings.xml` ou em arquivos versionados.
- [ ] Criptografia nova usa algoritmos atuais (AES-GCM, ECDSA P-256/SHA-256) com chave no Android Keystore; nada de
  MD5, SHA-1, DES, ECB ou IV fixo.
- [ ] Backup continua desativado e sem `<include>` nas regras de backup.

## 2. Logs, privacidade e LGPD (STORAGE-2, PRIVACY)

- [ ] Logs usam apenas `AppLogger` e não carregam dados pessoais, tokens ou senhas. Teste:
  `SecurityHardeningRulesTest`, `DataProtectionRulesTest`.
- [ ] Todo dado novo coletado do usuário/aparelho está justificado (finalidade), minimizado e, se identificar a
  pessoa ou o aparelho, só é coletado com consentimento. Teste: `AntifraudRulesTest`.
- [ ] Nenhuma permissão nova no manifesto sem justificativa no PR (e sem `ACCESS_FINE_LOCATION`/localização em
  segundo plano).

## 3. Rede e autenticação (NETWORK, AUTH)

- [ ] Chamadas HTTP usam o `OkHttpClient` do Koin (`SecureHttpClientFactory`), somente `https://`.
- [ ] Chamadas críticas (login, pagamento, alteração de dados) usam `sensitiveAction(...)` (antifraude e Play
  Integrity). O veredito da Play Integrity só é decodificado e avaliado no backend, e o nonce vem do servidor
  ([PLAY_INTEGRITY.md](PLAY_INTEGRITY.md)). Teste: `PlayIntegrityRulesTest`.
- [ ] Não há `TrustManager`/`HostnameVerifier` customizados nem cleartext. Se houver *pinning*, tem pin de backup.
- [ ] Autorização e decisões de risco acontecem no servidor, nunca só no app.

## 4. Plataforma e UI (PLATFORM)

- [ ] Componentes novos no manifesto (`Activity`, `Service`, `Receiver`, `Provider`) não são `exported` sem
  necessidade, e os `intent-filter`/deep links validam o que recebem.
- [ ] Nova rota declara `requiresSecureScreen` (`true` para dados sensíveis) e está em `AppRoute.all`.
- [ ] Não foi adicionada `WebView` (se foi: sem `addJavascriptInterface`, JavaScript desativado por padrão e só
  conteúdo confiável) e a linha PLATFORM-2 do MASVS foi atualizada.

## 5. Código, dependências e resiliência (CODE, RESILIENCE)

- [ ] Dependência nova ou atualizada vem de repositório oficial, tem versão fixa em `gradle/libs.versions.toml` e
  não tem CVE conhecida. Dependências com reflexão foram testadas no build de release.
- [ ] Entradas não confiáveis (deep links, respostas de API, intents, arquivos) são validadas e têm teste.
- [ ] R8 continua ativo: nenhuma regra `-dontobfuscate`/`-dontshrink`/`-dontoptimize` nem
  `-keep class br.com.ftrybe.** { *; }`; keep rules novas são restritas e comentadas.
- [ ] Release não debuggable; novos sinais de risco entram em `SecuritySignal` com peso coerente.

## 6. Verificações automáticas (devem estar verdes)

- [ ] `./gradlew ktlintCheck lint test assembleRelease` (inclui `SecurityHardeningRulesTest`,
  `SecurityGuidelinesRulesTest` e `verifyReleaseObfuscation`).
- [ ] Check `mobsf` do CI sem achados novos de severidade alta, ou justificativa em "Achados aceitos" do
  [MASVS.md](MASVS.md).

## 7. Documentação

- [ ] O [mapa MASVS](MASVS.md) foi atualizado se algum controle mudou de status.
- [ ] O `README.md` foi atualizado se uma proteção foi adicionada, alterada ou removida.
