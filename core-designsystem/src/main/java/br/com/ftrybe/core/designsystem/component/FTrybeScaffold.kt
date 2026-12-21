package br.com.ftrybe.core.designsystem.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import br.com.ftrybe.core.designsystem.preview.FTrybePreviews
import br.com.ftrybe.core.designsystem.theme.FTrybeTheme

/**
 * Estrutura base de tela: top bar, bottom bar e snackbar opcionais.
 * Aplique o `PaddingValues` recebido em [content] para não ficar sob as barras.
 */
@Composable
fun FTrybeScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHostState: SnackbarHostState? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        modifier = modifier,
        topBar = topBar,
        bottomBar = bottomBar,
        snackbarHost = { snackbarHostState?.let { SnackbarHost(it) } },
        content = content,
    )
}

@FTrybePreviews
@Composable
private fun FTrybeScaffoldPreview() {
    FTrybeTheme(dynamicColor = false) {
        FTrybeScaffold(
            topBar = { FTrybeTopBar(title = "Título") },
            snackbarHostState = remember { SnackbarHostState() },
        ) { padding ->
            Text(text = "Conteúdo", modifier = Modifier.padding(padding))
        }
    }
}
