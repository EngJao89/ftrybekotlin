package br.com.ftrybe.presentation.base

/** Estados possíveis do carregamento de um conteúdo remoto/local. "Vazio" é derivado de [Success] pela UI. */
sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data object Error : LoadState<Nothing>
    data class Success<T>(val data: T) : LoadState<T>
}

/** Efeito para telas que não emitem efeitos de única execução. */
data object NoUiEffect : UiEffect
