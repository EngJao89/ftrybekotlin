package br.com.ftrybe.presentation.security

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.ftrybe.core.designsystem.component.FTrybeAlertDialog
import br.com.ftrybe.core.designsystem.preview.FTrybePreviews
import br.com.ftrybe.core.designsystem.theme.FTrybeTheme
import br.com.ftrybe.feature.security.R
import br.com.ftrybe.presentation.components.TestTags
import org.koin.compose.viewmodel.koinViewModel

/**
 * Aviso dispensável exibido quando os sinais de integridade somam risco alto, e o aviso da decisão do servidor
 * sobre a Play Integrity API (FTR-44). No máximo um diálogo por vez.
 */
@Composable
fun DeviceIntegrityWarningRoute(viewModel: SecurityViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    DeviceIntegrityWarning(
        visible = state.showWarning,
        onDismiss = { viewModel.onEvent(SecurityUiEvent.DismissWarning) },
    )
    IntegrityDecisionNotice(
        decision = state.integrityNotice,
        onDismiss = { viewModel.onEvent(SecurityUiEvent.DismissIntegrityNotice) },
    )
}

@Composable
fun DeviceIntegrityWarning(visible: Boolean, onDismiss: () -> Unit) {
    if (!visible) return
    FTrybeAlertDialog(
        title = stringResource(R.string.security_warning_title),
        message = stringResource(R.string.security_warning_message),
        confirmLabel = stringResource(R.string.security_warning_confirm),
        onConfirm = onDismiss,
        onDismiss = onDismiss,
        modifier = Modifier.testTag(TestTags.SECURITY_WARNING),
    )
}

@FTrybePreviews
@Composable
private fun DeviceIntegrityWarningPreview() {
    FTrybeTheme(dynamicColor = false) { DeviceIntegrityWarning(visible = true, onDismiss = {}) }
}
