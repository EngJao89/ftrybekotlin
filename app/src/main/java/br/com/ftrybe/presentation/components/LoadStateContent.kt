package br.com.ftrybe.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import br.com.ftrybe.core.designsystem.component.FTrybeEmptyState
import br.com.ftrybe.core.designsystem.component.FTrybeErrorState
import br.com.ftrybe.core.designsystem.component.FTrybeLoading
import br.com.ftrybe.core.designsystem.preview.FTrybePreviews
import br.com.ftrybe.core.designsystem.theme.FTrybeTheme
import br.com.ftrybe.presentation.base.LoadState

/**
 * Renderiza os estados de loading, erro e vazio com os componentes do design system;
 * o conteúdo de sucesso (não vazio) é delegado a [content].
 */
@Composable
fun <T> LoadStateContent(
    state: LoadState<T>,
    onRetry: () -> Unit,
    isEmpty: (T) -> Boolean,
    emptyMessage: String,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    when (state) {
        LoadState.Loading -> FTrybeLoading(modifier)
        LoadState.Error -> FTrybeErrorState(onRetry = onRetry, modifier = modifier)
        is LoadState.Success ->
            if (isEmpty(state.data)) {
                FTrybeEmptyState(message = emptyMessage, modifier = modifier)
            } else {
                content(state.data)
            }
    }
}

@FTrybePreviews
@Composable
private fun LoadStateContentErrorPreview() {
    FTrybeTheme(dynamicColor = false) {
        LoadStateContent<Unit>(LoadState.Error, onRetry = {}, isEmpty = { false }, emptyMessage = "") {}
    }
}
