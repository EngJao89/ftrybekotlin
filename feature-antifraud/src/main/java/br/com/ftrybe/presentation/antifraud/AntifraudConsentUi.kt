package br.com.ftrybe.presentation.antifraud

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.ftrybe.feature.antifraud.R
import br.com.ftrybe.core.designsystem.component.FTrybeAlertDialog
import br.com.ftrybe.core.designsystem.component.FTrybeButton
import br.com.ftrybe.core.designsystem.component.FTrybeButtonVariant
import br.com.ftrybe.core.designsystem.preview.FTrybePreviews
import br.com.ftrybe.core.designsystem.theme.FTrybeTheme
import br.com.ftrybe.domain.antifraud.ConsentStatus
import br.com.ftrybe.presentation.components.TestTags
import org.koin.compose.viewmodel.koinViewModel

/** Pedido de consentimento exibido uma única vez, até o usuário decidir. */
@Composable
fun AntifraudConsentRoute(viewModel: AntifraudConsentViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val grant = rememberGrantConsent { viewModel.onEvent(AntifraudConsentUiEvent.Grant) }
    AntifraudConsentPrompt(
        visible = state.showPrompt,
        onAccept = grant,
        onDecline = { viewModel.onEvent(AntifraudConsentUiEvent.Deny) },
    )
}

/** Opção do Perfil para conceder ou revogar o consentimento depois da primeira decisão. */
@Composable
fun AntifraudConsentSettingRoute(
    modifier: Modifier = Modifier,
    viewModel: AntifraudConsentViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val grant = rememberGrantConsent { viewModel.onEvent(AntifraudConsentUiEvent.Grant) }
    AntifraudConsentSetting(
        status = state.status,
        onGrant = grant,
        onRevoke = { viewModel.onEvent(AntifraudConsentUiEvent.Deny) },
        modifier = modifier,
    )
}

/**
 * Ao conceder, pede também a permissão de localização aproximada (opcional: negá-la só deixa a
 * localização de fora dos sinais).
 */
@Composable
private fun rememberGrantConsent(onGranted: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    return {
        onGranted()
        val permission = Manifest.permission.ACCESS_COARSE_LOCATION
        if (ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(permission)
        }
    }
}

@Composable
fun AntifraudConsentPrompt(
    visible: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!visible) return
    FTrybeAlertDialog(
        title = stringResource(R.string.antifraud_consent_title),
        message = stringResource(R.string.antifraud_consent_message),
        confirmLabel = stringResource(R.string.antifraud_consent_accept),
        dismissLabel = stringResource(R.string.antifraud_consent_decline),
        onConfirm = onAccept,
        onDismiss = onDecline,
        modifier = modifier.testTag(TestTags.ANTIFRAUD_CONSENT_PROMPT),
    )
}

@Composable
fun AntifraudConsentSetting(
    status: ConsentStatus?,
    onGrant: () -> Unit,
    onRevoke: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (status == null) return
    val granted = status == ConsentStatus.GRANTED
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(TestTags.ANTIFRAUD_CONSENT_SETTING),
        verticalArrangement = Arrangement.spacedBy(FTrybeTheme.spacing.xs),
    ) {
        Text(text = stringResource(R.string.antifraud_setting_title), style = FTrybeTheme.typography.titleMedium)
        Text(
            text = stringResource(
                if (granted) R.string.antifraud_setting_granted else R.string.antifraud_setting_denied,
            ),
            style = FTrybeTheme.typography.bodyMedium,
            color = FTrybeTheme.colors.onSurfaceVariant,
        )
        FTrybeButton(
            text = stringResource(
                if (granted) R.string.antifraud_setting_revoke else R.string.antifraud_setting_grant,
            ),
            onClick = if (granted) onRevoke else onGrant,
            variant = FTrybeButtonVariant.Secondary,
            modifier = Modifier.testTag(TestTags.ANTIFRAUD_CONSENT_TOGGLE),
        )
    }
}

@FTrybePreviews
@Composable
private fun AntifraudConsentPromptPreview() {
    FTrybeTheme(dynamicColor = false) { AntifraudConsentPrompt(visible = true, onAccept = {}, onDecline = {}) }
}

@FTrybePreviews
@Composable
private fun AntifraudConsentSettingPreview() {
    FTrybeTheme(dynamicColor = false) {
        Column(verticalArrangement = Arrangement.spacedBy(FTrybeTheme.spacing.md)) {
            AntifraudConsentSetting(ConsentStatus.GRANTED, onGrant = {}, onRevoke = {})
            AntifraudConsentSetting(ConsentStatus.DENIED, onGrant = {}, onRevoke = {})
        }
    }
}
