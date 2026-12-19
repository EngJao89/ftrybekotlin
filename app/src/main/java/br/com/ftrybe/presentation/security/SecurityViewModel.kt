package br.com.ftrybe.presentation.security

import androidx.lifecycle.viewModelScope
import br.com.ftrybe.core.logging.AppLogger
import br.com.ftrybe.domain.security.EvaluateDeviceIntegrityUseCase
import br.com.ftrybe.presentation.base.BaseViewModel
import br.com.ftrybe.presentation.base.NoUiEffect
import kotlinx.coroutines.launch

class SecurityViewModel(
    private val evaluateDeviceIntegrity: EvaluateDeviceIntegrityUseCase,
) : BaseViewModel<SecurityUiState, SecurityUiEvent, NoUiEffect>(SecurityUiState()) {

    init {
        viewModelScope.launch {
            val report = evaluateDeviceIntegrity()
            AppLogger.i(TAG, "Device integrity: risk=${report.risk} signals=${report.signals}")
            setState { copy(report = report) }
        }
    }

    override fun handleEvent(event: SecurityUiEvent) {
        when (event) {
            SecurityUiEvent.DismissWarning -> setState { copy(warningDismissed = true) }
        }
    }

    private companion object {
        const val TAG = "Security"
    }
}
