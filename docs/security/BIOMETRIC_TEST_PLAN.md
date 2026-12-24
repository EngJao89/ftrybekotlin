# Roteiro de testes: Keystore e autenticação biométrica (FTR-41)

O diálogo biométrico e o comportamento do Keystore dependem de hardware, do fabricante e da versão do Android.
Os testes automáticos cobrem a lógica (`KeystoreAuthenticatedVaultTest`, `BiometricAuthRulesTest`) e, em
aparelho/emulador com bloqueio de tela, as propriedades da chave (`KeystoreAuthKeyStoreInstrumentedTest`). **O que
está abaixo precisa ser feito por uma pessoa em aparelhos reais** antes de uma tela passar a usar o cofre.

> Status atual: **não executado em aparelhos reais.** Registre o resultado na tabela do fim e anexe-a ao PR/release.

## Preparação

O app ainda não tem tela que use o cofre. Para exercitar o fluxo, use uma tela/botão temporário (não commitado) ou um
teste instrumentado manual que chame `ProtectSecretUseCase`, `RevealSecretUseCase` e `ClearProtectedSecretsUseCase`
(injetados pelo Koin). Para os testes instrumentados da chave:

```bash
./gradlew connectedDebugAndroidTest --tests "br.com.ftrybe.data.security.biometric.*"
```

Eles são ignorados (`assume`) se o aparelho não tiver PIN/padrão/senha.

## Matriz de aparelhos

| Cenário de aparelho | Por que testar |
| --- | --- |
| Android 8.0 a 10 (API 26-29) com digital | Só biometria forte; o fallback para PIN **não** existe com `CryptoObject` nessas versões |
| Android 11+ (API 30+) com digital ou face | Biometria forte **ou** PIN/padrão/senha |
| Aparelho com StrongBox (ex.: Pixel 3+) | Chave deve ser criada no StrongBox (`AuthKeyInfo.strongBoxBacked`) |
| Aparelho sem StrongBox, de outro fabricante (Samsung, Xiaomi, Motorola) | Retorno ao TEE; comportamento dos diálogos varia por OEM |
| Aparelho só com PIN (sem biometria cadastrada) | Android 11+: deve funcionar com PIN. Android 8-10: `Unavailable(NOT_ENROLLED)` |
| Aparelho sem bloqueio de tela | `Unavailable`; nada é gravado e a chave não é criada |

## Casos de teste

| # | Passos | Resultado esperado |
| --- | --- | --- |
| 1 | Proteger um segredo e revelá-lo com a digital | Diálogo aparece nas duas operações; o segredo volta idêntico |
| 2 | Revelar o segredo e **cancelar** o diálogo | `Cancelled`; o segredo continua guardado |
| 3 | Errar a digital várias vezes até o bloqueio | `LockedOut`; o app não trava nem repete o diálogo sozinho |
| 4 | Android 11+: usar **PIN/padrão** no lugar da biometria | Operação conclui (fallback); `Success` |
| 5 | Android 8-10: o diálogo mostra botão de cancelar (sem PIN) | Sem opção de PIN, como documentado |
| 6 | Cadastrar **nova digital** depois de proteger um segredo | Revelar devolve `KeyInvalidated`; chave e segredos antigos são apagados; proteger de novo funciona |
| 7 | Remover o bloqueio de tela depois de proteger um segredo | Chave invalidada pelo sistema: revelar devolve `KeyInvalidated` |
| 8 | Remover **todas** as biometrias com PIN ainda ativo | No Android 11+ ainda funciona com PIN; nos anteriores, `Unavailable` |
| 9 | Mandar o app para segundo plano com o diálogo aberto e voltar | Sem crash; diálogo cancelado/retomado e resultado coerente |
| 10 | Girar a tela com o diálogo aberto | Sem crash; resultado coerente |
| 11 | Chamar o cofre com o app em segundo plano | `Failed` (sem Activity visível), sem crash |
| 12 | Instalar por cima (atualização) e revelar | Segredo continua acessível (o alias da chave não muda) |
| 13 | `adb shell run-as br.com.ftrybe` (build debug) e inspecionar `files/datastore` | Nada legível; o segredo não aparece em claro |
| 14 | Verificar o logcat durante os casos 1-12 | Nenhum segredo, nome de segredo ou IV registrado |

## Registro dos resultados

| Aparelho | Android | Digital/face | StrongBox | Casos aprovados | Casos reprovados / observações | Data | Quem |
| --- | --- | --- | --- | --- | --- | --- | --- |
| _a preencher_ | | | | | | | |
