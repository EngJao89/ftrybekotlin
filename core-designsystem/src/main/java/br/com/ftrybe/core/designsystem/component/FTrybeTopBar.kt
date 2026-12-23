package br.com.ftrybe.core.designsystem.component

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import br.com.ftrybe.core.designsystem.R
import br.com.ftrybe.core.designsystem.preview.FTrybePreviews
import br.com.ftrybe.core.designsystem.theme.FTrybeTheme

/**
 * Barra superior padrão. O título é marcado como `heading` para leitores de tela.
 *
 * @param onNavigateBack quando informado, exibe o botão "Voltar".
 * @param actions ações à direita; use [FTrybeTopBarAction].
 * @param windowInsets passe `WindowInsets(0)` quando a tela já estiver dentro de um scaffold que
 *   consome a status bar (ex.: abas do `MainScreen`), evitando espaçamento duplicado.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FTrybeTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onNavigateBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
) {
    TopAppBar(
        modifier = modifier,
        windowInsets = windowInsets,
        title = {
            Text(
                text = title,
                style = FTrybeTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() },
            )
        },
        navigationIcon = {
            if (onNavigateBack != null) {
                IconButton(onClick = onNavigateBack, modifier = Modifier.testTag(FTrybeTestTags.TOP_BAR_BACK)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.ds_navigate_back),
                    )
                }
            }
        },
        actions = actions,
    )
}

/** Ação com ícone para [FTrybeTopBar]. [contentDescription] é obrigatório (acessibilidade). */
@Composable
fun FTrybeTopBarAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(imageVector = icon, contentDescription = contentDescription)
    }
}

@FTrybePreviews
@Composable
private fun FTrybeTopBarPreview() {
    FTrybeTheme(dynamicColor = false) {
        FTrybeTopBar(title = "Destaques")
    }
}

@FTrybePreviews
@Composable
private fun FTrybeTopBarWithActionsPreview() {
    FTrybeTheme(dynamicColor = false) {
        FTrybeTopBar(
            title = "Detalhes",
            onNavigateBack = {},
            actions = {
                FTrybeTopBarAction(icon = Icons.Default.Settings, contentDescription = "Configurações", onClick = {})
            },
        )
    }
}
