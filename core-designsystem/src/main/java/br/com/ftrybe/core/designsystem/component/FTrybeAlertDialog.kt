package br.com.ftrybe.core.designsystem.component

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import br.com.ftrybe.core.designsystem.preview.FTrybePreviews
import br.com.ftrybe.core.designsystem.theme.FTrybeTheme

/**
 * Diálogo de alerta padrão. O botão de dispensa só aparece quando [dismissLabel] é informado;
 * tocar fora do diálogo chama [onDismiss].
 */
@Composable
fun FTrybeAlertDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissLabel: String? = null,
) {
    AlertDialog(
        modifier = modifier,
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            FTrybeButton(
                text = confirmLabel,
                onClick = onConfirm,
                variant = FTrybeButtonVariant.Text,
                modifier = Modifier.testTag(FTrybeTestTags.DIALOG_CONFIRM),
            )
        },
        dismissButton = dismissLabel?.let {
            {
                FTrybeButton(
                    text = it,
                    onClick = onDismiss,
                    variant = FTrybeButtonVariant.Text,
                    modifier = Modifier.testTag(FTrybeTestTags.DIALOG_DISMISS),
                )
            }
        },
    )
}

@FTrybePreviews
@Composable
private fun FTrybeAlertDialogPreview() {
    FTrybeTheme(dynamicColor = false) {
        FTrybeAlertDialog(
            title = "Segurança do dispositivo",
            message = "Detectamos sinais de modificação no dispositivo.",
            confirmLabel = "Entendi",
            dismissLabel = "Cancelar",
            onConfirm = {},
            onDismiss = {},
        )
    }
}
