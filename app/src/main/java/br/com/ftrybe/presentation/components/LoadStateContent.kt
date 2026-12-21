package br.com.ftrybe.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import br.com.ftrybe.R
import br.com.ftrybe.presentation.base.LoadState
import br.com.ftrybe.ui.theme.FTrybeTheme

/**
 * Renderiza os estados de loading, erro e vazio de forma padronizada;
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
        LoadState.Loading -> LoadingContent(modifier)
        LoadState.Error -> ErrorContent(onRetry = onRetry, modifier = modifier)
        is LoadState.Success ->
            if (isEmpty(state.data)) {
                EmptyContent(message = emptyMessage, modifier = modifier)
            } else {
                content(state.data)
            }
    }
}

@Composable
fun LoadingContent(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.state_loading)
    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag(TestTags.LOADING),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.semantics { contentDescription = description },
        )
    }
}

@Composable
fun ErrorContent(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    MessageContent(
        icon = Icons.Default.Warning,
        message = stringResource(R.string.state_error),
        modifier = modifier.testTag(TestTags.ERROR),
    ) {
        // Button já garante a área de toque mínima de 48dp.
        Button(onClick = onRetry, modifier = Modifier.testTag(TestTags.RETRY_BUTTON)) {
            Text(stringResource(R.string.action_retry))
        }
    }
}

@Composable
fun EmptyContent(message: String, modifier: Modifier = Modifier) {
    MessageContent(
        icon = Icons.Default.Info,
        message = message,
        modifier = modifier.testTag(TestTags.EMPTY),
    )
}

@Composable
private fun MessageContent(
    icon: ImageVector,
    message: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Decorativo: a mensagem abaixo já descreve o estado para leitores de tela.
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        action?.invoke()
    }
}

@Preview(showBackground = true, name = "Loading")
@Composable
private fun LoadingContentPreview() {
    FTrybeTheme(dynamicColor = false) { LoadingContent() }
}

@Preview(showBackground = true, name = "Error")
@Composable
private fun ErrorContentPreview() {
    FTrybeTheme(dynamicColor = false) { ErrorContent(onRetry = {}) }
}

@Preview(showBackground = true, name = "Empty")
@Composable
private fun EmptyContentPreview() {
    FTrybeTheme(dynamicColor = false) { EmptyContent(message = "Nada por aqui ainda.") }
}
