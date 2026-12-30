# ADR-001: MVI em telas com estado complexo

- **Status:** Aceito
- **Data:** 2026-12-30
- **Tarefa:** FTR-27
- **Spike:** `spike/mvi-evaluation`

## Contexto

O app usa MVVM unidirecional: a UI envia `UiEvent`, o `BaseViewModel` atualiza `uiState` (`StateFlow`) e
emite `UiEffect` (`Channel`). Home, Explore e Welcome têm poucos estados (loading, sucesso, vazio, erro).
O Perfil é a tela mais composta: carga assíncrona, retry, slot de privacidade e dados pessoais.

A tarefa pede comparar MVVM e MVI em telas com muitos estados e eventos e decidir quando adotar MVI.

## Decisão

Manter **MVVM unidirecional** (`BaseViewModel`) como padrão das features. Adotar **MVI**
(`Intent` / `State` / `Effect` + reducer puro) só quando a tela tiver estados concorrentes, vários
resultados assíncronos misturados com ações do usuário, ou quando o reducer isolado pagar o custo
extra de intenções internas.

A POC funcional fica no Perfil: `ProfileViewModel` estende `BaseMviViewModel`, as intenções passam por
`process()`, e `reduceProfile` é puro. Home, Explore e Welcome continuam em MVVM.

## Comparação

| Critério | MVVM (`BaseViewModel`) | MVI (POC do Perfil) |
| --- | --- | --- |
| Entrada | `onEvent` / `handleEvent` | `process(intent)` em fila sequencial |
| Estado | `setState { copy(...) }` no handler | reducer puro `(state, intent) → state` |
| Resultado assíncrono | o próprio `load()` chama `setState` | intenções `ProfileLoaded` / `LoadFailed` |
| Efeito | `sendEffect` no handler | o reducer devolve a lista de efeitos |
| Teste | Turbine no ViewModel | reducer sem corrotina + Turbine na store |
| Boilerplate | menor em telas de carga/retry | intenções extras e mapeamento UI → intent |

### Legibilidade

No MVVM, o fluxo de uma tela simples cabe em um `when` e um `load()`. No MVI, o reducer deixa explícito
cada transição, o que ajuda quando há muitos ramos. No Perfil atual o ganho é pequeno: a tela continua
com loading, sucesso, vazio, erro e retry.

### Testabilidade

O reducer do Perfil é testado sem `runTest` nem dispatcher. A store ainda precisa de Turbine e
`MainDispatcherRule`, como o ViewModel MVVM. O MVVM já era testável; o MVI só isola melhor a transição
de estado.

### Boilerplate

A POC adiciona `ProfileIntent` (incluindo resultado da carga), `ProfileReducer`, `BaseMviViewModel` e o
mapeamento `ProfileUiEvent` → `ProfileIntent` na Route. Para Home ou Explore esse custo não se paga.

## Consequências

- Novas telas simples seguem `BaseViewModel` (State / Event / Effect).
- Telas futuras com formulário, wizard, filtros combinados ou várias cargas paralelas podem usar
  `BaseMviViewModel`.
- A POC do Perfil permanece no spike como referência; a migração das outras telas não faz parte desta
  decisão.
- `BaseMviViewModel` processa intenções em `viewModelScope` (cancelamento estruturado) e não usa
  `GlobalScope`.

## Alternativas consideradas

1. **Migrar todas as telas para MVI agora.** Descartado: as telas atuais são simples e o MVVM já é
   unidirecional.
2. **Manter só MVVM, sem POC.** Descartado: a tarefa pede uma prova de conceito funcional.
3. **MVI com biblioteca externa.** Descartado: o contrato interno reutiliza `StateFlow` / `Channel` já
   padronizados em `presentation/mvi`.
