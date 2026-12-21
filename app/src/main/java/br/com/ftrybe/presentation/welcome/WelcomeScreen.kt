package br.com.ftrybe.presentation.welcome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.ftrybe.core.designsystem.component.FTrybeErrorState
import br.com.ftrybe.core.designsystem.component.FTrybeLoading
import br.com.ftrybe.core.designsystem.component.FTrybeScaffold
import br.com.ftrybe.core.designsystem.preview.FTrybePreviews
import br.com.ftrybe.core.designsystem.theme.FTrybeTheme
import br.com.ftrybe.domain.model.WelcomeMessage
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun WelcomeRoute(
    modifier: Modifier = Modifier,
    viewModel: WelcomeViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                WelcomeUiEffect.ShowLoadError ->
                    snackbarHostState.showSnackbar("Não foi possível carregar.")
            }
        }
    }

    FTrybeScaffold(
        modifier = modifier,
        snackbarHostState = snackbarHostState,
    ) { innerPadding ->
        WelcomeScreen(
            state = state,
            onEvent = viewModel::onEvent,
            modifier = Modifier.padding(innerPadding),
        )
    }
}

@Composable
fun WelcomeScreen(
    state: WelcomeUiState,
    onEvent: (WelcomeUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        state.isLoading -> FTrybeLoading(modifier)
        state.message != null -> Column(
            modifier = modifier
                .fillMaxSize()
                .padding(FTrybeTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(FTrybeTheme.spacing.sm, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text = state.message.title, style = FTrybeTheme.typography.headlineMedium)
            Text(text = state.message.description, style = FTrybeTheme.typography.bodyLarge)
        }
        state.hasError -> FTrybeErrorState(
            onRetry = { onEvent(WelcomeUiEvent.Retry) },
            modifier = modifier,
            message = "Algo deu errado.",
        )
    }
}

@FTrybePreviews
@Composable
private fun WelcomeScreenPreview() {
    FTrybeTheme(dynamicColor = false) {
        WelcomeScreen(
            state = WelcomeUiState(
                message = WelcomeMessage(
                    title = "Bem-vindo ao FTrybe",
                    description = "Arquitetura base com MVVM + Clean Architecture.",
                ),
            ),
            onEvent = {},
        )
    }
}

@FTrybePreviews
@Composable
private fun WelcomeScreenErrorPreview() {
    FTrybeTheme(dynamicColor = false) { WelcomeScreen(state = WelcomeUiState(hasError = true), onEvent = {}) }
}
