package br.com.ftrybe.presentation.security

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.ftrybe.R
import br.com.ftrybe.presentation.components.TestTags
import org.koin.compose.viewmodel.koinViewModel

/** Aviso dispensável exibido quando os sinais de integridade somam risco alto. */
@Composable
fun DeviceIntegrityWarningRoute(viewModel: SecurityViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    DeviceIntegrityWarning(
        visible = state.showWarning,
        onDismiss = { viewModel.onEvent(SecurityUiEvent.DismissWarning) },
    )
}

@Composable
fun DeviceIntegrityWarning(visible: Boolean, onDismiss: () -> Unit) {
    if (!visible) return
    AlertDialog(
        modifier = Modifier.testTag(TestTags.SECURITY_WARNING),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.security_warning_title)) },
        text = { Text(stringResource(R.string.security_warning_message)) },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag(TestTags.SECURITY_WARNING_CONFIRM),
            ) { Text(stringResource(R.string.security_warning_confirm)) }
        },
    )
}
