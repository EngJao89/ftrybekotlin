package br.com.ftrybe.presentation.security

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import br.com.ftrybe.core.designsystem.component.FTrybeAlertDialog
import br.com.ftrybe.core.designsystem.preview.FTrybePreviews
import br.com.ftrybe.core.designsystem.theme.FTrybeTheme
import br.com.ftrybe.domain.integrity.IntegrityDecision
import br.com.ftrybe.feature.security.R
import br.com.ftrybe.presentation.components.TestTags

/**
 * Informa a decisão do servidor sobre a integridade do app/aparelho (FTR-44). Só comunica: quem bloqueia ou
 * limita é o backend, na própria resposta da operação. `null` ou [IntegrityDecision.ALLOW] não mostram nada.
 */
@Composable
fun IntegrityDecisionNotice(decision: IntegrityDecision?, onDismiss: () -> Unit) {
    val message = when (decision) {
        null, IntegrityDecision.ALLOW -> return
        IntegrityDecision.ALERT -> R.string.integrity_notice_alert_message
        IntegrityDecision.LIMIT -> R.string.integrity_notice_limit_message
        IntegrityDecision.BLOCK -> R.string.integrity_notice_block_message
    }
    FTrybeAlertDialog(
        title = stringResource(R.string.integrity_notice_title),
        message = stringResource(message),
        confirmLabel = stringResource(R.string.integrity_notice_confirm),
        onConfirm = onDismiss,
        onDismiss = onDismiss,
        modifier = Modifier.testTag(TestTags.INTEGRITY_NOTICE),
    )
}

@FTrybePreviews
@Composable
private fun IntegrityDecisionNoticeAlertPreview() {
    FTrybeTheme(dynamicColor = false) { IntegrityDecisionNotice(IntegrityDecision.ALERT, onDismiss = {}) }
}

@FTrybePreviews
@Composable
private fun IntegrityDecisionNoticeLimitPreview() {
    FTrybeTheme(dynamicColor = false) { IntegrityDecisionNotice(IntegrityDecision.LIMIT, onDismiss = {}) }
}

@FTrybePreviews
@Composable
private fun IntegrityDecisionNoticeBlockPreview() {
    FTrybeTheme(dynamicColor = false) { IntegrityDecisionNotice(IntegrityDecision.BLOCK, onDismiss = {}) }
}
