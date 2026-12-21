package br.com.ftrybe.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import br.com.ftrybe.core.designsystem.R
import br.com.ftrybe.core.designsystem.preview.FTrybePreviews
import br.com.ftrybe.core.designsystem.theme.FTrybeTheme

/** Estado de carregamento em tela cheia, anunciado por leitores de tela via [contentDescription]. */
@Composable
fun FTrybeLoading(
    modifier: Modifier = Modifier,
    contentDescription: String = stringResource(R.string.ds_loading),
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag(FTrybeTestTags.LOADING),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.semantics { this.contentDescription = contentDescription },
        )
    }
}

/** Estado de erro com ação de nova tentativa. */
@Composable
fun FTrybeErrorState(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    message: String = stringResource(R.string.ds_error_message),
    retryLabel: String = stringResource(R.string.ds_retry),
) {
    FTrybeMessageState(
        icon = Icons.Default.Warning,
        message = message,
        modifier = modifier.testTag(FTrybeTestTags.ERROR),
    ) {
        FTrybeButton(
            text = retryLabel,
            onClick = onRetry,
            modifier = Modifier.testTag(FTrybeTestTags.RETRY_BUTTON),
        )
    }
}

/** Estado vazio (sucesso sem conteúdo). */
@Composable
fun FTrybeEmptyState(
    message: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Default.Info,
) {
    FTrybeMessageState(icon = icon, message = message, modifier = modifier.testTag(FTrybeTestTags.EMPTY))
}

@Composable
private fun FTrybeMessageState(
    icon: ImageVector,
    message: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(FTrybeTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(FTrybeTheme.spacing.sm, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Decorativo: a mensagem abaixo já descreve o estado para leitores de tela.
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(FTrybeTheme.sizes.iconLarge),
            tint = FTrybeTheme.colors.onSurfaceVariant,
        )
        Text(text = message, style = FTrybeTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        action?.invoke()
    }
}

@FTrybePreviews
@Composable
private fun FTrybeLoadingPreview() {
    FTrybeTheme(dynamicColor = false) { FTrybeLoading() }
}

@FTrybePreviews
@Composable
private fun FTrybeErrorStatePreview() {
    FTrybeTheme(dynamicColor = false) { FTrybeErrorState(onRetry = {}) }
}

@FTrybePreviews
@Composable
private fun FTrybeEmptyStatePreview() {
    FTrybeTheme(dynamicColor = false) { FTrybeEmptyState(message = "Nada por aqui ainda.") }
}
