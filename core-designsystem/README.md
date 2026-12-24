# core-designsystem

Design system do FTrybe (FTR-29): tema, tokens e componentes Compose reutilizáveis. As features do app
montam a UI **apenas** com o que está aqui. Isso é verificado por testes (ver [Guardrails](#guardrails)).

```kotlin
// build.gradle.kts de um módulo (o plugin `ftrybe.android.feature` já adiciona esta dependência às features)
implementation(project(":core-designsystem"))
```

## Estrutura

```
br.com.ftrybe.core.designsystem
├── theme/       # FTrybeTheme (composable + objeto de tokens), cores, tipografia, formas, espaçamento, tamanhos
├── component/   # Componentes FTrybe* + FTrybeTestTags
└── preview/     # @FTrybePreviews (multipreview claro + escuro)
```

## Tema e tokens

Envolva a UI em `FTrybeTheme { ... }` (já feito em `MainActivity`). Leia os tokens pelo objeto `FTrybeTheme`:

| Token | Acesso | Exemplo |
| --- | --- | --- |
| Cores (Material 3, claro/escuro, `dynamicColor` no Android 12+) | `FTrybeTheme.colors` | `FTrybeTheme.colors.onSurfaceVariant` |
| Tipografia | `FTrybeTheme.typography` | `FTrybeTheme.typography.titleLarge` |
| Formas | `FTrybeTheme.shapes` | `FTrybeTheme.shapes.medium` |
| Espaçamento (grade de 4dp): `xxs` 4, `xs` 8, `sm` 12, `md` 16, `lg` 24, `xl` 32 | `FTrybeTheme.spacing` | `Modifier.padding(FTrybeTheme.spacing.md)` |
| Tamanhos: ícones, avatar, alvo de toque mínimo (48dp) | `FTrybeTheme.sizes` | `FTrybeTheme.sizes.iconLarge` |

Não use `MaterialTheme`, `Color(0x...)` nem `dp` literais nas features.

## Componentes

| Componente | Uso |
| --- | --- |
| `FTrybeButton` | Ação; `variant = Primary` (padrão), `Secondary` (outlined) ou `Text`; `leadingIcon` opcional |
| `FTrybeTextField` | Campo outlined com `label`, `supportingText`, `errorMessage` (marca erro) e `isPassword` (com mostrar/ocultar) |
| `FTrybeCard` | Card com padding do tema; overload `title`/`description` ou slot livre; clicável com `onClick` |
| `FTrybeTopBar` / `FTrybeTopBarAction` | Barra superior com título `heading`, voltar opcional (`onNavigateBack`) e ações |
| `FTrybeLoading` | Loading em tela cheia, anunciado a leitores de tela |
| `FTrybeErrorState` | Mensagem de erro + botão "Tentar novamente" (`onRetry`) |
| `FTrybeEmptyState` | Estado vazio com mensagem |
| `FTrybeListItem` | Linha de lista (título + apoio) com divisor |
| `FTrybeAvatar` | Avatar circular com a inicial do nome (`contentDescription` obrigatório) |
| `FTrybeNavigationBar` / `FTrybeNavigationBarItem` | Navegação inferior |
| `FTrybeScaffold` | Estrutura de tela (top bar, bottom bar, snackbar) |
| `FTrybeAlertDialog` | Diálogo com confirmação e dispensa opcional |

Exemplo (tela de feature):

```kotlin
Column(modifier = modifier.fillMaxSize()) {
    FTrybeTopBar(title = stringResource(R.string.home_title), windowInsets = WindowInsets(0))
    LoadStateContent(state = state.content, onRetry = { onEvent(Retry) }, isEmpty = { it.isEmpty() },
        emptyMessage = stringResource(R.string.home_empty)) { items ->
        LazyColumn(contentPadding = PaddingValues(FTrybeTheme.spacing.md)) {
            items(items, key = { it.id }) { FTrybeCard(title = it.title, description = it.description) }
        }
    }
}
```

- Telas dentro do `MainScreen` (que já tem `FTrybeScaffold`) usam `FTrybeTopBar(windowInsets = WindowInsets(0))`
  para não duplicar o espaço da status bar.
- `Text` (material3) segue permitido para textos simples, sempre com estilo de `FTrybeTheme.typography`.
- Testes de UI: use `FTrybeTestTags` (loading, erro, retry, vazio, voltar, erro de campo, botões de diálogo).

## Previews

Todo componente público e toda `*Screen` têm preview com `@FTrybePreviews` (claro + escuro):

```kotlin
@FTrybePreviews
@Composable
private fun FTrybeButtonPreview() {
    FTrybeTheme(dynamicColor = false) { FTrybeButton(text = "Salvar", onClick = {}) }
}
```

## Como adicionar um componente

1. Verifique se um componente existente (ou um novo parâmetro) resolve o caso.
2. Crie `component/FTrybe<Nome>.kt`, envolvendo o Material 3 e usando apenas tokens de `FTrybeTheme`.
3. API: nome com prefixo `FTrybe`, parâmetro `modifier: Modifier = Modifier`, textos recebidos por parâmetro
   (strings padrão em `res/values/strings.xml` do módulo), ícones decorativos com `contentDescription = null`.
4. Adicione um `@FTrybePreviews` cobrindo as variações principais.
5. Se o componente tiver elementos que os testes precisam encontrar, adicione a tag em `FTrybeTestTags` e
   cubra com um teste em `src/androidTest` (`FTrybeComponentsTest`).
6. Documente-o na tabela acima.

## Guardrails

| Teste | Garante |
| --- | --- |
| `DesignSystemComponentRulesTest` (este módulo) | Componentes públicos com prefixo `FTrybe`, `modifier: Modifier = Modifier`, preview no mesmo arquivo e sem logs |
| `DesignSystemUsageRulesTest` (app) | Features sem Material 3 direto (exceto `Text` e `SnackbarHostState`), sem `MaterialTheme`/`Color(0x)`/`dp` literais, sem `@Preview` cru, toda `*Screen` com `@FTrybePreviews` |
| `FTrybeThemeColorSchemeTest` | Paletas clara e escura distintas e com contraste |
| `FTrybeComponentsTest` (androidTest) | Comportamento dos componentes (clique, erro, retry, diálogo, voltar) |

```bash
./gradlew test                          # guardrails + testes unitários
./gradlew connectedDebugAndroidTest     # testes de UI (app + design system) em emulador
```
