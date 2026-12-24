package br.com.ftrybe.presentation.base

/** Estado imutável de uma tela. */
interface UiState

/** Ação do usuário (ou do ciclo de vida) enviada da UI para o ViewModel. */
interface UiEvent

/** Efeito de única execução (snackbar, navegação) emitido pelo ViewModel para a UI. */
interface UiEffect
