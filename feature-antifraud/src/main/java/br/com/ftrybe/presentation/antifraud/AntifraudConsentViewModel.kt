package br.com.ftrybe.presentation.antifraud

import androidx.lifecycle.viewModelScope
import br.com.ftrybe.core.logging.AppLogger
import br.com.ftrybe.domain.antifraud.ObserveAntifraudConsentUseCase
import br.com.ftrybe.domain.antifraud.SetAntifraudConsentUseCase
import br.com.ftrybe.presentation.base.BaseViewModel
import br.com.ftrybe.presentation.base.NoUiEffect
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Consentimento para a coleta de sinais antifraude identificáveis (FTR-46, LGPD). O estado vem do
 * repositório (fonte única), então o pedido inicial e a configuração no Perfil ficam sempre em sincronia.
 */
class AntifraudConsentViewModel(
    observeConsent: ObserveAntifraudConsentUseCase,
    private val setConsent: SetAntifraudConsentUseCase,
) : BaseViewModel<AntifraudConsentUiState, AntifraudConsentUiEvent, NoUiEffect>(AntifraudConsentUiState()) {

    override val uiState: StateFlow<AntifraudConsentUiState> = observeConsent()
        .map { AntifraudConsentUiState(status = it) }
        // Se o consentimento não puder ser lido, nada é exibido e nenhum dado identificável é coletado.
        .catch { AppLogger.w(TAG, "Consentimento antifraude ilegível", it) }
        .stateInWhileSubscribed(AntifraudConsentUiState())

    override fun handleEvent(event: AntifraudConsentUiEvent) {
        when (event) {
            AntifraudConsentUiEvent.Grant -> update(granted = true)
            AntifraudConsentUiEvent.Deny -> update(granted = false)
        }
    }

    private fun update(granted: Boolean) {
        viewModelScope.launch {
            try {
                setConsent(granted)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLogger.e(TAG, "Falha ao salvar o consentimento antifraude", e)
            }
        }
    }

    private companion object {
        const val TAG = "AntifraudConsent"
    }
}
